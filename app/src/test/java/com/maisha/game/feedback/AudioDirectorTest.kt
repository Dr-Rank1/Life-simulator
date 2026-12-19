package com.maisha.game.feedback

import android.media.AudioManager
import com.maisha.game.R
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.TestFixtures
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AudioDirectorTest {

    private class FakeBackend : AudioPlaybackBackend {
        val activeVolumes = linkedMapOf<Int, Float>()
        var paused = false
        var releasedAll = false

        override fun startLoop(rawRes: Int, volume: Float) {
            activeVolumes[rawRes] = volume
            paused = false
        }

        override fun setLoopVolume(rawRes: Int, volume: Float) {
            activeVolumes[rawRes] = volume
        }

        override fun pauseAll() {
            paused = true
        }

        override fun resumeAll() {
            paused = false
        }

        override fun stopAndRelease(rawRes: Int) {
            activeVolumes.remove(rawRes)
        }

        override fun releaseAll() {
            releasedAll = true
            activeVolumes.clear()
        }
    }

    private fun testChar(
        age: Int = 25,
        health: Int = 80,
        happiness: Int = 60,
        incarcerated: Boolean = false,
        schoolStage: SchoolStage = SchoolStage.GRADUATED,
        hasJob: Boolean = false
    ): Character = TestFixtures.character(
        age = age,
        stats = Stats(health = health, happiness = happiness),
        criminalRecord = CriminalRecord(currentlyIncarcerated = incarcerated),
        education = EducationState(stage = schoolStage),
        career = CareerState(
            currentJob = if (hasJob) TestFixtures.job(id = "eng", title = "Engineer") else null
        )
    )

    @Test
    fun resolveStage_mapsAllSevenLifecycleStages() {
        assertEquals(AudioStage.INFANCY, AudioStage.fromCharacter(testChar(age = 4, schoolStage = SchoolStage.NONE)))
        assertEquals(AudioStage.SCHOOL, AudioStage.fromCharacter(testChar(age = 16, schoolStage = SchoolStage.SECONDARY)))
        assertEquals(AudioStage.CITY, AudioStage.fromCharacter(testChar(age = 26, hasJob = false)))
        assertEquals(AudioStage.OFFICE, AudioStage.fromCharacter(testChar(age = 30, hasJob = true)))
        assertEquals(AudioStage.ELDER, AudioStage.fromCharacter(testChar(age = 68, hasJob = false)))
        assertEquals(AudioStage.HOSPITAL, AudioStage.fromCharacter(testChar(age = 30, health = 15)))
        assertEquals(AudioStage.PRISON, AudioStage.fromCharacter(testChar(age = 30, health = 10, incarcerated = true)))
    }

    @Test
    fun stageTransition_crossfadesOver1500msAndReleasesOutgoing() = runTest {
        val backend = FakeBackend()
        val director = AudioDirector.forTesting(
            backend = backend,
            musicEnabledFlow = MutableStateFlow(true),
            musicVolumeFlow = MutableStateFlow(1f),
            ringerSilentChecker = { false },
            scope = TestScope(testScheduler)
        )
        runCurrent()

        director.setStage(AudioStage.INFANCY)
        runCurrent()
        assertEquals(AudioStage.INFANCY, director.mixState.value.activeStage)
        assertEquals(1f, backend.activeVolumes[R.raw.amb_infancy] ?: 0f, 0.01f)

        director.setStage(AudioStage.SCHOOL)
        runCurrent()
        // Midway through 1,500ms crossfade
        advanceTimeBy(800)
        runCurrent()
        val midOut = backend.activeVolumes[R.raw.amb_infancy] ?: 0f
        val midIn = backend.activeVolumes[R.raw.amb_school] ?: 0f
        assertTrue("Expected outgoing fading mid-crossfade ($midOut)", midOut in 0.1f..0.9f)
        assertTrue("Expected incoming fading in mid-crossfade ($midIn)", midIn in 0.1f..0.9f)

        // Complete crossfade
        advanceTimeBy(900)
        runCurrent()
        assertFalse("Outgoing stage should stop & release after 1.5s crossfade", R.raw.amb_infancy in backend.activeVolumes)
        assertEquals(1f, backend.activeVolumes[R.raw.amb_school] ?: 0f, 0.01f)
    }

    @Test
    fun calmMoodLayer_tracksHappinessBandAndDucksUnderDialogsAndSfx() = runTest {
        val backend = FakeBackend()
        val director = AudioDirector.forTesting(
            backend = backend,
            musicEnabledFlow = MutableStateFlow(true),
            musicVolumeFlow = MutableStateFlow(1f),
            ringerSilentChecker = { false },
            scope = TestScope(testScheduler)
        )
        director.setStage(AudioStage.CITY)
        director.setMoodHappiness(25)
        runCurrent()
        assertFalse("Calm layer off when happiness < 40", R.raw.amb_mood_calm in backend.activeVolumes)

        director.setMoodHappiness(85)
        runCurrent()
        val calmFull = backend.activeVolumes[R.raw.amb_mood_calm] ?: 0f
        assertEquals(0.65f, calmFull, 0.02f)

        // Event dialog ducks both stage bed & mood layer cleanly
        director.setDialogDucked(true)
        runCurrent()
        assertEquals(0.35f, backend.activeVolumes[R.raw.amb_city] ?: 0f, 0.02f)
        assertEquals(0.65f * 0.35f, backend.activeVolumes[R.raw.amb_mood_calm] ?: 0f, 0.02f)

        director.setDialogDucked(false)
        director.notifySfxPlaying(400L)
        runCurrent()
        assertEquals(0.35f, backend.activeVolumes[R.raw.amb_city] ?: 0f, 0.02f)

        advanceTimeBy(500L)
        runCurrent()
        assertEquals(1f, backend.activeVolumes[R.raw.amb_city] ?: 0f, 0.02f)
    }

    @Test
    fun lifecycleBackgroundAudioFocusAndSilentMode_pauseAudioSafely() = runTest {
        val backend = FakeBackend()
        var deviceSilent = false
        val enabled = MutableStateFlow(true)
        val volume = MutableStateFlow(0.8f)
        val director = AudioDirector.forTesting(
            backend = backend,
            musicEnabledFlow = enabled,
            musicVolumeFlow = volume,
            ringerSilentChecker = { deviceSilent },
            scope = TestScope(testScheduler)
        )
        director.setStage(AudioStage.OFFICE)
        runCurrent()
        assertFalse(backend.paused)
        assertEquals(0.8f, backend.activeVolumes[R.raw.amb_office] ?: 0f, 0.01f)

        // Phone call / transient focus loss
        director.handleAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        runCurrent()
        assertTrue("Music must pause on phone call / transient focus loss", backend.paused)

        // Focus regained -> resumes smoothly
        director.handleAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        runCurrent()
        assertFalse(backend.paused)

        // Device silent mode
        deviceSilent = true
        director.refreshDeviceRingerState()
        runCurrent()
        assertTrue("Music must pause in silent/vibrate ringer mode", backend.paused)
        deviceSilent = false
        director.refreshDeviceRingerState()
        runCurrent()
        assertFalse(backend.paused)

        // App backgrounded
        director.onAppForegroundChanged(false)
        runCurrent()
        assertTrue("Music must pause in background", backend.paused)
        director.onAppForegroundChanged(true)
        runCurrent()
        assertFalse(backend.paused)

        // Volume slider -> 0.5f & toggle off
        volume.value = 0.5f
        runCurrent()
        assertEquals(0.5f, backend.activeVolumes[R.raw.amb_office] ?: 0f, 0.01f)
        enabled.value = false
        runCurrent()
        assertTrue(backend.paused)
    }
}
