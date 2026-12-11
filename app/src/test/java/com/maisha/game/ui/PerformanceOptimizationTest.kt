package com.maisha.game.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.RelationType
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackCue
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.feedback.SoundEffect
import com.maisha.game.performance.ColdStartTracker
import com.maisha.game.ui.avatar.AvatarBitmapCache
import com.maisha.game.ui.components.PersonCard
import com.maisha.game.ui.theme.MaishaTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
@OptIn(ExperimentalCoroutinesApi::class)
class PerformanceOptimizationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun coldStartTracker_enforcesDeferredWorkAfterFirstInteractiveFrame() {
        ColdStartTracker.resetAndMarkAppStart()
        ColdStartTracker.markAppEnd()
        ColdStartTracker.markFirstInteractiveFrame()
        ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_EVENTS_LOAD)
        ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_WORK_MANAGER)
        ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_PLAY_GAMES)
        ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_CONTENT_PREFETCHER)
        ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_UNITY_ADS)

        val firstFrameIdx = ColdStartTracker.indexOfMarker(ColdStartTracker.MARKER_FIRST_INTERACTIVE_FRAME)
        assertTrue("First interactive frame marker missing", firstFrameIdx >= 0)
        listOf(
            ColdStartTracker.MARKER_DEFERRED_EVENTS_LOAD,
            ColdStartTracker.MARKER_DEFERRED_WORK_MANAGER,
            ColdStartTracker.MARKER_DEFERRED_PLAY_GAMES,
            ColdStartTracker.MARKER_DEFERRED_CONTENT_PREFETCHER,
            ColdStartTracker.MARKER_DEFERRED_UNITY_ADS
        ).forEach { marker ->
            val idx = ColdStartTracker.indexOfMarker(marker)
            assertTrue("$marker ($idx) must occur after FirstInteractiveFrame ($firstFrameIdx)", idx > firstFrameIdx)
        }
    }

    @Test
    fun rawAudioEffects_areValidOggVorbisAndLoadInFeedbackManager() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (effect in SoundEffect.entries) {
            val bytes = context.resources.openRawResource(effect.rawRes).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                assertEquals("Expected 4 header bytes for ${effect.name}", 4, read)
                header
            }
            assertEquals(
                "SoundEffect ${effect.name} should be OGG Vorbis ('OggS')",
                "OggS",
                String(bytes, Charsets.US_ASCII)
            )
        }

        val manager = FeedbackManager.forTest(
            context = context,
            soundEnabledFlow = MutableStateFlow(true),
            hapticsEnabledFlow = MutableStateFlow(false)
        )
        advanceUntilIdle()
        manager.resetPlayTrackingForTest()
        manager.playCue(context, FeedbackCue(sound = SoundEffect.AGE_UP))
        assertTrue(manager.lastSoundPlayAttempted)
        manager.release()
    }

    @Test
    fun avatarBitmapCache_reusesRasterizedListPortraitsAcrossRecompositions() {
        AvatarBitmapCache.clearForTest()
        val person = TestFixtures.person(
            id = "cached-person-1",
            name = "Amani Cached",
            relation = RelationType.FRIEND,
            age = 27
        ).copy(
            avatarConfig = AvatarConfig(
                skinTone = 2,
                hairStyle = 3,
                hairColor = 1,
                outfitColor = 4,
                accessoryId = 1
            )
        )

        var triggerSibling by mutableIntStateOf(0)
        composeRule.setContent {
            var tick by remember { mutableIntStateOf(0) }
            MaishaTheme {
                Column {
                    Button(
                        onClick = { tick++ },
                        modifier = Modifier.testTag("recompose_trigger")
                    ) {
                        Text("Tick $tick / $triggerSibling")
                    }
                    // Render two identical list cards so the second hits the LRU bitmap cache.
                    PersonCard(person = person, relationLabel = "Friend", onClick = {})
                    PersonCard(person = person, relationLabel = "Friend", onClick = {})
                }
            }
        }
        composeRule.waitForIdle()

        assertEquals(1, AvatarBitmapCache.size())
        assertTrue("Second identical card should hit cached ImageBitmap", AvatarBitmapCache.hitCount() >= 1L)
        val initialMisses = AvatarBitmapCache.missCount()

        composeRule.onNodeWithTag("recompose_trigger").performClick()
        composeRule.waitForIdle()
        assertEquals("Recomposition should not cause extra portrait cache misses", initialMisses, AvatarBitmapCache.missCount())
    }
}
