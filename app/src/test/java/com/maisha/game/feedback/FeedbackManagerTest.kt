package com.maisha.game.feedback

import android.content.Context
import android.os.VibrationEffect
import android.view.View
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackManagerTest {

    private lateinit var context: Context
    private var manager: FeedbackManager? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        manager?.release()
        manager = null
    }

    @Test
    fun playCue_doesNothingWhenSoundDisabled() = runTest {
        val soundFlow = MutableStateFlow(false)
        manager = FeedbackManager.forTest(context, soundFlow).also { underTest ->
            advanceUntilIdle()

            underTest.resetPlayTrackingForTest()
            underTest.playCue(context, FeedbackCue(sound = SoundEffect.BUTTON_TAP))

            assertTrue(underTest.lastSoundPlayAttempted)
            assertFalse(underTest.lastSoundPlayExecuted)
        }
    }

    @Test
    fun playCue_respectsSoundFlowToggle() = runTest {
        val soundFlow = MutableStateFlow(true)
        manager = FeedbackManager.forTest(context, soundFlow).also { underTest ->
            advanceUntilIdle()

            soundFlow.value = false
            advanceUntilIdle()

            underTest.resetPlayTrackingForTest()
            underTest.playCue(context, FeedbackCue(sound = SoundEffect.BUTTON_TAP))

            assertFalse(underTest.lastSoundPlayExecuted)
        }
    }

    @Test
    fun secondaryTaps_staySilentWhileTriggeringLightHaptics() = runTest {
        val soundFlow = MutableStateFlow(true)
        val hapticsFlow = MutableStateFlow(true)
        val view = View(context)
        manager = FeedbackManager.forTest(context, soundFlow, hapticsFlow).also { underTest ->
            advanceUntilIdle()

            listOf(
                GameFeedbackEvent.SECONDARY_TAP,
                GameFeedbackEvent.TAB_SWITCH,
                GameFeedbackEvent.SHEET_OPEN,
                GameFeedbackEvent.STAT_MILESTONE
            ).forEach { event ->
                underTest.resetPlayTrackingForTest()
                underTest.trigger(event, context, view)

                assertEquals("Event mismatch", event, underTest.lastFeedbackEvent)
                assertFalse("Secondary event ${event.name} must stay silent", underTest.lastTriggerHadSound)
                assertFalse("Secondary event ${event.name} must not play sound", underTest.lastSoundPlayAttempted)
                assertTrue("Secondary event ${event.name} must trigger haptic", underTest.lastHapticTypeTriggered != null)
            }
        }
    }

    @Test
    fun primaryActions_playMappedAudioAndHaptics() = runTest {
        val soundFlow = MutableStateFlow(true)
        val hapticsFlow = MutableStateFlow(true)
        val view = View(context)
        manager = FeedbackManager.forTest(context, soundFlow, hapticsFlow).also { underTest ->
            advanceUntilIdle()

            val expectedAudioEvents = listOf(
                GameFeedbackEvent.PRIMARY_AGE_UP to SoundEffect.AGE_UP,
                GameFeedbackEvent.PRIMARY_ACTION_COMMIT to SoundEffect.EVENT_POSITIVE,
                GameFeedbackEvent.CHOICE_SELECT to SoundEffect.BUTTON_TAP,
                GameFeedbackEvent.EVENT_POSITIVE_OUTCOME to SoundEffect.EVENT_POSITIVE,
                GameFeedbackEvent.EVENT_NEGATIVE_OUTCOME to SoundEffect.EVENT_NEGATIVE,
                GameFeedbackEvent.MONEY_GAIN to SoundEffect.MONEY_GAIN,
                GameFeedbackEvent.PURCHASE to SoundEffect.PURCHASE,
                GameFeedbackEvent.CAREER_PROMOTION to SoundEffect.EVENT_POSITIVE,
                GameFeedbackEvent.LIFE_MILESTONE to SoundEffect.ACHIEVEMENT_UNLOCK,
                GameFeedbackEvent.ACHIEVEMENT_UNLOCK to SoundEffect.ACHIEVEMENT_UNLOCK,
                GameFeedbackEvent.ARREST_OR_CRISIS to SoundEffect.EVENT_NEGATIVE,
                GameFeedbackEvent.CHARACTER_DEATH to SoundEffect.DEATH
            )

            expectedAudioEvents.forEach { (event, expectedSound) ->
                val cue = FeedbackManager.feedbackCueFor(event)
                assertEquals("Sound mismatch for ${event.name}", expectedSound, cue.sound)
                underTest.resetPlayTrackingForTest()
                underTest.trigger(event, context, view)
                assertTrue("Primary event ${event.name} should report audio", underTest.lastTriggerHadSound)
                assertTrue("Primary event ${event.name} should attempt sound", underTest.lastSoundPlayAttempted)
            }
        }
    }

    @Test
    fun api28_usesFallbackInsteadOfPredefinedEffects() = runTest {
        val view = View(context)
        manager = FeedbackManager.forTest(context, MutableStateFlow(true), MutableStateFlow(true)).also { underTest ->
            advanceUntilIdle()

            underTest.resetPlayTrackingForTest()
            underTest.trigger(GameFeedbackEvent.PRIMARY_AGE_UP, context, view)

            assertNull("API 28 must not use API 29+ predefined effect", underTest.lastPredefinedEffectId)
            assertEquals(HapticType.SUCCESS, underTest.lastHapticTypeTriggered)
        }
    }

    @Test
    @Config(sdk = [33])
    fun api33_mapsPredefinedVibrationEffectsPerHapticType() = runTest {
        val view = View(context)
        manager = FeedbackManager.forTest(context, MutableStateFlow(true), MutableStateFlow(true)).also { underTest ->
            advanceUntilIdle()

            underTest.resetPlayTrackingForTest()
            underTest.trigger(GameFeedbackEvent.TAB_SWITCH, context, view)
            assertEquals(VibrationEffect.EFFECT_TICK, underTest.lastPredefinedEffectId)

            underTest.resetPlayTrackingForTest()
            underTest.trigger(GameFeedbackEvent.CHOICE_SELECT, context, view)
            assertEquals(VibrationEffect.EFFECT_CLICK, underTest.lastPredefinedEffectId)

            underTest.resetPlayTrackingForTest()
            underTest.trigger(GameFeedbackEvent.PRIMARY_AGE_UP, context, view)
            assertEquals(VibrationEffect.EFFECT_DOUBLE_CLICK, underTest.lastPredefinedEffectId)

            underTest.resetPlayTrackingForTest()
            underTest.trigger(GameFeedbackEvent.CHARACTER_DEATH, context, view)
            assertEquals(VibrationEffect.EFFECT_HEAVY_CLICK, underTest.lastPredefinedEffectId)

            underTest.resetPlayTrackingForTest()
            underTest.trigger(GameFeedbackEvent.ARREST_OR_CRISIS, context, view)
            assertNull("ERROR uses urgent custom waveform", underTest.lastPredefinedEffectId)
            assertEquals(HapticType.ERROR, underTest.lastHapticTypeTriggered)
        }
    }
}
