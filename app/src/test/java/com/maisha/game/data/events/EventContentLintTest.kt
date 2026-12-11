package com.maisha.game.data.events

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.FlavorInterpolator
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Business
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.LifeEventList
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.domain.EventConditionEngine
import com.maisha.game.domain.EventTagRegistry
import com.maisha.game.domain.TargetRoleResolver
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * Schema 2.0 quality gate run by both `testDebugUnitTest` and `./gradlew lintEvents`.
 *
 * Enforces:
 * 1. No duplicate event IDs.
 * 2. Known tags, valid `target` roles, and valid `choice.requires` / `outcome.modifiers` syntax.
 * 3. No dangling `requires_event`, `requires_event_<id>`, or `schedules[].eventId` references.
 * 4. Reachable arc steps and scheduled consequences (no cycles, impossible age windows, or orphans).
 * 5. Zero unresolved `{tokens}` across all 15 countries + neutral `XX`.
 * 6. Valid `minAge <= maxAge` inside `0..125`.
 * 7. Non-empty choices with concrete effects on every choice.
 * 8. Sane money bounds both raw and after `EconomyScaler`.
 * 9. Event `text.length <= 280`.
 * 10. Choice `label.length <= 40`.
 * 11. Every `restrictedToCountry` event has a `<id>_world` twin with `restrictedToCountry == null`.
 */
class EventContentLintTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun assetEventsDir(): File = File("src/main/assets/data/events").let {
        if (it.exists()) it else File("app/src/main/assets/data/events")
    }

    private fun loadPackEvents(): List<Pair<String, LifeEvent>> {
        val dir = assetEventsDir()
        require(dir.isDirectory) { "Missing events directory: ${dir.absolutePath}" }
        val files = dir.listFiles { _, name -> name.endsWith(".json") }
            ?.sortedBy { it.name }
            .orEmpty()
        require(files.isNotEmpty()) { "No JSON packs found in ${dir.absolutePath}" }
        return files.flatMap { file ->
            val decoded = json.decodeFromString<LifeEventList>(file.readText(Charsets.UTF_8))
            decoded.events.map { file.name to it }
        }
    }

    @Test
    fun `all event asset packs pass Schema 2_0 content linter invariants`() {
        val entries = loadPackEvents()
        val failures = mutableListOf<String>()
        val eventsById = mutableMapOf<String, LifeEvent>()

        // Rule 1: duplicate ids
        for ((file, event) in entries) {
            if (event.id.isBlank()) {
                failures += "$file :: blank event id"
                continue
            }
            val prev = eventsById.put(event.id, event)
            if (prev != null) {
                failures += "$file :: duplicate event id '${event.id}'"
            }
        }
        val allIds = eventsById.keys
        val scheduledTargetIds = entries.flatMap { (_, ev) ->
            ev.choices.flatMap { ch ->
                ch.schedules.map { it.eventId } + ch.outcomes.flatMap { it.schedules.map { s -> s.eventId } }
            }
        }.toSet()

        val testCharacters = (CountryCatalog.all().map { it.code } + "XX").map { code ->
            sampleCharacterForCountry(code)
        }

        for ((file, event) in entries) {
            val prefix = "$file:${event.id}"

            // Rule 6: age bounds
            if (event.minAge < 0 || event.maxAge > 125 || event.minAge > event.maxAge) {
                failures += "$prefix :: invalid age bounds ${event.minAge}..${event.maxAge}"
            }

            // Rule 9: text length <= 280
            if (event.text.isBlank()) {
                failures += "$prefix :: blank event text"
            } else if (event.text.length > MAX_EVENT_TEXT_LENGTH) {
                failures += "$prefix :: text too long (${event.text.length} > $MAX_EVENT_TEXT_LENGTH)"
            }

            // Rule 2: known tags & target
            for (tag in event.tags) {
                if (!EventTagRegistry.isKnownTag(tag)) {
                    failures += "$prefix :: unknown tag '$tag'"
                }
            }
            if (event.target != null && !TargetRoleResolver.isValidTarget(event.target)) {
                failures += "$prefix :: unknown event.target '${event.target}'"
            }

            // Rule 3: dangling requires_event (field or tag)
            if (!event.requiresEvent.isNullOrBlank() && event.requiresEvent !in allIds) {
                failures += "$prefix :: dangling event.requires_event '${event.requiresEvent}'"
            }
            for (tag in event.tags) {
                if (tag.startsWith("requires_event_")) {
                    val prereqId = tag.removePrefix("requires_event_")
                    if (prereqId !in allIds) {
                        failures += "$prefix :: dangling prerequisite tag '$tag'"
                    }
                }
            }

            // Rule 4: weight & scheduled_only reachability
            if (event.weight <= 0 && EventRepository.SCHEDULED_ONLY_TAG !in event.tags) {
                failures += "$prefix :: non-positive weight ${event.weight} without '${EventRepository.SCHEDULED_ONLY_TAG}'"
            }
            if (EventRepository.SCHEDULED_ONLY_TAG in event.tags && event.id !in scheduledTargetIds) {
                failures += "$prefix :: '${EventRepository.SCHEDULED_ONLY_TAG}' event is never scheduled by any choice"
            }

            // Rule 11: restrictedToCountry must have _world twin
            if (!event.restrictedToCountry.isNullOrBlank()) {
                val twinId = "${event.id}_world"
                val twin = eventsById[twinId]
                if (twin == null) {
                    failures += "$prefix :: restrictedToCountry='${event.restrictedToCountry}' lacks '$twinId' twin"
                } else if (twin.restrictedToCountry != null) {
                    failures += "$prefix :: '$twinId' twin must have restrictedToCountry == null"
                }
            }

            if (event.choices.isEmpty()) {
                failures += "$prefix :: event has no choices"
            }

            event.choices.forEachIndexed { idx, choice ->
                val cPrefix = "$prefix.choices[$idx]"

                // Rule 10: label <= 40 chars
                if (choice.label.isBlank()) {
                    failures += "$cPrefix :: blank choice label"
                } else if (choice.label.length > MAX_CHOICE_LABEL_LENGTH) {
                    failures += "$cPrefix :: label over $MAX_CHOICE_LABEL_LENGTH chars (${choice.label.length}): '${choice.label}'"
                }

                if (choice.resultText.isBlank()) {
                    failures += "$cPrefix :: blank choice resultText"
                }

                // Rule 2: choice.requires & outcome.modifiers syntax
                for (cond in choice.requires) {
                    EventConditionEngine.parseCondition(cond).onFailure { err ->
                        failures += "$cPrefix :: invalid condition '$cond': ${err.message}"
                    }
                }
                if (!choice.requiresEvent.isNullOrBlank() && choice.requiresEvent !in allIds) {
                    failures += "$cPrefix :: dangling choice.requires_event '${choice.requiresEvent}'"
                }

                // Rule 7: choices must have at least one effect (or outcomes)
                if (!choiceHasEffect(choice)) {
                    failures += "$cPrefix :: choice has no effect"
                }

                // Rule 8: money bounds (raw & scaled across all countries)
                validateMoneyBounds(cPrefix, choice.statEffects["money"], failures)

                choice.outcomes.forEachIndexed { oIdx, outcome ->
                    val oPrefix = "$cPrefix.outcomes[$oIdx]"
                    if (outcome.resultText.isBlank()) {
                        failures += "$oPrefix :: blank outcome resultText"
                    }
                    if (outcome.weight <= 0) {
                        failures += "$oPrefix :: outcome weight must be > 0 (was ${outcome.weight})"
                    }
                    for (mod in outcome.modifiers) {
                        EventConditionEngine.parseModifier(mod).onFailure { err ->
                            failures += "$oPrefix :: invalid modifier '$mod': ${err.message}"
                        }
                    }
                    validateMoneyBounds(oPrefix, outcome.statEffects["money"], failures)
                    outcome.schedules.forEachIndexed { sIdx, spec ->
                        validateScheduleSpec("$oPrefix.schedules[$sIdx]", event, spec, eventsById, failures)
                    }
                }

                choice.schedules.forEachIndexed { sIdx, spec ->
                    validateScheduleSpec("$cPrefix.schedules[$sIdx]", event, spec, eventsById, failures)
                }
            }

            // Rule 4: arc step reachability & cycle checks
            validateArcReachability(prefix, event, eventsById, failures)

            // Rule 5: unresolved tokens across all 15 countries + XX
            validatePlaceholders(prefix, event, testCharacters, failures)
        }

        assertTrue(
            "EventContentLintTest found ${failures.size} violation(s):\n${failures.joinToString("\n")}",
            failures.isEmpty()
        )
    }

    private fun validateScheduleSpec(
        loc: String,
        sourceEvent: LifeEvent,
        spec: com.maisha.game.data.model.ScheduledEventSpec,
        eventsById: Map<String, LifeEvent>,
        failures: MutableList<String>
    ) {
        val target = eventsById[spec.eventId]
        if (target == null) {
            failures += "$loc :: dangling schedule eventId '${spec.eventId}'"
            return
        }
        if (spec.probability <= 0f || spec.probability > 1f) {
            failures += "$loc :: invalid probability ${spec.probability}"
        }
        val minDelay = spec.afterYears.firstOrNull() ?: 1
        val maxDelay = spec.afterYears.getOrElse(1) { minDelay }
        if (minDelay < 1 || maxDelay < minDelay) {
            failures += "$loc :: invalid afterYears range ${spec.afterYears}"
        }
        if (sourceEvent.minAge + spec.minYears > target.maxAge) {
            failures += "$loc :: unreachable target '${target.id}' (source minAge=${sourceEvent.minAge} + delay=${spec.minYears} > target maxAge=${target.maxAge})"
        }
    }

    private fun validateArcReachability(
        prefix: String,
        event: LifeEvent,
        eventsById: Map<String, LifeEvent>,
        failures: MutableList<String>
    ) {
        val prereqIds = buildList {
            if (!event.requiresEvent.isNullOrBlank()) add(event.requiresEvent)
            event.tags.filter { it.startsWith("requires_event_") }.forEach {
                add(it.removePrefix("requires_event_"))
            }
        }
        for (pid in prereqIds) {
            val prereq = eventsById[pid] ?: continue
            if (prereq.minAge > event.maxAge) {
                failures += "$prefix :: unreachable arc step (prereq '$pid' minAge=${prereq.minAge} > followUp maxAge=${event.maxAge})"
            }
            if (prereq.weight <= 0 && EventRepository.SCHEDULED_ONLY_TAG !in prereq.tags) {
                failures += "$prefix :: prereq '$pid' is unreachable (weight=${prereq.weight})"
            }
        }
        // Detect cycles along requires_event_ chains
        val visiting = mutableSetOf<String>()
        var cursorId: String? = event.id
        while (cursorId != null) {
            if (!visiting.add(cursorId)) {
                failures += "$prefix :: cycle detected in requires_event chain involving '$cursorId'"
                break
            }
            val node = eventsById[cursorId] ?: break
            cursorId = node.requiresEvent
                ?: node.tags.firstOrNull { it.startsWith("requires_event_") }?.removePrefix("requires_event_")
        }
    }

    private fun validatePlaceholders(
        prefix: String,
        event: LifeEvent,
        characters: List<Character>,
        failures: MutableList<String>
    ) {
        val rawTexts = mutableListOf(event.text)
        event.choices.forEach { c ->
            rawTexts += c.label
            rawTexts += c.resultText
            c.outcomes.forEach { o ->
                rawTexts += o.resultText
                o.schedules.forEach { s -> s.hint?.let { rawTexts += it } }
            }
            c.schedules.forEach { s -> s.hint?.let { rawTexts += it } }
        }
        for (raw in rawTexts) {
            val bad = FlavorInterpolator.findUnsupportedPlaceholders(raw)
            if (bad.isNotEmpty()) {
                failures += "$prefix :: unsupported token(s) $bad in '$raw'"
            }
        }
        for (character in characters) {
            val resolved = if (FlavorInterpolator.HOLIDAY_TAG in event.tags) {
                FlavorInterpolator.resolveHolidayEvent(event, character) ?: FlavorInterpolator.resolveEvent(event, character)
            } else {
                FlavorInterpolator.resolveEvent(event, character)
            }
            val resolvedStrings = buildList {
                add(resolved.text)
                resolved.choices.forEach { c ->
                    add(c.label)
                    add(c.resultText)
                    c.outcomes.forEach { o ->
                        add(o.resultText)
                        o.schedules.forEach { s -> s.hint?.let(::add) }
                    }
                    c.schedules.forEach { s -> s.hint?.let(::add) }
                }
            }
            for (s in resolvedStrings) {
                if ('{' in s || '}' in s) {
                    failures += "$prefix [${character.countryCode}] :: unresolved brace token remaining in '$s'"
                    break
                }
            }
        }
    }

    private fun validateMoneyBounds(
        loc: String,
        rawMoney: Int?,
        failures: MutableList<String>
    ) {
        val money = rawMoney ?: return
        if (money !in MIN_RAW_MONEY..MAX_RAW_MONEY) {
            failures += "$loc :: raw money effect $money outside [$MIN_RAW_MONEY, $MAX_RAW_MONEY]"
        }
        if (money != 0) {
            for (country in CountryCatalog.all()) {
                val scaled = EconomyScaler.scaleAmount(abs(money), country.code)
                if (scaled > MAX_SCALED_MONEY) {
                    failures += "$loc :: EconomyScaler(${country.code}) money $money -> $scaled exceeds $MAX_SCALED_MONEY"
                }
            }
        }
    }

    private fun choiceHasEffect(choice: EventChoice): Boolean =
        choice.statEffects.values.any { it != 0 } ||
            choice.karmaEffect != 0 ||
            choice.skillXp.values.any { it != 0 } ||
            choice.outcomes.isNotEmpty() ||
            choice.schedules.isNotEmpty() ||
            choice.gpaEffect != 0f ||
            choice.siblingRelationshipEffect != 0 ||
            choice.familyRelationshipEffect != 0 ||
            choice.spouseRelationshipEffect != 0 ||
            choice.childRelationshipEffect != 0 ||
            choice.relationshipEffect != 0 ||
            choice.performanceEffect != 0 ||
            choice.conditionEffect != 0 ||
            choice.forceConditionValue != null ||
            choice.paroleEffect != 0 ||
            choice.followerEffect != 0 ||
            choice.businessValuationEffect != 0 ||
            choice.businessRevenueEffect != 0 ||
            choice.portfolioReturnPercent != null ||
            choice.parentalTrustEffect != 0 ||
            choice.triggersHaveChild ||
            choice.triggersCrime != null ||
            choice.triggersIllnessRoll ||
            choice.triggersExpulsion ||
            choice.triggersDropout ||
            choice.doctorCareTier != null ||
            choice.relocateToCountry != null ||
            choice.economicShift != null ||
            choice.grantHeirloom != null ||
            choice.universityMajor != null ||
            choice.universityCourse != null ||
            choice.examPrepAction != null ||
            choice.expulsionHearingAction != null ||
            choice.careerTrackStart != null ||
            choice.officePoliticsAction != null ||
            choice.fameEventAction != null ||
            choice.setsConsequenceFlag != null ||
            choice.clearsConsequenceFlag != null ||
            choice.aptitudeBoost != null

    private fun sampleCharacterForCountry(countryCode: String): Character {
        val job = Job(
            id = "eng_mid",
            title = "Software Engineer",
            minEducation = com.maisha.game.data.model.SchoolStage.GRADUATED,
            baseSalary = 60_000
        )
        return Character(
            name = "Amina",
            age = 28,
            gender = Gender.FEMALE,
            stats = Stats(health = 80, happiness = 75, smarts = 80, looks = 72, money = 50_000, karma = 60),
            birthYear = 1998,
            countryCode = countryCode,
            birthCountryCode = countryCode,
            avatarConfig = AvatarConfig(0, 0, 0, 0),
            family = listOf(
                Person("p_mom", "Grace", RelationType.MOTHER, Gender.FEMALE, age = 54, relationshipLevel = 80),
                Person("p_spouse", "Sam", RelationType.SPOUSE, Gender.MALE, age = 29, relationshipLevel = 85),
                Person("p_bf", "Linh", RelationType.BEST_FRIEND, Gender.FEMALE, age = 28, relationshipLevel = 82),
                Person("p_sib", "Omar", RelationType.SIBLING, Gender.MALE, age = 25, relationshipLevel = 72),
                Person("p_child", "Zuri", RelationType.CHILD, Gender.FEMALE, age = 6, relationshipLevel = 90),
                Person("p_enemy", "Bram", RelationType.ENEMY, Gender.MALE, age = 29, relationshipLevel = 15, socialBond = SocialBondType.RECURRING_RIVAL)
            ),
            career = CareerState(
                currentJob = job,
                companyName = "Horizon Systems",
                bossRelationship = 70,
                workplaceRoster = listOf(
                    WorkplacePerson(
                        id = "wp_boss",
                        name = "Director Vance",
                        role = "Engineering Director",
                        isSupervisor = true,
                        relationshipLevel = 70
                    )
                )
            ),
            businesses = listOf(
                Business(
                    id = "b1",
                    name = "Horizon Crafts",
                    industry = BusinessIndustry.RETAIL,
                    valuation = 100_000,
                    revenue = 25_000,
                    employeeCount = 5
                )
            )
        )
    }

    companion object {
        const val MAX_EVENT_TEXT_LENGTH = 280
        const val MAX_CHOICE_LABEL_LENGTH = 40
        const val MIN_RAW_MONEY = -250_000
        const val MAX_RAW_MONEY = 250_000
        const val MAX_SCALED_MONEY = 500_000
    }
}
