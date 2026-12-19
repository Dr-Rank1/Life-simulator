package com.maisha.game.feedback

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.maisha.game.BuildConfig
import com.maisha.game.R
import com.maisha.game.ui.settings.SettingsUiState
import java.io.File

/**
 * Generates an anonymized, local-only diagnostic text report for player-initiated
 * feedback sharing via Android's standard share sheet. Never includes character names,
 * balances, credentials, or ad identifiers.
 */
object FeedbackReportExporter {

    fun buildDiagnosticReport(
        uiState: SettingsUiState,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        sdkInt: Int = Build.VERSION.SDK_INT,
        deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}"
    ): String = buildString {
        appendLine("Maisha Life Simulator — Local Diagnostic Snapshot")
        appendLine("==============================================")
        appendLine("Version: $versionName ($versionCode)")
        appendLine("Android SDK: $sdkInt | Device: $deviceModel")
        appendLine("Language: ${uiState.language}")
        appendLine("Visual quality: ${uiState.performanceTierSetting.name} -> ${uiState.resolvedPerformanceTier.name}")
        appendLine("Reduce motion: ${uiState.reduceMotion} (system=${uiState.systemAnimatorScaleZero})")
        appendLine("Text scale: ${uiState.textScaleMultiplier}x")
        appendLine("Audio: music=${uiState.musicEnabled} (${(uiState.musicVolume * 100).toInt()}%), sfx=${uiState.soundEnabled} (${(uiState.sfxVolume * 100).toInt()}%), haptics=${uiState.hapticsEnabled} (${(uiState.hapticIntensity * 100).toInt()}%)")
        appendLine("Comfort filters: violence=${uiState.allowViolenceAndCrime}, romance=${uiState.allowMatureRomance}, substance=${uiState.allowSubstanceUse}, death=${uiState.allowDeathAndSelfHarm}")
        appendLine("Privacy preferences: personalizedAds=${uiState.adPersonalizationConsent}, underAgeRestricted=${uiState.underAgeAdRestricted}")
        appendLine("Active save slots: ${uiState.slots.count { !it.isEmpty }}/${uiState.slots.size}")
        appendLine()
        appendLine("Please describe your feedback or issue above this section before sending.")
    }

    fun writeDiagnosticFile(context: Context, reportText: String): File {
        val dir = File(context.cacheDir, "feedback").apply { mkdirs() }
        val outFile = File(dir, "maisha_diagnostics.txt")
        outFile.writeText(reportText, Charsets.UTF_8)
        return outFile
    }

    fun createShareChooserIntent(context: Context, uiState: SettingsUiState): Intent =
        createShareChooserIntent(context, uiState, FileProvider::getUriForFile)

    internal fun createShareChooserIntent(
        context: Context,
        uiState: SettingsUiState,
        uriResolver: (Context, String, File) -> Uri
    ): Intent {
        val report = buildDiagnosticReport(uiState)
        val file = writeDiagnosticFile(context, report)
        val uri = uriResolver(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.feedback_email_subject, BuildConfig.VERSION_NAME)
            )
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.feedback_share_body_hint))
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(
            sendIntent,
            context.getString(R.string.settings_send_feedback)
        )
    }
}
