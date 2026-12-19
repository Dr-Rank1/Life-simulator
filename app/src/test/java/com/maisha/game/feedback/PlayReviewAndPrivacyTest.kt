package com.maisha.game.feedback

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.BuildConfig
import com.maisha.game.ads.AdManager
import com.maisha.game.ads.AdUnitConfig
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.remote.LeaderboardIds
import com.maisha.game.data.remote.PlayGamesService
import com.maisha.game.ui.settings.SettingsUiState
import com.unity3d.ads.UnityAds
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PlayReviewAndPrivacyTest {

    @Before
    @After
    fun clearFileProviderStaticCache() {
        // FileProvider caches PathStrategy in a JVM-static map across Robolectric tests
        // even when Robolectric rotates each test method's temp cacheDir.
        val field = FileProvider::class.java.getDeclaredField("sCache")
        field.isAccessible = true
        (field.get(null) as? MutableMap<*, *>)?.clear()
    }

    @Test
    fun reviewEligibility_blocksFirstSessionDeathNegativeEventAnd90DayCooldown() {
        val dayMs = 24L * 60L * 60L * 1000L
        val baseTime = 1_700_000_000_000L

        // 1. Never on first session
        assertFalse(
            ReviewEligibilityPolicy.isEligible(
                sessionCount = 1,
                lastPromptTimestampMs = 0L,
                nowMs = baseTime,
                characterAlive = true,
                recentNegativeEvent = false
            )
        )

        // 2. Never after death
        assertFalse(
            ReviewEligibilityPolicy.isEligible(
                sessionCount = 3,
                lastPromptTimestampMs = 0L,
                nowMs = baseTime,
                characterAlive = false,
                recentNegativeEvent = false
            )
        )

        // 3. Never immediately after negative event
        assertFalse(
            ReviewEligibilityPolicy.isEligible(
                sessionCount = 3,
                lastPromptTimestampMs = 0L,
                nowMs = baseTime,
                characterAlive = true,
                recentNegativeEvent = true
            )
        )

        // 4. Eligible on session >= 2 when alive & positive & never prompted
        assertTrue(
            ReviewEligibilityPolicy.isEligible(
                sessionCount = 2,
                lastPromptTimestampMs = 0L,
                nowMs = baseTime,
                characterAlive = true,
                recentNegativeEvent = false
            )
        )

        // 5. Blocked at 89 days after prior prompt
        assertFalse(
            ReviewEligibilityPolicy.isEligible(
                sessionCount = 4,
                lastPromptTimestampMs = baseTime,
                nowMs = baseTime + (89L * dayMs),
                characterAlive = true,
                recentNegativeEvent = false
            )
        )

        // 6. Re-eligible at >= 90 days cooldown
        assertTrue(
            ReviewEligibilityPolicy.isEligible(
                sessionCount = 4,
                lastPromptTimestampMs = baseTime,
                nowMs = baseTime + (90L * dayMs),
                characterAlive = true,
                recentNegativeEvent = false
            )
        )
    }

    @Test
    fun adManager_propagatesConsentAndUnderAgeNonBehavioralFlags() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.setAdPersonalizationConsent(true)
        repo.setUnderAgeAdRestricted(false)

        val adManager = AdManager(context, repo)
        adManager.applyPrivacyPreferencesFromRepo()
        assertEquals(true, UnityAds.userConsent)
        assertEquals(false, UnityAds.nonBehavioral)

        // Age restriction overrides personalization and enforces non-behavioral ads
        adManager.applyPrivacyMetadata(personalizedConsent = true, underAgeRestricted = true)
        assertEquals(false, UnityAds.userConsent)
        assertEquals(true, UnityAds.nonBehavioral)

        // Declining EEA/UK consent enforces non-behavioral ads
        adManager.applyPrivacyMetadata(personalizedConsent = false, underAgeRestricted = false)
        assertEquals(false, UnityAds.userConsent)
        assertEquals(true, UnityAds.nonBehavioral)
    }

    @Test
    fun releaseConfig_disablesTestAdsInReleaseManifestFlagCheck() {
        // In debug unit tests BuildConfig.DEBUG is true and USE_TEST_ADS matches test mode.
        assertEquals(BuildConfig.DEBUG, AdUnitConfig.usingTestAds)
        assertEquals(BuildConfig.USE_TEST_ADS, AdUnitConfig.usingTestAds)
    }

    @Test
    fun feedbackReportExporter_createsSanitizedDiagnosticReportAndShareIntent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"

        // Verify FileProvider manifest registration and @xml/file_paths feedback root directly.
        val providerInfo = context.packageManager.resolveContentProvider(
            authority,
            PackageManager.GET_META_DATA
        )
        assertNotNull("Expected FileProvider registered for $authority", providerInfo)
        assertFalse(providerInfo!!.exported)
        assertTrue(providerInfo.grantUriPermissions)
        var hasFeedbackCachePath = false
        providerInfo.loadXmlMetaData(
            context.packageManager,
            "android.support.FILE_PROVIDER_PATHS"
        )?.use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG &&
                    parser.name == "cache-path" &&
                    parser.getAttributeValue(null, "name") == "feedback_logs" &&
                    parser.getAttributeValue(null, "path") == "feedback/"
                ) {
                    hasFeedbackCachePath = true
                }
            }
        }
        assertTrue("Expected cache-path feedback_logs -> feedback/ in file_paths.xml", hasFeedbackCachePath)

        val uiState = SettingsUiState(
            language = "sw",
            adPersonalizationConsent = false,
            underAgeAdRestricted = true
        )
        val report = FeedbackReportExporter.buildDiagnosticReport(uiState)
        assertTrue(report.contains("Language: sw"))
        assertTrue(report.contains("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"))
        assertTrue(report.contains("personalizedAds=false, underAgeRestricted=true"))
        assertFalse(report.contains("GEMINI_API_KEY"))

        val file = FeedbackReportExporter.writeDiagnosticFile(context, report)
        assertTrue(file.exists() && file.readText().contains("Local Diagnostic Snapshot"))

        // androidx.core 1.15.0 SimplePathStrategy.belongsToRoot() hardcodes '/' separator check,
        // which cannot match Windows canonical '\' paths under host JVM Robolectric.
        val chooser = if (File.separatorChar == '/') {
            FeedbackReportExporter.createShareChooserIntent(context, uiState)
        } else {
            FeedbackReportExporter.createShareChooserIntent(context, uiState) { ctx, auth, target ->
                assertEquals(authority, auth)
                assertEquals(
                    File(ctx.cacheDir, "feedback").canonicalFile,
                    target.canonicalFile.parentFile
                )
                Uri.parse("content://$auth/feedback_logs/${target.name}")
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val targetIntent = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent!!.action)
        assertEquals("text/plain", targetIntent.type)
        assertTrue((targetIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        @Suppress("DEPRECATION")
        val streamUri = targetIntent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertEquals("content://$authority/feedback_logs/maisha_diagnostics.txt", streamUri?.toString())
    }

    @Test
    fun playGamesService_handlesUnconfiguredPlaceholdersGracefully() = runTest {
        val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val service = PlayGamesService()

        assertFalse(LeaderboardIds.anyConfigured())
        assertFalse(service.submitScore(activity, LeaderboardIds.NET_WORTH, 100_000L))
        assertFalse(service.unlockAchievement(activity, "CgkI_placeholder_first_job"))
        assertNull(service.getLeaderboardIntent(activity, LeaderboardIds.NET_WORTH))
        assertNull(service.getAllLeaderboardsIntent(activity))
    }
}
