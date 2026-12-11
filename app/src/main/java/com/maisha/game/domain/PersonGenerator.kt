// app/src/main/java/com/maisha/game/domain/PersonGenerator.kt
package com.maisha.game.domain

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.NamePool
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.Stats

/**
 * Shared NPC construction for dating prospects, friends, and generated family members.
 *
 * Call-site-specific tuning is preserved via parameters — not averaged across use cases.
 */
object PersonGenerator {

    const val FOREIGN_PROSPECT_CHANCE = 0.15f
    const val DATING_AGE_OFFSET_MIN = -5
    const val DATING_AGE_OFFSET_MAX = 6
    const val DATING_RELATIONSHIP_MIN = 30
    const val DATING_RELATIONSHIP_MAX = 61
    const val FRIEND_AGE_OFFSET_MIN = -3
    const val FRIEND_AGE_OFFSET_MAX = 4
    const val FRIEND_RELATIONSHIP_MIN = 40
    const val FRIEND_RELATIONSHIP_MAX = 61
    const val PARENT_AGE_MIN = 20
    const val PARENT_AGE_MAX = 41
    const val SIBLING_AGE_OFFSET_MIN = -5
    const val SIBLING_AGE_OFFSET_MAX = 6

    fun pickCountryWithForeignChance(
        playerCountry: String,
        foreignChance: Float,
        rng: GameRandom = GameRandom.unseeded()
    ): String {
        if (rng.nextFloat() >= foreignChance) return playerCountry
        val others = CountryCatalog.all().map { it.code }.filter { it != playerCountry }
        return others.pickRandomOrNull(rng) ?: playerCountry
    }

    fun parentStats(rng: GameRandom = GameRandom.unseeded()): Stats = Stats(
        health = rng.nextInt(55, 86),
        happiness = rng.nextInt(45, 76),
        smarts = rng.nextInt(40, 71),
        looks = rng.nextInt(40, 71),
        money = 0
    )

    fun siblingStats(rng: GameRandom = GameRandom.unseeded()): Stats = Stats(
        health = rng.nextInt(50, 81),
        happiness = rng.nextInt(45, 76),
        smarts = rng.nextInt(40, 71),
        looks = rng.nextInt(40, 71),
        money = 0
    )

    fun datingProspectStats(rng: GameRandom = GameRandom.unseeded()): Stats = Stats(
        health = rng.nextInt(50, 81),
        happiness = rng.nextInt(45, 76),
        looks = rng.nextInt(40, 81)
    )

    fun friendStats(rng: GameRandom = GameRandom.unseeded()): Stats = Stats(
        health = rng.nextInt(50, 81),
        happiness = rng.nextInt(45, 76),
        looks = rng.nextInt(40, 81)
    )

    fun buildPerson(
        name: String,
        relation: RelationType,
        countryCode: String,
        age: Int,
        relationshipLevel: Int,
        stats: Stats,
        gender: Gender? = null,
        isMarried: Boolean = false,
        secondaryCountryCode: String? = null,
        avatarConfig: AvatarConfig? = null,
        rng: GameRandom = GameRandom.unseeded()
    ): Person {
        val resolvedGender = gender ?: if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE
        val resolvedAvatar = avatarConfig ?: AvatarConfig.random(rng.asKotlinRandom())
        val resolvedTraits = TraitEngine.rollNpcTraits(rng)
        return Person(
            id = rng.nextUuid(),
            name = name,
            relation = relation,
            gender = resolvedGender,
            age = age,
            relationshipLevel = relationshipLevel,
            stats = stats,
            isMarried = isMarried,
            avatarConfig = resolvedAvatar,
            countryCode = countryCode,
            secondaryCountryCode = secondaryCountryCode,
            traits = resolvedTraits
        )
    }

    val COMMON_OCCUPATIONS = listOf(
        "Software Engineer", "Teacher", "Nurse", "Chef", "Graphic Designer",
        "Accountant", "Mechanic", "Doctor", "Lawyer", "Journalist",
        "Architect", "Personal Trainer", "Photographer", "Electrician",
        "Pharmacist", "Marketing Specialist", "Bank Teller", "Flight Attendant"
    )

    fun buildDatingProspect(
        character: Character,
        minDatingAge: Int = 18,
        targetMinAge: Int? = null,
        targetMaxAge: Int? = null,
        targetWealthTier: Int? = null,
        rng: GameRandom = GameRandom.unseeded()
    ): Person {
        val prospectCountry = pickCountryWithForeignChance(
            character.countryCode,
            FOREIGN_PROSPECT_CHANCE,
            rng
        )
        val gender = if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE
        val name = NamePool.randomFullName(gender, prospectCountry, rng.asKotlinRandom())
        val age = if (targetMinAge != null && targetMaxAge != null && targetMaxAge >= targetMinAge) {
            rng.nextInt(targetMinAge, targetMaxAge + 1)
        } else {
            val ageOffset = rng.nextInt(DATING_AGE_OFFSET_MIN, DATING_AGE_OFFSET_MAX)
            (character.age + ageOffset).coerceAtLeast(minDatingAge)
        }
        val occupation = COMMON_OCCUPATIONS.pickRandom(rng)
        val crazy = rng.nextInt(5, 95)
        val wealthMultiplier = when (targetWealthTier) {
            3 -> rng.nextInt(100_000, 500_000)
            2 -> rng.nextInt(30_000, 100_000)
            1 -> rng.nextInt(5_000, 30_000)
            else -> rng.nextInt(500, 10_000)
        }
        val scaledMoney = EconomyScaler.scaleAmount(wealthMultiplier, prospectCountry)
        val baseStats = datingProspectStats(rng).copy(
            money = scaledMoney,
            smarts = if (targetWealthTier != null && targetWealthTier >= 2) rng.nextInt(60, 95) else rng.nextInt(35, 85),
            looks = rng.nextInt(35, 95)
        )
        return buildPerson(
            name = name,
            relation = RelationType.SPOUSE,
            countryCode = prospectCountry,
            age = age,
            relationshipLevel = rng.nextInt(DATING_RELATIONSHIP_MIN, DATING_RELATIONSHIP_MAX),
            stats = baseStats,
            gender = gender,
            isMarried = false,
            rng = rng
        ).copy(
            occupation = occupation,
            crazy = crazy,
            stage = RelationshipStage.CASUAL
        )
    }

    fun buildFriend(
        character: Character,
        minFriendAge: Int,
        rng: GameRandom = GameRandom.unseeded()
    ): Person {
        val gender = if (rng.nextBoolean()) Gender.MALE else Gender.FEMALE
        val friendAge = (character.age + rng.nextInt(FRIEND_AGE_OFFSET_MIN, FRIEND_AGE_OFFSET_MAX))
            .coerceAtLeast(minFriendAge)
        return buildPerson(
            name = NamePool.randomFullName(gender, character.countryCode, rng.asKotlinRandom()),
            relation = RelationType.FRIEND,
            countryCode = character.countryCode,
            age = friendAge,
            relationshipLevel = rng.nextInt(FRIEND_RELATIONSHIP_MIN, FRIEND_RELATIONSHIP_MAX),
            stats = friendStats(rng),
            gender = gender,
            rng = rng
        )
    }
}
