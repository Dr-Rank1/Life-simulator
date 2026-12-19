package com.maisha.game.data.events

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.EventOutcome
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.PendingScheduledEvent
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.util.LocaleManager
import com.maisha.game.util.formatCompactMoney
import com.maisha.game.util.formatMoney
import com.maisha.game.util.formatNumber
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class EventLocalizationTokenParityTest {

    private val placeholderRegex = Regex("\\{[A-Za-z0-9_]+\\}")

    private fun extractPlaceholders(text: String): List<String> =
        placeholderRegex.findAll(text).map { it.value }.sorted().toList()

    @Test
    fun allOverlayPacks_preserveBasePlaceholdersAndChoiceCounts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EventRepository(context, FinanceEngine())
        val baseEventsById = repo.allRawEvents().associateBy { it.id }
        assertTrue("Expected full English base event pool", baseEventsById.size >= 1400)

        var auditedOverlays = 0
        for (lang in LocaleManager.supportedLanguages) {
            if (lang.code == LocaleManager.LANG_EN) continue
            val overlayMap = repo.overlayForLanguage(lang.code)
            for ((eventId, overlay) in overlayMap) {
                auditedOverlays++
                val base = baseEventsById[eventId]
                assertNotNull("Overlay for $eventId ($lang) must match a base English event", base)
                base!!

                overlay.text?.takeIf { it.isNotBlank() }?.let { ovText ->
                    assertEquals(
                        "Placeholder mismatch in $eventId.text [$lang]",
                        extractPlaceholders(base.text),
                        extractPlaceholders(ovText)
                    )
                }

                val ovChoices = overlay.choices.orEmpty()
                assertTrue(
                    "Overlay $eventId [$lang] has ${ovChoices.size} choices > base ${base.choices.size}",
                    ovChoices.size <= base.choices.size
                )
                ovChoices.forEachIndexed { idx, ovChoice ->
                    val baseChoice = base.choices[idx]
                    ovChoice.label?.takeIf { it.isNotBlank() }?.let { label ->
                        assertEquals(
                            "Placeholder mismatch in $eventId.choices[$idx].label [$lang]",
                            extractPlaceholders(baseChoice.label),
                            extractPlaceholders(label)
                        )
                    }
                    ovChoice.resultText?.takeIf { it.isNotBlank() }?.let { rt ->
                        assertEquals(
                            "Placeholder mismatch in $eventId.choices[$idx].resultText [$lang]",
                            extractPlaceholders(baseChoice.resultText),
                            extractPlaceholders(rt)
                        )
                    }
                    ovChoice.outcomeResultTexts?.forEachIndexed { oIdx, ort ->
                        val baseOutcome = baseChoice.outcomes.getOrNull(oIdx)
                        assertNotNull("Extra outcome text at $eventId[$idx][$oIdx] [$lang]", baseOutcome)
                        assertEquals(
                            "Placeholder mismatch in $eventId[$idx].outcome[$oIdx] [$lang]",
                            extractPlaceholders(baseOutcome!!.resultText),
                            extractPlaceholders(ort)
                        )
                    }
                }
            }
        }
        assertTrue("Expected starter Swahili overlay pack to be audited", auditedOverlays >= 15)
    }

    @Test
    fun swahiliOverlay_mergesOverEnglishPreservingPlaceholdersAndMechanics() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EventRepository(context, FinanceEngine())
        val kenyanChild = TestFixtures.character(age = 4, countryCode = "KE")

        val localizedSchool = repo.findLocalizedById("starting_school", LocaleManager.LANG_SW, kenyanChild)
        assertNotNull(localizedSchool)
        assertTrue(
            "Expected Swahili text with interpolated Kenyan transport mode",
            localizedSchool!!.text.contains("chekechea") &&
                !localizedSchool.text.contains("{transportMode}")
        )
        assertEquals(listOf("one_time", "milestone", "school"), localizedSchool.tags)
        assertEquals(3, localizedSchool.choices.size)
        assertEquals(3, localizedSchool.choices[0].statEffects["smarts"])

        // Untranslated event in a non-covered pack cleanly falls back to English
        val fallbackEvent = repo.findLocalizedById("birth_world", LocaleManager.LANG_DE, kenyanChild)
        assertNotNull(fallbackEvent)
        assertTrue(fallbackEvent!!.text.contains("born at the local hospital"))
    }

    @Test
    fun overlay_mergesChoiceOutcomesAndScheduledEventsCorrectly() {
        val baseEvent = LifeEvent(
            id = "sched_custom_arc",
            minAge = 20,
            maxAge = 40,
            text = "A partner messages you in {city}.",
            weight = 5,
            tags = listOf(EventRepository.SCHEDULED_ONLY_TAG),
            choices = listOf(
                EventChoice(
                    label = "Reply via {moneyApp}",
                    resultText = "Fallback",
                    statEffects = mapOf("smarts" to 4),
                    outcomes = listOf(
                        EventOutcome(id = "win", weight = 70, resultText = "Won in {city}"),
                        EventOutcome(id = "loss", weight = 30, resultText = "Lost in {city}")
                    )
                )
            )
        )
        val swOverlay = LocalizedEventOverlay(
            id = "sched_custom_arc",
            text = "Mshirika anakutumia ujumbe katika {city}.",
            choices = listOf(
                LocalizedEventChoiceOverlay(
                    label = "Jibu kupitia {moneyApp}",
                    outcomes = listOf(
                        LocalizedEventOutcomeOverlay(id = "win", resultText = "Umeshinda katika {city}"),
                        LocalizedEventOutcomeOverlay(id = "loss", resultText = "Umepoteza katika {city}")
                    )
                )
            )
        )
        val repo = EventRepository.forTesting(
            events = listOf(baseEvent),
            overlaysByLang = mapOf(LocaleManager.LANG_SW to mapOf("sched_custom_arc" to swOverlay))
        )
        val keChar = TestFixtures.character(age = 25, countryCode = "KE")
        val resolved = repo.resolveScheduledEvent(
            pending = PendingScheduledEvent(eventId = "sched_custom_arc", triggerAge = 25),
            character = keChar,
            usedIds = emptySet(),
            languageCode = LocaleManager.LANG_SW
        )
        assertNotNull(resolved)
        assertTrue(resolved!!.text.contains("Mshirika"))
        assertFalse(resolved.text.contains("{city}"))
        assertEquals(4, resolved.choices[0].statEffects["smarts"])
        assertFalse(resolved.choices[0].label.contains("{moneyApp}"))
        assertTrue(resolved.choices[0].outcomes[0].resultText.contains("Umeshinda"))
    }

    @Test
    fun localeManager_normalizesLegacyAndRegionalTags() {
        assertEquals(LocaleManager.LANG_ID, LocaleManager.normalizeLanguageCode("in"))
        assertEquals(LocaleManager.LANG_ID, LocaleManager.normalizeLanguageCode("in_ID"))
        assertEquals(LocaleManager.LANG_ID, LocaleManager.normalizeLanguageCode("id-ID"))
        assertEquals(LocaleManager.LANG_FIL, LocaleManager.normalizeLanguageCode("tl"))
        assertEquals(LocaleManager.LANG_FIL, LocaleManager.normalizeLanguageCode("fil-PH"))
        assertEquals(LocaleManager.LANG_AR, LocaleManager.normalizeLanguageCode("ar-EG"))
        assertEquals(LocaleManager.LANG_EN, LocaleManager.normalizeLanguageCode("xx-unknown"))
        assertTrue(LocaleManager.isRtlLanguage("ar"))
        assertTrue(LocaleManager.isRtlLanguage("ar-SA"))
        assertFalse(LocaleManager.isRtlLanguage("sw"))
        assertEquals(11, LocaleManager.supportedLanguages.size)
    }

    @Test
    fun formatUtils_formatsCurrencyAndCompactAmountsAcrossLocales() {
        val deCompact = formatCompactMoney(1_500_000, countryCode = "DE", locale = Locale.GERMAN)
        assertEquals("€1,5M", deCompact)

        val enCompact = formatCompactMoney(1_500_000, countryCode = "DE", locale = Locale.US)
        assertEquals("€1.5M", enCompact)

        val deMoney = formatMoney(25_000, countryCode = "KE", locale = Locale.GERMAN)
        assertTrue("Expected KSh prefix and German separator in $deMoney", deMoney.startsWith("KSh") && deMoney.contains("25.000"))

        val jpNum = formatNumber(12_345, Locale.JAPAN)
        assertEquals("12,345", jpNum)
    }

    @Test
    fun plurals_avoidOneYearsBugsAcrossAllSupportedLocales() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val localeTags = listOf(
            "en", "sw", "ar", "fr", "pt", "es", "de", "hi", "in", "ja", "fil"
        )
        val pluralTwoArgs = listOf(
            R.plurals.immigration_status_summary,
            R.plurals.format_visa_status,
            R.plurals.share_family_married_kids
        )
        val pluralOneArg = listOf(
            R.plurals.child_count,
            R.plurals.years_remaining,
            R.plurals.untreated_conditions_count,
            R.plurals.eligible_jobs_count,
            R.plurals.actions_left_count,
            R.plurals.life_year_events_count,
            R.plurals.actions_zone_count,
            R.plurals.visa_years_chip,
            R.plurals.msg_in_prison,
            R.plurals.msg_incarcerated,
            R.plurals.msg_crime_caught,
            R.plurals.year_recap_visa_tick,
            R.plurals.year_recap_quest_streak,
            R.plurals.year_recap_quests_done,
            R.plurals.btn_show_earlier_years,
            R.plurals.share_family_kids_only,
            R.plurals.format_heirloom_generations,
            R.plurals.court_plea_reduced_exposure,
            R.plurals.highlight_title_crime_arrested,
            R.plurals.highlight_title_crime_escape,
            R.plurals.will_estate_preserved_fmt,
            R.plurals.ancestry_vault_heirlooms_count,
            R.plurals.ancestry_vault_estates_count
        )

        for (tag in localeTags) {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            val locRes = baseContext.createConfigurationContext(config).resources
            for (resId in pluralOneArg) {
                for (qty in listOf(0, 1, 2, 5, 11)) {
                    val rendered = locRes.getQuantityString(resId, qty, qty)
                    assertTrue("Empty plural for $tag qty=$qty", rendered.isNotBlank())
                    if (tag == "en" && qty == 1) {
                        assertFalse("Singular English bug in '$rendered'", rendered.contains("1 years") || rendered.contains("1 kids") || rendered.contains("1 events"))
                    }
                }
            }
            for (resId in pluralTwoArgs) {
                for (qty in listOf(0, 1, 2, 5, 11)) {
                    val rendered = locRes.getQuantityString(resId, qty, "Amani", qty)
                    assertTrue("Empty 2-arg plural for $tag qty=$qty", rendered.isNotBlank())
                }
            }
        }
    }
}
