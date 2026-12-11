// app/src/main/java/com/maisha/game/data/FlavorInterpolator.kt (modified — holiday placeholders)
package com.maisha.game.data

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CountryFlavor
import com.maisha.game.data.model.HolidayFlavor
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.RelationType
import com.maisha.game.domain.TargetRoleResolver

/**
 * Optional template metadata for events that use country-flavor placeholders.
 * Placeholders are resolved at runtime via [FlavorInterpolator].
 */
data class FlavorTemplate(
    val id: String,
    val genericText: String,
    val placeholders: List<String>
)

object FlavorInterpolator {

    const val PLACEHOLDER_TRANSPORT = "transportMode"
    const val PLACEHOLDER_MONEY_APP = "moneyApp"
    const val PLACEHOLDER_PRIMARY_EXAM = "primaryExam"
    const val PLACEHOLDER_SECONDARY_EXAM = "secondaryExam"
    const val PLACEHOLDER_GREETING = "greeting"
    const val PLACEHOLDER_HOLIDAY_NAME = "holidayName"
    const val PLACEHOLDER_HOLIDAY_DESCRIPTION = "holidayDescription"
    const val PLACEHOLDER_NAME = "name"
    const val PLACEHOLDER_NPC_NAME = "npcName"
    const val PLACEHOLDER_PARTNER_NAME = "partnerName"
    const val PLACEHOLDER_EMPLOYER = "employer"
    const val PLACEHOLDER_CITY = "city"
    const val PLACEHOLDER_CURRENCY = "currency"

    val knownPlaceholders: Set<String> = setOf(
        PLACEHOLDER_TRANSPORT,
        PLACEHOLDER_MONEY_APP,
        PLACEHOLDER_PRIMARY_EXAM,
        PLACEHOLDER_SECONDARY_EXAM,
        PLACEHOLDER_GREETING,
        PLACEHOLDER_HOLIDAY_NAME,
        PLACEHOLDER_HOLIDAY_DESCRIPTION,
        PLACEHOLDER_NAME,
        PLACEHOLDER_NPC_NAME,
        PLACEHOLDER_PARTNER_NAME,
        PLACEHOLDER_EMPLOYER,
        PLACEHOLDER_CITY,
        PLACEHOLDER_CURRENCY
    )

    private val PLACEHOLDER_REGEX = Regex("\\{([A-Za-z0-9_]+)\\}")

    /** Events authored with flavor placeholders (documentation + validation aid). */
    val templateRegistry: List<FlavorTemplate> = listOf(
        FlavorTemplate(
            id = "school_commute",
            genericText = "You ride a {transportMode} to school for the first time.",
            placeholders = listOf(PLACEHOLDER_TRANSPORT)
        ),
        FlavorTemplate(
            id = "secondary_school_choice",
            genericText = "After your {secondaryExam} results, your family debates secondary school options.",
            placeholders = listOf(PLACEHOLDER_SECONDARY_EXAM)
        ),
        FlavorTemplate(
            id = "exam_season",
            genericText = "{secondaryExam} season looms. The revision timetable is pinned to the classroom wall.",
            placeholders = listOf(PLACEHOLDER_SECONDARY_EXAM)
        ),
        FlavorTemplate(
            id = "phone_credit_hustle",
            genericText = "Sell {moneyApp} credit to classmates",
            placeholders = listOf(PLACEHOLDER_MONEY_APP)
        ),
        FlavorTemplate(
            id = "corner_shop_credit",
            genericText = "A small shop selling {moneyApp} credit and snacks near your neighbourhood.",
            placeholders = listOf(PLACEHOLDER_MONEY_APP)
        ),
        FlavorTemplate(
            id = "rainy_commute",
            genericText = "Heavy rains flood the path to school. You miss the {transportMode}.",
            placeholders = listOf(PLACEHOLDER_TRANSPORT)
        ),
        FlavorTemplate(
            id = "school_fees_transfer",
            genericText = "School fees sent through {moneyApp}.",
            placeholders = listOf(PLACEHOLDER_MONEY_APP)
        ),
        FlavorTemplate(
            id = "transport_route_investment",
            genericText = "Invest in a {transportMode} route.",
            placeholders = listOf(PLACEHOLDER_TRANSPORT)
        ),
        FlavorTemplate(
            id = "national_holiday",
            genericText = "{holidayDescription} Families gather to mark {holidayName}.",
            placeholders = listOf(PLACEHOLDER_HOLIDAY_NAME, PLACEHOLDER_HOLIDAY_DESCRIPTION)
        )
    )

    fun containsPlaceholders(text: String): Boolean =
        text.contains('{') && knownPlaceholders.any { placeholder ->
            "{$placeholder}" in text
        }

    /** Returns any `{token}` names in [text] not in [knownPlaceholders]. */
    fun findUnsupportedPlaceholders(text: String): List<String> {
        if (!text.contains('{')) return emptyList()
        return PLACEHOLDER_REGEX.findAll(text)
            .map { it.groupValues[1] }
            .filter { it !in knownPlaceholders }
            .distinct()
            .toList()
    }

    /**
     * Resolves country-flavor placeholders plus `{city}` and `{currency}`. Prefer the
     * [Character]-aware overload when rendering for a live [Character] so `{name}`, `{npcName}`,
     * `{partnerName}`, and `{employer}` also resolve dynamically.
     */
    fun interpolate(text: String, flavor: CountryFlavor, holiday: HolidayFlavor? = null): String {
        if (!text.contains('{')) return text
        val country = CountryCatalog.getCountry(flavor.countryCode)
        var resolved = text
        resolved = resolved.replace("{${PLACEHOLDER_TRANSPORT}}", flavor.commonTransportMode)
        resolved = resolved.replace("{${PLACEHOLDER_PRIMARY_EXAM}}", flavor.primaryExamName)
        resolved = resolved.replace("{${PLACEHOLDER_SECONDARY_EXAM}}", flavor.secondaryExamName)
        resolved = resolved.replace(
            "{${PLACEHOLDER_MONEY_APP}}",
            flavor.popularMoneyAppOrBank ?: "mobile banking"
        )
        resolved = resolved.replace(
            "{${PLACEHOLDER_GREETING}}",
            flavor.greetingPhrase ?: "Hello"
        )
        val resolvedHoliday = holiday ?: flavor.notableHolidays.firstOrNull()
        resolved = resolved.replace(
            "{${PLACEHOLDER_HOLIDAY_NAME}}",
            resolvedHoliday?.name ?: "National Holiday"
        )
        resolved = resolved.replace(
            "{${PLACEHOLDER_HOLIDAY_DESCRIPTION}}",
            resolvedHoliday?.approxAgeRelevantDescription
                ?: "Families and neighbors gather to mark traditional celebrations."
        )
        resolved = resolved.replace("{${PLACEHOLDER_CITY}}", flavor.majorCity)
        resolved = resolved.replace("{${PLACEHOLDER_CURRENCY}}", country.currencyCode)
        // Safe neutral fallbacks when called without a Character context (e.g. country-only previews/tests).
        resolved = resolved.replace("{${PLACEHOLDER_NAME}}", "Player")
        resolved = resolved.replace("{${PLACEHOLDER_NPC_NAME}}", "someone close")
        resolved = resolved.replace("{${PLACEHOLDER_PARTNER_NAME}}", "your partner")
        resolved = resolved.replace("{${PLACEHOLDER_EMPLOYER}}", "your workplace")
        return resolved
    }

    /**
     * Resolves all Schema 2.0 character, NPC, employer, city, currency, and country placeholders.
     */
    fun interpolate(
        text: String,
        character: Character,
        event: LifeEvent? = null,
        flavor: CountryFlavor = CountryCatalog.flavorFor(character.countryCode),
        holiday: HolidayFlavor? = null
    ): String {
        if (!text.contains('{')) return text
        val partnerName = character.family
            .firstOrNull { it.relation == RelationType.SPOUSE }
            ?.name
            ?: "your partner"
        val employer = character.career.companyName
            ?.takeIf { it.isNotBlank() }
            ?: character.career.currentJob?.title
            ?: "your workplace"
        val npcName = TargetRoleResolver.resolveNpcName(character, event)

        var resolved = text
        resolved = resolved.replace("{${PLACEHOLDER_NAME}}", character.name)
        resolved = resolved.replace("{${PLACEHOLDER_NPC_NAME}}", npcName)
        resolved = resolved.replace("{${PLACEHOLDER_PARTNER_NAME}}", partnerName)
        resolved = resolved.replace("{${PLACEHOLDER_EMPLOYER}}", employer)
        return interpolate(resolved, flavor, holiday)
    }

    fun resolveEvent(
        event: LifeEvent,
        countryCode: String,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): LifeEvent {
        val flavor = CountryCatalog.flavorFor(countryCode)
        val holiday = pickHolidayForEvent(event, flavor, random)
        return resolveEventWithFlavor(event, flavor, holiday, character = null)
    }

    fun resolveEvent(
        event: LifeEvent,
        character: Character,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): LifeEvent {
        val flavor = CountryCatalog.flavorFor(character.countryCode)
        val holiday = pickHolidayForEvent(event, flavor, random)
        return resolveEventWithFlavor(event, flavor, holiday, character = character)
    }

    fun resolveHolidayEvent(
        event: LifeEvent,
        countryCode: String,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): LifeEvent? {
        val flavor = CountryCatalog.flavorFor(countryCode)
        val holiday = flavor.notableHolidays.randomOrNull(random) ?: return null
        return resolveEventWithFlavor(event, flavor, holiday, character = null)
    }

    fun resolveHolidayEvent(
        event: LifeEvent,
        character: Character,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): LifeEvent? {
        val flavor = CountryCatalog.flavorFor(character.countryCode)
        val holiday = flavor.notableHolidays.randomOrNull(random) ?: return null
        return resolveEventWithFlavor(event, flavor, holiday, character = character)
    }

    private fun pickHolidayForEvent(
        event: LifeEvent,
        flavor: CountryFlavor,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): HolidayFlavor? {
        if (HOLIDAY_TAG !in event.tags) return null
        return flavor.notableHolidays.randomOrNull(random)
    }

    private fun resolveEventWithFlavor(
        event: LifeEvent,
        flavor: CountryFlavor,
        holiday: HolidayFlavor?,
        character: Character?
    ): LifeEvent {
        fun resolveText(raw: String): String = if (character != null) {
            interpolate(raw, character, event, flavor, holiday)
        } else {
            interpolate(raw, flavor, holiday)
        }

        val needsText = containsPlaceholders(event.text)
        val needsChoices = event.choices.any { choice ->
            containsPlaceholders(choice.label) ||
                containsPlaceholders(choice.resultText) ||
                choice.outcomes.any { containsPlaceholders(it.resultText) } ||
                choice.schedules.any { it.hint != null && containsPlaceholders(it.hint) }
        }
        if (!needsText && !needsChoices) return event

        return event.copy(
            text = resolveText(event.text),
            choices = event.choices.map { choice ->
                choice.copy(
                    label = resolveText(choice.label),
                    resultText = resolveText(choice.resultText),
                    outcomes = choice.outcomes.map { outcome ->
                        outcome.copy(
                            resultText = resolveText(outcome.resultText),
                            schedules = outcome.schedules.map { spec ->
                                spec.copy(hint = spec.hint?.let(::resolveText))
                            }
                        )
                    },
                    schedules = choice.schedules.map { spec ->
                        spec.copy(hint = spec.hint?.let(::resolveText))
                    }
                )
            }
        )
    }

    const val HOLIDAY_TAG = "holiday"
}
