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

    @Test
    fun newSfxEvents_mapAll21NewSoundEffectsAndRespectSfxVolumeSlider() = runTest {
        val volFlow = MutableStateFlow(0f)
        val manager = FeedbackManager.forTest(
            context = context,
            soundEnabledFlow = MutableStateFlow(true),
            hapticsEnabledFlow = MutableStateFlow(true),
            hapticIntensityFlow = MutableStateFlow(1f),
            sfxVolumeFlow = volFlow
        )
        advanceUntilIdle()

        manager.resetPlayTrackingForTest()
        manager.playCue(context, FeedbackCue(sound = SoundEffect.COIN))
        assertFalse("Effects volume at 0 must suppress playback", manager.lastSoundPlayExecuted)

        val expectedNew = listOf(
            GameFeedbackEvent.TAP_SOFT to SoundEffect.TAP_SOFT,
            GameFeedbackEvent.TAP_WARM to SoundEffect.TAP_WARM,
            GameFeedbackEvent.TAP_CRISP to SoundEffect.TAP_CRISP,
            GameFeedbackEvent.MODAL_SHEET_OPEN to SoundEffect.SHEET_OPEN,
            GameFeedbackEvent.COIN_CLINK to SoundEffect.COIN,
            GameFeedbackEvent.CASH_TILL to SoundEffect.TILL,
            GameFeedbackEvent.SCHOOL_BELL to SoundEffect.SCHOOL_BELL,
            GameFeedbackEvent.PHONE_BUZZ to SoundEffect.PHONE_BUZZ,
            GameFeedbackEvent.DOOR_KNOCK to SoundEffect.DOOR_KNOCK,
            GameFeedbackEvent.HOSPITAL_BEEP to SoundEffect.HOSPITAL_BEEP,
            GameFeedbackEvent.COURT_GAVEL to SoundEffect.GAVEL,
            GameFeedbackEvent.CELL_DOOR to SoundEffect.CELL_DOOR,
            GameFeedbackEvent.BABY_MILESTONE to SoundEffect.BABY_LAUGH,
            GameFeedbackEvent.WEDDING_BELL to SoundEffect.WEDDING_BELL,
            GameFeedbackEvent.GRADUATION_CHEER to SoundEffect.GRADUATION_CHEER,
            GameFeedbackEvent.SKILL_LEVEL_UP to SoundEffect.LEVEL_UP,
            GameFeedbackEvent.ERROR_ALERT to SoundEffect.ERROR_BUZZ,
            GameFeedbackEvent.CARD_FLIP to SoundEffect.CARD_FLIP,
            GameFeedbackEvent.DICE_ROLL to SoundEffect.DICE_ROLL,
            GameFeedbackEvent.NOTIFICATION_PING to SoundEffect.NOTIFICATION_PING,
            GameFeedbackEvent.HEARTBEAT_SLOW to SoundEffect.HEARTBEAT_SLOW
        )
        expectedNew.forEach { (ev, sfx) ->
            assertEquals(sfx, FeedbackManager.feedbackCueFor(ev).sound)
        }
        manager.release()
    }
}
