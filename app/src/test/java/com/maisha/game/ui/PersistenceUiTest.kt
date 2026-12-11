package com.maisha.game.ui

import android.app.Activity
import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.AchievementRepository
import com.maisha.game.data.local.AchievementDao
import com.maisha.game.data.local.CharacterDao
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.GameDatabaseAccess
import com.maisha.game.data.local.MaishaDatabase
import com.maisha.game.data.local.MaishaSaveCodec
import com.maisha.game.data.local.MaishaSaveDocument
import com.maisha.game.data.local.ProceduralCacheDao
import com.maisha.game.data.local.SavedGameLoadResult
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.data.local.SlotSummary
import com.maisha.game.data.model.DoubleLifeState
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.SecretIdentity
import com.maisha.game.data.model.SecretIdentityType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.remote.CloudSaveGateway
import com.maisha.game.data.remote.CloudSnapshotFetchResult
import com.maisha.game.data.remote.CloudSnapshotPushResult
import com.maisha.game.domain.TestFixtures
import com.maisha.game.notifications.NotificationScheduler
import com.maisha.game.performance.PerformanceTierMonitor
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.settings.SettingsViewModel
import com.maisha.game.ui.slots.CloudConflictState
import com.maisha.game.ui.slots.SlotPickerScreen
import com.maisha.game.ui.slots.SlotPickerUiState
import com.maisha.game.ui.slots.SlotPickerViewModel
import com.maisha.game.ui.theme.MaishaTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w360dp-h1800dp")
class PersistenceUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private val openDbs = mutableListOf<MaishaDatabase>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        openDbs.forEach { runCatching { it.close() } }
        openDbs.clear()
    }

    @Test
    fun corruptedSlotCard_rendersRestoreBackupBeforeClearAndInvokesRestore(): Unit {
        var restoredSlotId = -1
        val restoreLabel = context.getString(R.string.btn_restore_backup)
        val clearLabel = context.getString(R.string.btn_clear_and_start_fresh)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
                MaishaTheme {
                    SlotPickerScreen(
                        uiState = SlotPickerUiState(
                            isLoading = false,
                            slots = listOf(
                                SlotSummary(
                                    slotId = 0,
                                    name = "Damaged Life",
                                    age = 24,
                                    alive = true,
                                    isEmpty = false,
                                    isCorrupted = true,
                                    countryCode = "US",
                                    hasBackup = true,
                                    backupName = "Amina",
                                    backupAge = 23
                                )
                            )
                        ),
                        onContinue = {},
                        onViewSummary = {},
                        onStartNewLife = {},
                        onConfirmOverwrite = {},
                        onDismissOverwrite = {},
                        onClearCorruptedSlot = {},
                        onConfirmClearCorrupted = {},
                        onDismissClearCorrupted = {},
                        onOpenSettings = {},
                        onRestoreBackup = { restoredSlotId = it }
                    )
                }
            }
        }

        val restoreNode = composeRule.onNodeWithText(restoreLabel)
        val clearNode = composeRule.onNodeWithText(clearLabel)

        restoreNode.assertIsDisplayed()
        clearNode.assertIsDisplayed()
        assertTrue(
            "Restore Backup must appear vertically before Clear & Start Fresh",
            restoreNode.getBoundsInRoot().top < clearNode.getBoundsInRoot().top
        )

        restoreNode.performClick()
        assertEquals(0, restoredSlotId)
    }

    @Test
    fun cloudConflictChooser_showsBothSidesAndNeverOverwritesSilently(): Unit = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MaishaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDbs += db
        val access = InMemoryDbAccess(db)
        val repo = CharacterRepository(access)
        val coordinator = SlotAutosaveCoordinator(repo, debounceMillis = 50L)

        val localChar = TestFixtures.character(
            name = "Tariq Local",
            age = 27,
            countryCode = "EG",
            stats = Stats(money = 45_000),
            finance = PersonalFinanceState(creditScore = 690)
        )
        val cloudChar = TestFixtures.character(
            name = "Tariq Cloud",
            age = 31,
            countryCode = "US",
            stats = Stats(money = 190_000),
            finance = PersonalFinanceState(creditScore = 760),
            doubleLife = DoubleLifeState(
                activeSecret = SecretIdentity(SecretIdentityType.HIDDEN_CREATOR, "Mask", "Editing")
            )
        )
        repo.saveGame(0, localChar, emptySet(), savedAtMillis = 1_700_000_000_000L)

        val cloudDoc = MaishaSaveDocument(
            formatVersion = MaishaSaveDocument.CURRENT_FORMAT_VERSION,
            lastSavedAtMillis = 1_700_100_000_000L,
            character = cloudChar,
            triggeredEventIds = setOf("cloud_ev")
        )
        val fakeCloud = FakeCloudSaveGateway(
            signedIn = true,
            snapshots = mutableMapOf(0 to cloudDoc)
        )

        val vm = SlotPickerViewModel(context, repo, coordinator, fakeCloud)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        vm.onSyncCloud(activity)
        waitUntil { vm.uiState.value.pendingCloudConflict != null }

        // Local DB must NOT be overwritten silently
        val unchangedLocal = (repo.loadGame(0) as SavedGameLoadResult.Success).game.character
        assertEquals("Tariq Local", unchangedLocal.name)

        val conflict = vm.uiState.value.pendingCloudConflict!!
        assertEquals("Tariq Local", conflict.localMetadata.name)
        assertEquals("Tariq Cloud", conflict.cloudMetadata.name)
        assertEquals("EG", conflict.localMetadata.countryCode)
        assertEquals("US", conflict.cloudMetadata.countryCode)

        // Render conflict UI at 360dp / 1.3x font scale and verify metadata + buttons
        var keptDevice = false
        var usedCloud = false
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
                MaishaTheme {
                    SlotPickerScreen(
                        uiState = SlotPickerUiState(
                            isLoading = false,
                            slots = emptyList(),
                            pendingCloudConflict = conflict
                        ),
                        onContinue = {},
                        onViewSummary = {},
                        onStartNewLife = {},
                        onConfirmOverwrite = {},
                        onDismissOverwrite = {},
                        onClearCorruptedSlot = {},
                        onConfirmClearCorrupted = {},
                        onDismissClearCorrupted = {},
                        onOpenSettings = {},
                        onKeepDeviceSaveConflict = { keptDevice = true },
                        onUseCloudSaveConflict = { usedCloud = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.conflict_field_name, "Tariq Local"))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.conflict_field_name, "Tariq Cloud"))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.btn_keep_device_save))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.btn_use_cloud_save))
            .assertIsDisplayed()
            .performClick()

        assertTrue(usedCloud)
        assertEquals(false, keptDevice)

        // Applying cloud resolution in VM imports cloud snapshot cleanly
        vm.onResolveCloudConflictUseCloud()
        waitUntil { vm.uiState.value.pendingCloudConflict == null }
        val loadedAfterChoice = (repo.loadGame(0) as SavedGameLoadResult.Success).game
        assertEquals("Tariq Cloud", loadedAfterChoice.character.name)
        assertEquals(760, loadedAfterChoice.character.finance.creditScore)
        assertEquals("Mask", loadedAfterChoice.character.doubleLife.activeSecret?.codename)
    }

    @Test
    fun settingsExportImportControlsWorkAt360dpFontScale13AndConfirmBeforeOverwrite(): Unit = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, MaishaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDbs += db
        val access = InMemoryDbAccess(db)
        val repo = CharacterRepository(access)
        val coordinator = SlotAutosaveCoordinator(repo, debounceMillis = 50L)
        val settingsRepo = SettingsRepository(context)
        val vm = SettingsViewModel(
            context = context,
            settingsRepository = settingsRepo,
            characterRepository = repo,
            autosaveCoordinator = coordinator,
            achievementRepository = AchievementRepository(access),
            notificationScheduler = NotificationScheduler.forTesting(),
            performanceTierMonitor = PerformanceTierMonitor(context, settingsRepo)
        )

        val collectJob = launch { vm.uiState.collect {} }

        val slot0Char = TestFixtures.character(name = "Existing Slot 0", age = 22, countryCode = "KE")
        val exportedSource = TestFixtures.character(
            name = "Imported Legend",
            age = 39,
            countryCode = "JP",
            stats = Stats(money = 400_000),
            finance = PersonalFinanceState(creditScore = 795, countryInstrumentId = "nisa_jp", countryInstrumentBalance = 120_000)
        )
        repo.saveGame(0, slot0Char, emptySet())
        val importJson = MaishaSaveCodec.encode(exportedSource, setOf("ev_jp"), 1_700_050_000_000L)

        // Occupied target slot must prompt confirmation first (not silently overwrite)
        vm.handleImportRawJson(0, importJson)
        waitUntil { vm.uiState.value.pendingImportPreview != null }
        assertNotNull(vm.uiState.value.pendingImportPreview)
        assertEquals("Existing Slot 0", (repo.loadGame(0) as SavedGameLoadResult.Success).game.character.name)

        // Confirming import replaces slot 0 cleanly while backing up overwritten slot 0
        vm.onConfirmImport()
        waitUntil {
            vm.uiState.value.pendingImportPreview == null &&
                vm.uiState.value.slots.firstOrNull { s -> s.slotId == 0 }?.name == "Imported Legend"
        }
        val imported = (repo.loadGame(0) as SavedGameLoadResult.Success).game.character
        assertEquals("Imported Legend", imported.name)
        assertEquals(795, imported.finance.creditScore)
        assertEquals(120_000, imported.finance.countryInstrumentBalance)
        assertNotNull(db.characterDao().getBackup(0))

        // Invalid JSON shows error status and clears preview
        vm.handleImportRawJson(1, "{not a maisha file")
        waitUntil {
            vm.uiState.value.dataTransferStatus == context.getString(R.string.msg_import_invalid)
        }
        assertNull(vm.uiState.value.pendingImportPreview)

        // End-to-end Uri stream Export (slot 0 -> .maisha file) & Import (file -> empty slot 1)
        val safFile = java.io.File(context.cacheDir, "slot_export_test.maisha")
        safFile.delete()
        val safUri = android.net.Uri.fromFile(safFile)
        vm.onExportSlotToUri(0, safUri)
        waitUntil {
            safFile.exists() && safFile.length() > 0 &&
                vm.uiState.value.dataTransferStatus == context.getString(R.string.msg_export_success, 1)
        }
        vm.onImportSlotFromUri(1, safUri)
        waitUntil {
            vm.uiState.value.slots.firstOrNull { s -> s.slotId == 1 }?.name == "Imported Legend"
        }
        val importedViaUri = (repo.loadGame(1) as SavedGameLoadResult.Success).game.character
        assertEquals(imported, importedViaUri)
        safFile.delete()
        collectJob.cancel()

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
                MaishaTheme {
                    SettingsScreen(
                        uiState = SettingsUiState(
                            slots = listOf(
                                SlotSummary(0, "Imported Legend", 39, true, isEmpty = false, countryCode = "JP"),
                                SlotSummary(1, null, null, null, isEmpty = true),
                                SlotSummary(2, null, null, null, isEmpty = true)
                            ),
                            selectedDataSlotId = 0
                        ),
                        onBack = {},
                        onSoundChanged = {},
                        onHapticsChanged = {},
                        onNotificationsChanged = {},
                        onLanguageSelected = {},
                        onResetAllDataRequested = {},
                        onConfirmResetAllData = {},
                        onDismissResetConfirm = {},
                        onFlagFallbackChanged = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_export_import_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.btn_export_slot))
            .performScrollTo()
            .assertIsEnabled()
        composeRule.onNodeWithText(context.getString(R.string.btn_import_slot))
            .performScrollTo()
            .assertIsEnabled()
    }

    private fun waitUntil(predicate: () -> Boolean) {
        repeat(60) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15)
        }
        error("Timed out waiting for condition")
    }

    private class InMemoryDbAccess(private val db: MaishaDatabase) : GameDatabaseAccess {
        override val isAvailable: Boolean = true
        override val characterDao: CharacterDao = db.characterDao()
        override val achievementDao: AchievementDao = db.achievementDao()
        override val proceduralCacheDao: ProceduralCacheDao = db.proceduralCacheDao()
    }

    private class FakeCloudSaveGateway(
        private val signedIn: Boolean,
        private val snapshots: MutableMap<Int, MaishaSaveDocument>
    ) : CloudSaveGateway {
        override suspend fun isSignedIn(activity: Activity): Boolean = signedIn

        override suspend fun fetchSlotSnapshot(activity: Activity, slotId: Int): CloudSnapshotFetchResult {
            val doc = snapshots[slotId] ?: return CloudSnapshotFetchResult.NotFound
            return CloudSnapshotFetchResult.Found("maisha_slot_$slotId", doc)
        }

        override suspend fun pushSlotSnapshot(
            activity: Activity,
            slotId: Int,
            documentJson: String,
            allowOverwrite: Boolean
        ): CloudSnapshotPushResult {
            val existing = snapshots[slotId]
            val incoming = (MaishaSaveCodec.decode(documentJson) as com.maisha.game.data.local.MaishaSaveDecodeResult.Success).document
            if (!allowOverwrite && existing != null && (existing.character != incoming.character || existing.triggeredEventIds != incoming.triggeredEventIds)) {
                return CloudSnapshotPushResult.ConflictDetected(existing)
            }
            snapshots[slotId] = incoming
            return CloudSnapshotPushResult.Saved
        }
    }
}
