package com.maisha.game.domain

import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SkillType

/** Comparison operators supported by Schema 2.0 condition expressions. */
enum class ConditionOperator(val symbol: String) {
    GTE(">="),
    LTE("<="),
    NEQ("!="),
    EQ("=="),
    EQ_SINGLE("="),
    GT(">"),
    LT("<");

    fun matches(actual: Int, expected: Int): Boolean = when (this) {
        GTE -> actual >= expected
        LTE -> actual <= expected
        NEQ -> actual != expected
        EQ, EQ_SINGLE -> actual == expected
        GT -> actual > expected
        LT -> actual < expected
    }
}

sealed class ParsedCondition {
    abstract val raw: String
    abstract val negated: Boolean

    data class Skill(
        override val raw: String,
        override val negated: Boolean,
        val skillType: SkillType,
        val operator: ConditionOperator,
        val threshold: Int
    ) : ParsedCondition()

    data class Trait(
        override val raw: String,
        override val negated: Boolean,
        val traitId: String
    ) : ParsedCondition()

    data class Stat(
        override val raw: String,
        override val negated: Boolean,
        val statName: String,
        val operator: ConditionOperator,
        val threshold: Int
    ) : ParsedCondition()

    data class Cash(
        override val raw: String,
        override val negated: Boolean,
        val operator: ConditionOperator,
        val thresholdKenya: Int
    ) : ParsedCondition()

    data class Flag(
        override val raw: String,
        override val negated: Boolean,
        val flagName: String
    ) : ParsedCondition()

    data class Asset(
        override val raw: String,
        override val negated: Boolean,
        val assetType: AssetType
    ) : ParsedCondition()

    data class Relation(
        override val raw: String,
        override val negated: Boolean,
        val role: String
    ) : ParsedCondition()

    data class Age(
        override val raw: String,
        override val negated: Boolean,
        val operator: ConditionOperator,
        val threshold: Int
    ) : ParsedCondition()

    data class Country(
        override val raw: String,
        override val negated: Boolean,
        val countryCode: String
    ) : ParsedCondition()
}

data class ParsedOutcomeModifier(
    val weightDelta: Int,
    val condition: ParsedCondition
)

data class ChoiceRequirementFailure(
    val condition: ParsedCondition? = null,
    val requiresEventId: String? = null,
    val scaledAmount: Int? = null
)

/**
 * Pure-Kotlin parser, validator, and evaluator for Schema 2.0 `choice.requires` conditions and
 * `outcome.modifiers` rules (`"+10 if skill:PROGRAMMING>=2"`).
 */
object EventConditionEngine {

    private val VALID_STATS = setOf("health", "happiness", "smarts", "looks", "karma", "money")
    private val VALID_RELATIONS = setOf(
        "spouse",
        "married",
        "single",
        "parent",
        "child",
        "sibling",
        "friend",
        "bestfriend",
        "best_friend",
        "boss",
        "rival",
        "enemy",
        "pet"
    )
    private val IDENTIFIER_REGEX = Regex("^[A-Za-z0-9_.-]+$")
    private val MODIFIER_REGEX = Regex("""^\s*([+-]?\d+)\s+if\s+(.+)\s*$""", RegexOption.IGNORE_CASE)
    private val OPERATORS_BY_LENGTH = listOf(
        ConditionOperator.GTE,
        ConditionOperator.LTE,
        ConditionOperator.NEQ,
        ConditionOperator.EQ,
        ConditionOperator.EQ_SINGLE,
        ConditionOperator.GT,
        ConditionOperator.LT
    )

    fun parseCondition(rawExpression: String): Result<ParsedCondition> {
        val raw = rawExpression.trim()
        if (raw.isEmpty()) {
            return Result.failure(IllegalArgumentException("Condition expression must not be blank"))
        }
        val (negated, body) = when {
            raw.startsWith("!") -> true to raw.substring(1).trim()
            raw.startsWith("not ", ignoreCase = true) -> true to raw.substring(4).trim()
            else -> false to raw
        }
        if (body.isEmpty()) {
            return Result.failure(IllegalArgumentException("Missing condition body in '$rawExpression'"))
        }

        val lower = body.lowercase()
        return when {
            lower.startsWith("skill:") -> parseSkillClause(raw, negated, body.substringAfter(":"))
            lower.startsWith("trait:") -> parseTraitClause(raw, negated, body.substringAfter(":"))
            lower.startsWith("stat:") -> parseStatClause(raw, negated, body.substringAfter(":"))
            lower.startsWith("cash") && !lower.startsWith("cash:") ->
                parseCashClause(raw, negated, body.substring(4))
            lower.startsWith("cash:") ->
                parseCashClause(raw, negated, body.substringAfter(":"))
            lower.startsWith("flag:") -> parseFlagClause(raw, negated, body.substringAfter(":"))
            lower.startsWith("asset:") -> parseAssetClause(raw, negated, body.substringAfter(":"))
            lower.startsWith("relation:") -> parseRelationClause(raw, negated, body.substringAfter(":"))
            lower.startsWith("age") && (body.length == 3 || body[3] in charArrayOf('>', '<', '=', '!', ':')) ->
                parseAgeClause(raw, negated, body.substring(3).removePrefix(":"))
            lower.startsWith("country:") -> parseCountryClause(raw, negated, body.substringAfter(":"))
            else -> Result.failure(IllegalArgumentException("Unknown condition prefix in '$rawExpression'"))
        }
    }

    fun parseModifier(rawModifier: String): Result<ParsedOutcomeModifier> {
        val match = MODIFIER_REGEX.matchEntire(rawModifier)
            ?: return Result.failure(
                IllegalArgumentException("Invalid modifier syntax '$rawModifier'; expected '<delta> if <condition>'")
            )
        val delta = match.groupValues[1].toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid integer delta in modifier '$rawModifier'"))
        val conditionResult = parseCondition(match.groupValues[2])
        return conditionResult.map { cond ->
            ParsedOutcomeModifier(weightDelta = delta, condition = cond)
        }
    }

    fun evaluate(condition: ParsedCondition, character: Character): Boolean {
        val rawResult = when (condition) {
            is ParsedCondition.Skill -> {
                val level = character.skills.firstOrNull { it.type == condition.skillType }?.level ?: 0
                condition.operator.matches(level, condition.threshold)
            }
            is ParsedCondition.Trait -> character.hasTrait(condition.traitId)
            is ParsedCondition.Stat -> {
                val actual = when (condition.statName) {
                    "health" -> character.stats.health
                    "happiness" -> character.stats.happiness
                    "smarts" -> character.stats.smarts
                    "looks" -> character.stats.looks
                    "karma" -> character.stats.karma
                    "money" -> character.stats.money
                    else -> 0
                }
                val expected = if (condition.statName == "money" && condition.threshold > 0) {
                    EconomyScaler.scaleAmount(condition.threshold, character.countryCode)
                } else {
                    condition.threshold
                }
                condition.operator.matches(actual, expected)
            }
            is ParsedCondition.Cash -> {
                val expected = if (condition.thresholdKenya <= 0) {
                    condition.thresholdKenya
                } else {
                    EconomyScaler.scaleAmount(condition.thresholdKenya, character.countryCode)
                }
                condition.operator.matches(character.stats.money, expected)
            }
            is ParsedCondition.Flag -> character.hasConsequenceFlag(condition.flagName)
            is ParsedCondition.Asset -> character.assets.any { it.type == condition.assetType }
            is ParsedCondition.Relation -> evaluateRelation(character, condition.role)
            is ParsedCondition.Age -> condition.operator.matches(character.age, condition.threshold)
            is ParsedCondition.Country -> character.countryCode.equals(condition.countryCode, ignoreCase = true)
        }
        return if (condition.negated) !rawResult else rawResult
    }

    fun evaluateExpression(rawExpression: String, character: Character): Boolean {
        val parsed = parseCondition(rawExpression).getOrNull() ?: return false
        return evaluate(parsed, character)
    }

    fun evaluateChoiceRequirements(
        choice: EventChoice,
        character: Character,
        triggeredEventIds: Set<String> = emptySet()
    ): ChoiceRequirementFailure? {
        val reqEvent = choice.requiresEvent
        if (!reqEvent.isNullOrBlank() && reqEvent !in triggeredEventIds) {
            return ChoiceRequirementFailure(requiresEventId = reqEvent)
        }
        for (raw in choice.requires) {
            val parsed = parseCondition(raw).getOrElse {
                return ChoiceRequirementFailure(requiresEventId = null)
            }
            if (!evaluate(parsed, character)) {
                val scaledAmount = when (parsed) {
                    is ParsedCondition.Cash ->
                        if (parsed.thresholdKenya <= 0) parsed.thresholdKenya
                        else EconomyScaler.scaleAmount(parsed.thresholdKenya, character.countryCode)
                    is ParsedCondition.Stat ->
                        if (parsed.statName == "money" && parsed.threshold > 0) {
                            EconomyScaler.scaleAmount(parsed.threshold, character.countryCode)
                        } else {
                            null
                        }
                    else -> null
                }
                return ChoiceRequirementFailure(
                    condition = parsed,
                    scaledAmount = scaledAmount
                )
            }
        }
        return null
    }

    fun isChoiceUnlocked(
        choice: EventChoice,
        character: Character,
        triggeredEventIds: Set<String> = emptySet()
    ): Boolean = evaluateChoiceRequirements(choice, character, triggeredEventIds) == null

    private fun evaluateRelation(character: Character, role: String): Boolean = when (role.lowercase()) {
        "married", "spouse" -> character.family.any { it.relation == RelationType.SPOUSE }
        "single" -> character.family.none { it.relation == RelationType.SPOUSE }
        "pet" -> character.pets.isNotEmpty()
        else -> {
            val normalized = TargetRoleResolver.normalizeRole(role) ?: return false
            TargetRoleResolver.hasTarget(character, normalized)
        }
    }

    private fun parseSkillClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val trimmed = clause.trim()
        val split = splitComparison(trimmed)
        if (split == null) {
            val skill = parseSkillType(trimmed)
                ?: return Result.failure(IllegalArgumentException("Unknown skill in '$raw'"))
            return Result.success(ParsedCondition.Skill(raw, negated, skill, ConditionOperator.GTE, 1))
        }
        val (namePart, op, rhsText) = split
        val skill = parseSkillType(namePart)
            ?: return Result.failure(IllegalArgumentException("Unknown skill '$namePart' in '$raw'"))
        val threshold = rhsText.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Non-integer skill level '$rhsText' in '$raw'"))
        if (threshold !in 0..SkillEngine.MAX_SKILL_LEVEL) {
            return Result.failure(IllegalArgumentException("Skill threshold $threshold out of 0..100 in '$raw'"))
        }
        return Result.success(ParsedCondition.Skill(raw, negated, skill, op, threshold))
    }

    private fun parseTraitClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val traitId = clause.trim().uppercase()
        if (traitId.isEmpty() || traitId !in EventTagRegistry.KNOWN_TRAIT_IDS) {
            return Result.failure(IllegalArgumentException("Unknown trait '$traitId' in '$raw'"))
        }
        return Result.success(ParsedCondition.Trait(raw, negated, traitId))
    }

    private fun parseStatClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val split = splitComparison(clause.trim())
            ?: return Result.failure(IllegalArgumentException("Stat condition missing comparator in '$raw'"))
        val (namePart, op, rhsText) = split
        val statName = namePart.lowercase()
        if (statName !in VALID_STATS) {
            return Result.failure(IllegalArgumentException("Unknown stat '$statName' in '$raw'"))
        }
        val threshold = rhsText.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Non-integer stat threshold '$rhsText' in '$raw'"))
        if (statName != "money" && threshold !in 0..100) {
            return Result.failure(IllegalArgumentException("Stat threshold $threshold out of 0..100 in '$raw'"))
        }
        return Result.success(ParsedCondition.Stat(raw, negated, statName, op, threshold))
    }

    private fun parseCashClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val split = splitComparison("cash" + clause.trim())
            ?: return Result.failure(IllegalArgumentException("Cash condition missing comparator in '$raw'"))
        val (_, op, rhsText) = split
        val threshold = rhsText.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Non-integer cash threshold '$rhsText' in '$raw'"))
        return Result.success(ParsedCondition.Cash(raw, negated, op, threshold))
    }

    private fun parseFlagClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val flag = clause.trim()
        if (flag.isEmpty() || !flag.matches(IDENTIFIER_REGEX)) {
            return Result.failure(IllegalArgumentException("Invalid flag identifier '$flag' in '$raw'"))
        }
        return Result.success(ParsedCondition.Flag(raw, negated, flag))
    }

    private fun parseAssetClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val name = clause.trim().uppercase()
        val type = AssetType.entries.firstOrNull { it.name == name }
            ?: return Result.failure(IllegalArgumentException("Unknown asset type '$name' in '$raw'"))
        return Result.success(ParsedCondition.Asset(raw, negated, type))
    }

    private fun parseRelationClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val role = clause.trim()
        if (role.lowercase() !in VALID_RELATIONS) {
            return Result.failure(IllegalArgumentException("Unknown relation role '$role' in '$raw'"))
        }
        return Result.success(ParsedCondition.Relation(raw, negated, role))
    }

    private fun parseAgeClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val split = splitComparison("age" + clause.trim())
            ?: return Result.failure(IllegalArgumentException("Age condition missing comparator in '$raw'"))
        val (_, op, rhsText) = split
        val threshold = rhsText.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Non-integer age threshold '$rhsText' in '$raw'"))
        if (threshold !in 0..125) {
            return Result.failure(IllegalArgumentException("Age threshold $threshold out of 0..125 in '$raw'"))
        }
        return Result.success(ParsedCondition.Age(raw, negated, op, threshold))
    }

    private fun parseCountryClause(raw: String, negated: Boolean, clause: String): Result<ParsedCondition> {
        val code = clause.trim().uppercase()
        if (!code.matches(Regex("^[A-Z]{2}$"))) {
            return Result.failure(IllegalArgumentException("Invalid country code '$code' in '$raw'"))
        }
        return Result.success(ParsedCondition.Country(raw, negated, code))
    }

    private fun parseSkillType(raw: String): SkillType? =
        SkillType.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }

    private fun splitComparison(expr: String): Triple<String, ConditionOperator, String>? {
        for (op in OPERATORS_BY_LENGTH) {
            val idx = expr.indexOf(op.symbol)
            if (idx > 0) {
                val lhs = expr.substring(0, idx).trim()
                val rhs = expr.substring(idx + op.symbol.length).trim()
                if (lhs.isNotEmpty() && rhs.isNotEmpty()) {
                    return Triple(lhs, op, rhs)
                }
            }
        }
        return null
    }
}
