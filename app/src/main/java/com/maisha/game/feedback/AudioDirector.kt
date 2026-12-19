// app/src/main/java/com/maisha/game/feedback/AudioDirector.kt
package com.maisha.game.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import androidx.annotation.RawRes
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.maisha.game.R
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.model.Character
import com.maisha.game.ui.components.StageBackdropType
import com.maisha.game.ui.components.resolveStageBackdrop
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Seven adaptive background ambient beds mapped to gameplay stages. */
enum class AudioStage(@RawRes val rawRes: Int) {
    INFANCY(R.raw.amb_infancy),
    SCHOOL(R.raw.amb_school),
    CITY(R.raw.amb_city),
    OFFICE(R.raw.amb_office),
    PRISON(R.raw.amb_prison),
    HOSPITAL(R.raw.amb_hospital),
    ELDER(R.raw.amb_elder);

    companion object {
        fun fromCharacter(character: Character): AudioStage = when (resolveStageBackdrop(character)) {
            StageBackdropType.PRISON -> PRISON
            StageBackdropType.HOSPITAL -> HOSPITAL
            StageBackdropType.INFANCY_CHILDHOOD -> INFANCY
            StageBackdropType.SCHOOL_CAMPUS -> SCHOOL
            StageBackdropType.ELDERHOOD -> ELDER
            StageBackdropType.CAREER_SKYLINE -> if (character.career.currentJob != null) OFFICE else CITY
        }
    }
}

enum class AudioFocusState {
    GAINED,
    DUCKED,
    PAUSED
}

data class AudioMixSnapshot(
    val activeStage: AudioStage? = null,
    val outgoingStage: AudioStage? = null,
    val crossfadeProgress: Float = 1f,
    val moodHappiness: Int = 50,
    val calmLayerGain: Float = 0f,
    val isDialogDucked: Boolean = false,
    val isSfxDucked: Boolean = false,
    val focusState: AudioFocusState = AudioFocusState.GAINED,
    val isAppForeground: Boolean = false,
    val isRingerSilent: Boolean = false,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = DEFAULT_MUSIC_VOLUME,
    val incomingEffectiveGain: Float = 0f,
    val outgoingEffectiveGain: Float = 0f,
    val calmEffectiveGain: Float = 0f
) {
    companion object {
        const val DEFAULT_MUSIC_VOLUME = 0.70f
    }
}

internal interface AudioPlaybackBackend {
    fun startLoop(@RawRes rawRes: Int, volume: Float)
    fun setLoopVolume(@RawRes rawRes: Int, volume: Float)
    fun pauseAll()
    fun resumeAll()
    fun stopAndRelease(@RawRes rawRes: Int)
    fun releaseAll()
}

private class MediaPlayerAudioBackend(
    private val context: Context
) : AudioPlaybackBackend {
    private val players = ConcurrentHashMap<Int, MediaPlayer>()

    override fun startLoop(@RawRes rawRes: Int, volume: Float) {
        val existing = players[rawRes]
        if (existing != null) {
            setLoopVolume(rawRes, volume)
            runCatching { if (!existing.isPlaying) existing.start() }
            return
        }
        runCatching {
            val mp = MediaPlayer.create(context, rawRes) ?: return
            mp.isLooping = true
            val v = volume.coerceIn(0f, 1f)
            mp.setVolume(v, v)
            mp.start()
            players[rawRes] = mp
        }.onFailure { error ->
            Log.w(TAG, "Failed to start ambient loop $rawRes", error)
        }
    }

    override fun setLoopVolume(@RawRes rawRes: Int, volume: Float) {
        val mp = players[rawRes] ?: return
        val v = volume.coerceIn(0f, 1f)
        runCatching { mp.setVolume(v, v) }
    }

    override fun pauseAll() {
        players.values.forEach { mp ->
            runCatching { if (mp.isPlaying) mp.pause() }
        }
    }

    override fun resumeAll() {
        players.values.forEach { mp ->
            runCatching { if (!mp.isPlaying) mp.start() }
        }
    }

    override fun stopAndRelease(@RawRes rawRes: Int) {
        players.remove(rawRes)?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
    }

    override fun releaseAll() {
        players.keys.toList().forEach { stopAndRelease(it) }
    }

    companion object {
        private const val TAG = "AudioBackend"
    }
}

/**
 * Lifecycle-aware, focus-aware audio coordinator managing:
 * - Seven stage ambient beds with 1.5 s crossfades
 * - Calm mood layer driven by character happiness band
 * - Smooth ducking beneath event dialogs and crisp sound effects
 * - Respect for AudioFocus (calls / interruptions), background lifecycle, and device silent/vibrate mode.
 */
@Singleton
class AudioDirector private constructor(
    private val appContext: Context?,
    private val backend: AudioPlaybackBackend,
    private val musicEnabledFlow: Flow<Boolean>,
    private val musicVolumeFlow: Flow<Float>,
    private val ringerSilentChecker: () -> Boolean,
    private val scope: CoroutineScope,
    attachProcessLifecycle: Boolean
) : DefaultLifecycleObserver {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        settingsRepository: SettingsRepository
    ) : this(
        appContext = context.applicationContext,
        backend = MediaPlayerAudioBackend(context.applicationContext),
        musicEnabledFlow = settingsRepository.musicEnabled,
        musicVolumeFlow = settingsRepository.musicVolume,
        ringerSilentChecker = { checkRingerSilent(context.applicationContext) },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        attachProcessLifecycle = true
    )

    private val audioManager: AudioManager? =
        appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var musicEnabled: Boolean = true
    private var musicVolume: Float = AudioMixSnapshot.DEFAULT_MUSIC_VOLUME
    private var isAppForeground: Boolean = !attachProcessLifecycle
    private var focusState: AudioFocusState = AudioFocusState.GAINED
    private var audioFocusGranted: Boolean = !attachProcessLifecycle
    private var focusRequest: Any? = null

    private var activeStage: AudioStage? = null
    private var outgoingStage: AudioStage? = null
    private var crossfadeProgress: Float = 1f
    private var crossfadeJob: Job? = null

    private var moodHappiness: Int = 50
    private var isDialogDucked: Boolean = false
    private var isSfxDucked: Boolean = false
    private var sfxDuckJob: Job? = null

    private val _mixState = MutableStateFlow(AudioMixSnapshot())
    val mixState: StateFlow<AudioMixSnapshot> = _mixState.asStateFlow()

    private val focusChangeListener: AudioManager.OnAudioFocusChangeListener by lazy(LazyThreadSafetyMode.NONE) {
        AudioManager.OnAudioFocusChangeListener { change ->
            handleAudioFocusChange(change)
        }
    }

    init {
        scope.launch {
            musicEnabledFlow.collect { enabled ->
                musicEnabled = enabled
                reapplyMix()
            }
        }
        scope.launch {
            musicVolumeFlow.collect { vol ->
                musicVolume = vol.coerceIn(0f, 1f)
                reapplyMix()
            }
        }
        if (attachProcessLifecycle) {
            runCatching {
                ProcessLifecycleOwner.get().lifecycle.addObserver(this)
            }
        }
    }

    /** Ensures Hilt initialization attaches lifecycle observer safely on startup. */
    fun ensureInitialized() {
        reapplyMix()
    }

    override fun onStart(owner: LifecycleOwner) {
        onAppForegroundChanged(true)
    }

    override fun onStop(owner: LifecycleOwner) {
        onAppForegroundChanged(false)
    }

    override fun onDestroy(owner: LifecycleOwner) {
        release()
    }

    fun onAppForegroundChanged(foreground: Boolean) {
        isAppForeground = foreground
        if (foreground) {
            requestFocusIfNeeded()
        } else {
            abandonFocus()
        }
        reapplyMix()
    }

    fun refreshDeviceRingerState() {
        reapplyMix()
    }

    fun updateForCharacter(character: Character?) {
        if (character == null || !character.alive) {
            setDialogDucked(false)
            return
        }
        setStage(AudioStage.fromCharacter(character))
        setMoodHappiness(character.stats.happiness)
    }

    fun setStage(stage: AudioStage) {
        if (activeStage == stage) {
            reapplyMix()
            return
        }
        val previous = activeStage
        crossfadeJob?.cancel()
        outgoingStage = previous
        activeStage = stage
        crossfadeProgress = if (previous == null) 1f else 0f

        reapplyMix()

        if (previous != null) {
            crossfadeJob = scope.launch {
                val stepDelayMs = CROSSFADE_DURATION_MS / CROSSFADE_STEPS
                for (step in 1..CROSSFADE_STEPS) {
                    delay(stepDelayMs)
                    crossfadeProgress = step.toFloat() / CROSSFADE_STEPS
                    reapplyMix()
                }
                finishCrossfade()
            }
        }
    }

    fun setMoodHappiness(happiness: Int) {
        moodHappiness = happiness.coerceIn(0, 100)
        reapplyMix()
    }

    fun setDialogDucked(active: Boolean) {
        if (isDialogDucked == active) return
        isDialogDucked = active
        reapplyMix()
    }

    fun notifySfxPlaying(durationMs: Long = DEFAULT_SFX_DUCK_MS) {
        sfxDuckJob?.cancel()
        isSfxDucked = true
        reapplyMix()
        sfxDuckJob = scope.launch {
            delay(durationMs.coerceIn(120L, 2_000L))
            isSfxDucked = false
            reapplyMix()
        }
    }

    @VisibleForTesting
    internal fun handleAudioFocusChange(focusChange: Int) {
        focusState = when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioFocusGranted = true
                AudioFocusState.GAINED
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> AudioFocusState.DUCKED
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (focusChange == AudioManager.AUDIOFOCUS_LOSS) audioFocusGranted = false
                AudioFocusState.PAUSED
            }
            else -> focusState
        }
        reapplyMix()
    }

    @VisibleForTesting
    internal fun stepCrossfadeForTest(progress: Float) {
        crossfadeJob?.cancel()
        crossfadeProgress = progress.coerceIn(0f, 1f)
        if (crossfadeProgress >= 1f) {
            finishCrossfade()
        } else {
            reapplyMix()
        }
    }

    private fun finishCrossfade() {
        val old = outgoingStage
        outgoingStage = null
        crossfadeProgress = 1f
        if (old != null && old != activeStage) {
            backend.stopAndRelease(old.rawRes)
        }
        reapplyMix()
    }

    private fun requestFocusIfNeeded() {
        val am = audioManager ?: return
        if (audioFocusGranted || !musicEnabled || musicVolume <= 0.01f) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                focusRequest = req
                val result = am.requestAudioFocus(req)
                if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    audioFocusGranted = true
                    focusState = AudioFocusState.GAINED
                }
            } else {
                @Suppress("DEPRECATION")
                val result = am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
                if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    audioFocusGranted = true
                    focusState = AudioFocusState.GAINED
                }
            }
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                (focusRequest as? AudioFocusRequest)?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        }
        audioFocusGranted = false
    }

    private fun reapplyMix() {
        val silent = ringerSilentChecker()
        val canOutputMusic = isAppForeground &&
            musicEnabled &&
            musicVolume > 0.01f &&
            !silent &&
            focusState != AudioFocusState.PAUSED &&
            activeStage != null

        val calmRaw = computeCalmMoodWeight(moodHappiness)

        if (!canOutputMusic) {
            backend.pauseAll()
            _mixState.value = AudioMixSnapshot(
                activeStage = activeStage,
                outgoingStage = outgoingStage,
                crossfadeProgress = crossfadeProgress,
                moodHappiness = moodHappiness,
                calmLayerGain = calmRaw,
                isDialogDucked = isDialogDucked,
                isSfxDucked = isSfxDucked,
                focusState = focusState,
                isAppForeground = isAppForeground,
                isRingerSilent = silent,
                musicEnabled = musicEnabled,
                musicVolume = musicVolume,
                incomingEffectiveGain = 0f,
                outgoingEffectiveGain = 0f,
                calmEffectiveGain = 0f
            )
            return
        }

        val duckMultiplier = when {
            isDialogDucked || isSfxDucked -> DUCK_MULTIPLIER
            else -> 1f
        }
        val focusMultiplier = when (focusState) {
            AudioFocusState.GAINED -> 1f
            AudioFocusState.DUCKED -> FOCUS_DUCK_MULTIPLIER
            AudioFocusState.PAUSED -> 0f
        }
        val master = musicVolume.coerceIn(0f, 1f) * duckMultiplier * focusMultiplier
        val (outFactor, inFactor) = computeCrossfadeGains(crossfadeProgress, hasOutgoing = outgoingStage != null)

        val incomingGain = master * inFactor
        val outgoingGain = master * outFactor
        val calmEffective = master * calmRaw

        activeStage?.let { st ->
            backend.startLoop(st.rawRes, incomingGain)
        }
        outgoingStage?.let { out ->
            if (out != activeStage) {
                backend.startLoop(out.rawRes, outgoingGain)
            }
        }
        if (calmEffective > 0.01f) {
            backend.startLoop(R.raw.amb_mood_calm, calmEffective)
        } else {
            backend.stopAndRelease(R.raw.amb_mood_calm)
        }
        backend.resumeAll()

        _mixState.value = AudioMixSnapshot(
            activeStage = activeStage,
            outgoingStage = outgoingStage,
            crossfadeProgress = crossfadeProgress,
            moodHappiness = moodHappiness,
            calmLayerGain = calmRaw,
            isDialogDucked = isDialogDucked,
            isSfxDucked = isSfxDucked,
            focusState = focusState,
            isAppForeground = isAppForeground,
            isRingerSilent = silent,
            musicEnabled = musicEnabled,
            musicVolume = musicVolume,
            incomingEffectiveGain = incomingGain,
            outgoingEffectiveGain = outgoingGain,
            calmEffectiveGain = calmEffective
        )
    }

    fun release() {
        crossfadeJob?.cancel()
        sfxDuckJob?.cancel()
        abandonFocus()
        backend.releaseAll()
        scope.cancel()
    }

    companion object {
        private fun checkRingerSilent(context: Context): Boolean = try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL
        } catch (_: Exception) {
            false
        }

        const val CROSSFADE_DURATION_MS = 1_500L
        const val CROSSFADE_STEPS = 15
        const val DEFAULT_SFX_DUCK_MS = 550L
        const val DUCK_MULTIPLIER = 0.35f
        const val FOCUS_DUCK_MULTIPLIER = 0.25f

        /** Pure computation of calm mood layer blend (0f below 40 happiness, up to 0.65f at 70+). */
        fun computeCalmMoodWeight(happiness: Int): Float = when {
            happiness < 40 -> 0f
            happiness < 70 -> ((happiness - 40) / 30f) * 0.45f
            else -> 0.65f
        }

        /** Pure linear crossfade weight pair (outgoing, incoming) over progress 0f..1f. */
        fun computeCrossfadeGains(progress: Float, hasOutgoing: Boolean): Pair<Float, Float> {
            if (!hasOutgoing) return 0f to 1f
            val p = progress.coerceIn(0f, 1f)
            return (1f - p) to p
        }

        @VisibleForTesting
        internal fun forTesting(
            backend: AudioPlaybackBackend,
            musicEnabledFlow: Flow<Boolean>,
            musicVolumeFlow: Flow<Float>,
            ringerSilentChecker: () -> Boolean,
            scope: CoroutineScope
        ): AudioDirector = AudioDirector(
            appContext = null,
            backend = backend,
            musicEnabledFlow = musicEnabledFlow,
            musicVolumeFlow = musicVolumeFlow,
            ringerSilentChecker = ringerSilentChecker,
            scope = scope,
            attachProcessLifecycle = false
        )
    }
}
