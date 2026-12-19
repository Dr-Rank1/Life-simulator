// app/src/main/java/com/maisha/game/feedback/FeedbackManager.kt
package com.maisha.game.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.annotation.VisibleForTesting
import com.maisha.game.data.local.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Singleton
class FeedbackManager private constructor(
    private val appContext: Context,
    soundEnabledFlow: Flow<Boolean>,
    hapticsEnabledFlow: Flow<Boolean>,
    hapticIntensityFlow: Flow<Float>,
    sfxVolumeFlow: Flow<Float>,
    private val audioDirector: AudioDirector?,
    preloadSounds: Boolean,
    collectorDispatcher: CoroutineDispatcher
) {
    @Inject
    constructor(
        @ApplicationContext appContext: Context,
        settingsRepository: SettingsRepository,
        audioDirector: AudioDirector
    ) : this(
        appContext,
        settingsRepository.soundEnabled,
        settingsRepository.hapticsEnabled,
        settingsRepository.hapticIntensity,
        settingsRepository.sfxVolume,
        audioDirector,
        preloadSounds = true,
        collectorDispatcher = Dispatchers.Main.immediate
    )

    private val exceptionHandler = CoroutineExceptionHandler { _, error ->
        Log.w(TAG, "FeedbackManager background work failed", error)
    }

    private val scope = CoroutineScope(
        SupervisorJob() + collectorDispatcher + exceptionHandler
    )

    @Volatile
    private var soundEnabled: Boolean = initialEnabled(soundEnabledFlow, default = true)

    @Volatile
    private var hapticsEnabled: Boolean = initialEnabled(hapticsEnabledFlow, default = true)

    @Volatile
    private var hapticIntensity: Float = initialFloat(hapticIntensityFlow, default = 1f)

    @Volatile
    private var sfxVolume: Float = initialFloat(sfxVolumeFlow, default = 1f)

    private var soundPool: SoundPool? = null
    private val loadedSoundIds = ConcurrentHashMap<SoundEffect, Int>()
    private val pendingLoads = ConcurrentHashMap.newKeySet<SoundEffect>()

    @VisibleForTesting
    internal var lastSoundPlayAttempted: Boolean = false
        private set

    @VisibleForTesting
    internal var lastSoundPlayExecuted: Boolean = false
        private set

    @VisibleForTesting
    internal var lastFeedbackEvent: GameFeedbackEvent? = null
        private set

    @VisibleForTesting
    internal var lastPredefinedEffectId: Int? = null
        private set

    @VisibleForTesting
    internal var lastHapticTypeTriggered: HapticType? = null
        private set

    @VisibleForTesting
    internal var lastTriggerHadSound: Boolean = false
        private set

    @VisibleForTesting
    internal var lastEffectiveAmplitude: Int? = null
        private set

    init {
        scope.launch {
            soundEnabledFlow.collect { soundEnabled = it }
        }
        scope.launch {
            hapticsEnabledFlow.collect { hapticsEnabled = it }
        }
        scope.launch {
            hapticIntensityFlow.collect { hapticIntensity = it.coerceIn(0f, 1f) }
        }
        scope.launch {
            sfxVolumeFlow.collect { sfxVolume = it.coerceIn(0f, 1f) }
        }
        if (preloadSounds) {
            scope.launch(Dispatchers.IO) {
                preloadSoundsInternal()
            }
        }
    }

    /**
     * Triggers coordinated audio + haptic feedback for a semantic [GameFeedbackEvent] as
     * defined in `docs/FEEDBACK_MAP.md`. Primary actions play audio; secondary UI taps keep audio silent.
     */
    fun trigger(event: GameFeedbackEvent, context: Context, view: View? = null) {
        val cue = feedbackCueFor(event)
        lastFeedbackEvent = event
        lastTriggerHadSound = cue.sound != null
        playCue(context = context, cue = cue, view = view)
    }

    /** Consumes a [FeedbackCue] queued by ViewModels; played from Compose via [FeedbackEffect]. */
    fun playCue(context: Context, cue: FeedbackCue, view: View? = null) {
        cue.sound?.let { playSound(context, it) }
        if (view != null) {
            cue.haptic?.let { triggerHaptic(view, it) }
        } else {
            cue.haptic?.let { triggerSystemHaptic(context, it) }
        }
    }

    fun playSound(context: Context, sound: SoundEffect) {
        lastSoundPlayAttempted = true
        lastSoundPlayExecuted = false
        val vol = sfxVolume.coerceIn(0f, 1f)
        if (!soundEnabled || vol <= 0.01f || isRingerSilent(context)) return
        audioDirector?.notifySfxPlaying()
        try {
            val pool = soundPool ?: return
            val soundId = loadedSoundIds[sound] ?: return
            if (sound in pendingLoads) return
            pool.play(soundId, vol, vol, 1, 0, 1f)
            lastSoundPlayExecuted = true
        } catch (error: Exception) {
            Log.w(TAG, "playSound failed for ${sound.name}", error)
        }
    }

    private fun isRingerSilent(context: Context): Boolean = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL
    }.getOrDefault(false)

    fun triggerHaptic(view: View, type: HapticType) {
        val intensity = hapticIntensity.coerceIn(0f, 1f)
        if (!hapticsEnabled || intensity <= 0.01f) return
        lastHapticTypeTriggered = type
        try {
            if (intensity >= PREDEFINED_INTENSITY_THRESHOLD && triggerPredefinedIfAvailable(view.context, type)) {
                return
            }
            when (type) {
                HapticType.LIGHT_TAP -> {
                    if (intensity >= PREDEFINED_INTENSITY_THRESHOLD &&
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    ) {
                        lastEffectiveAmplitude = 40
                    } else {
                        vibrateOneShot(view.context, durationMs = 12, amplitude = scaleAmplitude(40, intensity))
                    }
                }
                HapticType.CONFIRM -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                        intensity >= PREDEFINED_INTENSITY_THRESHOLD &&
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    ) {
                        lastEffectiveAmplitude = 90
                    } else {
                        vibrateOneShot(view.context, durationMs = 18, amplitude = scaleAmplitude(90, intensity))
                    }
                }
                HapticType.SUCCESS -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                        intensity >= PREDEFINED_INTENSITY_THRESHOLD &&
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    ) {
                        lastEffectiveAmplitude = 110
                    } else {
                        vibratePattern(
                            view.context,
                            timings = longArrayOf(0, 18, 40, 22),
                            amplitudes = intArrayOf(0, scaleAmplitude(70, intensity), 0, scaleAmplitude(110, intensity))
                        )
                    }
                }
                HapticType.WARNING -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                        intensity >= PREDEFINED_INTENSITY_THRESHOLD &&
                        view.performHapticFeedback(HapticFeedbackConstants.REJECT)
                    ) {
                        lastEffectiveAmplitude = 140
                    } else {
                        vibratePattern(
                            view.context,
                            timings = longArrayOf(0, 30, 35, 45),
                            amplitudes = intArrayOf(0, scaleAmplitude(100, intensity), 0, scaleAmplitude(140, intensity))
                        )
                    }
                }
                HapticType.ERROR -> {
                    vibratePattern(
                        view.context,
                        timings = longArrayOf(0, 45, 30, 55),
                        amplitudes = intArrayOf(0, scaleAmplitude(160, intensity), 0, scaleAmplitude(220, intensity))
                    )
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "triggerHaptic failed for ${type.name}", error)
        }
    }

    private fun triggerSystemHaptic(context: Context, type: HapticType) {
        val intensity = hapticIntensity.coerceIn(0f, 1f)
        if (!hapticsEnabled || intensity <= 0.01f) return
        lastHapticTypeTriggered = type
        try {
            if (intensity >= PREDEFINED_INTENSITY_THRESHOLD && triggerPredefinedIfAvailable(context, type)) return
            when (type) {
                HapticType.LIGHT_TAP -> vibrateOneShot(context, durationMs = 12, amplitude = scaleAmplitude(40, intensity))
                HapticType.CONFIRM -> vibrateOneShot(context, durationMs = 18, amplitude = scaleAmplitude(90, intensity))
                HapticType.SUCCESS -> vibratePattern(
                    context,
                    timings = longArrayOf(0, 18, 40, 22),
                    amplitudes = intArrayOf(0, scaleAmplitude(70, intensity), 0, scaleAmplitude(110, intensity))
                )
                HapticType.WARNING -> vibratePattern(
                    context,
                    timings = longArrayOf(0, 30, 35, 45),
                    amplitudes = intArrayOf(0, scaleAmplitude(100, intensity), 0, scaleAmplitude(140, intensity))
                )
                HapticType.ERROR -> vibratePattern(
                    context,
                    timings = longArrayOf(0, 45, 30, 55),
                    amplitudes = intArrayOf(0, scaleAmplitude(160, intensity), 0, scaleAmplitude(220, intensity))
                )
            }
        } catch (error: Exception) {
            Log.w(TAG, "triggerSystemHaptic failed for ${type.name}", error)
        }
    }

    /**
     * Uses Android 10 (API 29+) predefined hardware [VibrationEffect] waveforms for crisp
     * tactile differentiation; returns `false` on older APIs or when error alerts need custom waveforms.
     */
    private fun triggerPredefinedIfAvailable(context: Context, type: HapticType): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val predefinedId = predefinedEffectIdFor(type) ?: return false
        lastPredefinedEffectId = predefinedId
        lastEffectiveAmplitude = 255
        val vibrator = resolveVibrator(context) ?: return true
        vibrator.vibrate(VibrationEffect.createPredefined(predefinedId))
        return true
    }

    /** Releases native audio resources when the process is torn down. */
    fun release() {
        scope.cancel()
        try {
            soundPool?.release()
        } catch (error: Exception) {
            Log.w(TAG, "SoundPool release failed", error)
        } finally {
            soundPool = null
            loadedSoundIds.clear()
            pendingLoads.clear()
        }
    }

    private fun preloadSoundsInternal() {
        try {
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status != 0) {
                    Log.w(TAG, "Sound load failed for sampleId=$sampleId status=$status")
                }
                loadedSoundIds.entries.find { it.value == sampleId }?.key?.let { effect ->
                    pendingLoads.remove(effect)
                }
            }
            soundPool = pool
            SoundEffect.entries.forEach { effect ->
                runCatching {
                    pendingLoads.add(effect)
                    val soundId = pool.load(appContext, effect.rawRes, 1)
                    if (soundId != 0) {
                        loadedSoundIds[effect] = soundId
                    } else {
                        pendingLoads.remove(effect)
                    }
                }.onFailure { error ->
                    pendingLoads.remove(effect)
                    Log.w(TAG, "Failed to load sound ${effect.name}", error)
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "SoundPool preload failed", error)
        }
    }

    private fun vibrateOneShot(context: Context, durationMs: Long, amplitude: Int) {
        val clamped = amplitude.coerceIn(1, 255)
        lastEffectiveAmplitude = clamped
        val vibrator = resolveVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(
                    durationMs,
                    clamped
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    private fun vibratePattern(context: Context, timings: LongArray, amplitudes: IntArray) {
        val clampedAmplitudes = amplitudes.map { it.coerceIn(0, 255) }.toIntArray()
        lastEffectiveAmplitude = clampedAmplitudes.maxOrNull()
        val vibrator = resolveVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(timings, clampedAmplitudes, -1)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (error: Exception) {
            Log.w(TAG, "resolveVibrator failed", error)
            null
        }
    }

    @VisibleForTesting
    internal fun resetPlayTrackingForTest() {
        lastSoundPlayAttempted = false
        lastSoundPlayExecuted = false
        lastFeedbackEvent = null
        lastPredefinedEffectId = null
        lastHapticTypeTriggered = null
        lastTriggerHadSound = false
        lastEffectiveAmplitude = null
    }

    companion object {
        private const val TAG = "FeedbackManager"
        private const val PREDEFINED_INTENSITY_THRESHOLD = 0.85f

        private fun scaleAmplitude(baseAmplitude: Int, intensity: Float): Int =
            (baseAmplitude * intensity.coerceIn(0f, 1f)).toInt().coerceIn(1, 255)

        /**
         * Canonical event -> audio/haptic mapping implementing `docs/FEEDBACK_MAP.md`.
         * Secondary taps keep `sound = null` to avoid audio fatigue.
         */
        fun feedbackCueFor(event: GameFeedbackEvent): FeedbackCue = when (event) {
            GameFeedbackEvent.PRIMARY_AGE_UP ->
                FeedbackCue(sound = SoundEffect.AGE_UP, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.PRIMARY_ACTION_COMMIT ->
                FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.SECONDARY_TAP ->
                FeedbackCue(sound = null, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.TAB_SWITCH ->
                FeedbackCue(sound = null, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.SHEET_OPEN ->
                FeedbackCue(sound = null, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.CHOICE_SELECT ->
                FeedbackCue(sound = SoundEffect.BUTTON_TAP, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.EVENT_POSITIVE_OUTCOME ->
                FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.EVENT_NEGATIVE_OUTCOME ->
                FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.WARNING)
            GameFeedbackEvent.MONEY_GAIN ->
                FeedbackCue(sound = SoundEffect.MONEY_GAIN, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.PURCHASE ->
                FeedbackCue(sound = SoundEffect.PURCHASE, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.STAT_MILESTONE ->
                FeedbackCue(sound = null, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.CAREER_PROMOTION ->
                FeedbackCue(sound = SoundEffect.EVENT_POSITIVE, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.LIFE_MILESTONE ->
                FeedbackCue(sound = SoundEffect.ACHIEVEMENT_UNLOCK, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.ACHIEVEMENT_UNLOCK ->
                FeedbackCue(sound = SoundEffect.ACHIEVEMENT_UNLOCK, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.ARREST_OR_CRISIS ->
                FeedbackCue(sound = SoundEffect.EVENT_NEGATIVE, haptic = HapticType.ERROR)
            GameFeedbackEvent.CHARACTER_DEATH ->
                FeedbackCue(sound = SoundEffect.DEATH, haptic = HapticType.WARNING)
            GameFeedbackEvent.TAP_SOFT ->
                FeedbackCue(sound = SoundEffect.TAP_SOFT, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.TAP_WARM ->
                FeedbackCue(sound = SoundEffect.TAP_WARM, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.TAP_CRISP ->
                FeedbackCue(sound = SoundEffect.TAP_CRISP, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.MODAL_SHEET_OPEN ->
                FeedbackCue(sound = SoundEffect.SHEET_OPEN, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.COIN_CLINK ->
                FeedbackCue(sound = SoundEffect.COIN, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.CASH_TILL ->
                FeedbackCue(sound = SoundEffect.TILL, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.SCHOOL_BELL ->
                FeedbackCue(sound = SoundEffect.SCHOOL_BELL, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.PHONE_BUZZ ->
                FeedbackCue(sound = SoundEffect.PHONE_BUZZ, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.DOOR_KNOCK ->
                FeedbackCue(sound = SoundEffect.DOOR_KNOCK, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.HOSPITAL_BEEP ->
                FeedbackCue(sound = SoundEffect.HOSPITAL_BEEP, haptic = HapticType.WARNING)
            GameFeedbackEvent.COURT_GAVEL ->
                FeedbackCue(sound = SoundEffect.GAVEL, haptic = HapticType.WARNING)
            GameFeedbackEvent.CELL_DOOR ->
                FeedbackCue(sound = SoundEffect.CELL_DOOR, haptic = HapticType.ERROR)
            GameFeedbackEvent.BABY_MILESTONE ->
                FeedbackCue(sound = SoundEffect.BABY_LAUGH, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.WEDDING_BELL ->
                FeedbackCue(sound = SoundEffect.WEDDING_BELL, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.GRADUATION_CHEER ->
                FeedbackCue(sound = SoundEffect.GRADUATION_CHEER, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.SKILL_LEVEL_UP ->
                FeedbackCue(sound = SoundEffect.LEVEL_UP, haptic = HapticType.SUCCESS)
            GameFeedbackEvent.ERROR_ALERT ->
                FeedbackCue(sound = SoundEffect.ERROR_BUZZ, haptic = HapticType.ERROR)
            GameFeedbackEvent.CARD_FLIP ->
                FeedbackCue(sound = SoundEffect.CARD_FLIP, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.DICE_ROLL ->
                FeedbackCue(sound = SoundEffect.DICE_ROLL, haptic = HapticType.CONFIRM)
            GameFeedbackEvent.NOTIFICATION_PING ->
                FeedbackCue(sound = SoundEffect.NOTIFICATION_PING, haptic = HapticType.LIGHT_TAP)
            GameFeedbackEvent.HEARTBEAT_SLOW ->
                FeedbackCue(sound = SoundEffect.HEARTBEAT_SLOW, haptic = HapticType.WARNING)
        }

        internal fun predefinedEffectIdFor(type: HapticType): Int? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                when (type) {
                    HapticType.LIGHT_TAP -> VibrationEffect.EFFECT_TICK
                    HapticType.CONFIRM -> VibrationEffect.EFFECT_CLICK
                    HapticType.SUCCESS -> VibrationEffect.EFFECT_DOUBLE_CLICK
                    HapticType.WARNING -> VibrationEffect.EFFECT_HEAVY_CLICK
                    HapticType.ERROR -> null
                }
            } else {
                null
            }

        private fun initialEnabled(flow: Flow<Boolean>, default: Boolean): Boolean =
            (flow as? StateFlow<Boolean>)?.value ?: default

        private fun initialFloat(flow: Flow<Float>, default: Float): Float =
            (flow as? StateFlow<Float>)?.value ?: default

        @VisibleForTesting
        internal fun forTest(
            context: Context,
            soundEnabledFlow: Flow<Boolean>,
            hapticsEnabledFlow: Flow<Boolean> = flowOf(true),
            hapticIntensityFlow: Flow<Float> = flowOf(1f),
            sfxVolumeFlow: Flow<Float> = flowOf(1f),
            audioDirector: AudioDirector? = null
        ): FeedbackManager = FeedbackManager(
            context,
            soundEnabledFlow,
            hapticsEnabledFlow,
            hapticIntensityFlow,
            sfxVolumeFlow,
            audioDirector,
            preloadSounds = false,
            collectorDispatcher = Dispatchers.Unconfined
        )
    }
}
