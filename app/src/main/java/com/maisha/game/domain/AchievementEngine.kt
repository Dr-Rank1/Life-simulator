// app/src/main/java/com/maisha/game/domain/AchievementEngine.kt
package com.maisha.game.domain

import com.maisha.game.data.AchievementCatalog
import com.maisha.game.data.AchievementWealth
import com.maisha.game.data.model.Achievement
import com.maisha.game.data.model.AchievementProgress
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ClubRank
import com.maisha.game.data.model.CompanyStage
import com.maisha.game.data.model.FameTier
import com.maisha.game.data.model.GraduationHonors
import com.maisha.game.data.model.JobLadder
import com.maisha.game.data.model.LivingStandard
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipTier
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.relationshipTierFor
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class AchievementProgressUnit {
    MONEY,
    COUNT
}

data class AchievementProgressSpec(
    val current: Int,
    val target: Int,
    val unit: AchievementProgressUnit = AchievementProgressUnit.COUNT
) {
    val fraction: Float
        get() = if (target <= 0) 1f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

@Singleton
class AchievementEngine @Inject constructor(
    private val financeEngine: FinanceEngine
) {

    /**
     * Returns catalog achievements whose conditions pass and are not already unlocked in [currentProgress].
     *
     * Assumes [character] reflects post-year state. Does not persist — caller unlocks via repository.
     */
    fun checkAchievements(
        character: Character,
        currentProgress: List<AchievementProgress>
    ): List<Achievement> {
        val unlockedIds = currentProgress
            .asSequence()
            .filter { it.unlocked }
            .map { it.achievementId }
            .toSet()

        val netWorth = financeEngine.calculateNetWorth(character)

        return AchievementCatalog.all
            .filter { it.id !in unlockedIds }
            .filter { achievement -> checkCondition(achievement.id, character, netWorth) }
    }

    /** Computes numeric progress toward multi-step or tiered achievements for UI progress bars. */
    fun progressFor(
        achievementId: String,
        unlocked: Boolean,
        countryCode: String,
        bestNetWorth: Int,
        bestAge: Int,
        character: Character? = null
    ): AchievementProgressSpec? {
        if (unlocked) return null
        return when (achievementId) {
            // Longevity / Age targets
            "sweet_sixteen" -> AchievementProgressSpec(bestAge, 16)
            "quarter_century" -> AchievementProgressSpec(bestAge, 25)
            "half_century" -> AchievementProgressSpec(bestAge, 50)
            "golden_years" -> AchievementProgressSpec(bestAge, 80)
            "centenarian" -> AchievementProgressSpec(bestAge, 100)

            // Wealth thresholds (country-scaled currency)
            "first_nest_egg" -> AchievementProgressSpec(
                character?.savingsBalance ?: 0,
                AchievementWealth.nestEggThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )
            "six_figures" -> AchievementProgressSpec(
                bestNetWorth,
                AchievementWealth.sixFiguresThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )
            "market_investor" -> AchievementProgressSpec(
                character?.investmentPortfolioValue ?: 0,
                AchievementWealth.portfolioThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )
            "country_saver" -> AchievementProgressSpec(
                character?.finance?.countryInstrumentBalance ?: 0,
                AchievementWealth.countryInstrumentThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )
            "zero_overdraft_pro" -> AchievementProgressSpec(
                bestNetWorth,
                AchievementWealth.debtFreeHalfMillionThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )
            "remittance_hero" -> AchievementProgressSpec(
                character?.finance?.lifetimeRemittancesSent ?: 0,
                AchievementWealth.remittanceThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )
            "first_million" -> AchievementProgressSpec(
                bestNetWorth,
                AchievementWealth.firstMillionThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )
            "ten_millionaire" -> AchievementProgressSpec(
                bestNetWorth,
                AchievementWealth.tenMillionThreshold(countryCode),
                AchievementProgressUnit.MONEY
            )

            // Career / Skill / Family / Worldly count-based targets
            "career_changer" -> AchievementProgressSpec(character?.let { distinctJobCount(it) } ?: 0, 3)
            "promotions_5" -> AchievementProgressSpec(character?.career?.promotionsEarned ?: 0, 5)
            "five_year_tenure" -> AchievementProgressSpec(character?.career?.yearsAtCurrentJob ?: 0, 10)
            "license_collector" -> AchievementProgressSpec(character?.career?.acquiredLicenses?.size ?: 0, 3)
            "viral_sensation" -> AchievementProgressSpec(character?.socialMedia?.followers ?: 0, 100_000)
            "corporate_exec" -> AchievementProgressSpec(
                if (character?.career?.careerTrack == CareerTrack.CORPORATE) character.career.trackLevel else 0,
                3
            )
            "tech_titan" -> AchievementProgressSpec(
                if (character?.career?.careerTrack == CareerTrack.SOFTWARE) character.career.trackLevel else 0,
                3
            )
            "medical_chief" -> AchievementProgressSpec(
                if (character?.career?.careerTrack == CareerTrack.MEDICAL) character.career.trackLevel else 0,
                3
            )
            "senior_partner" -> AchievementProgressSpec(
                if (character?.career?.careerTrack == CareerTrack.LEGAL) character.career.trackLevel else 0,
                3
            )
            "stage_headliner" -> AchievementProgressSpec(
                if (character?.career?.careerTrack == CareerTrack.ENTERTAINMENT) character.career.trackLevel else 0,
                3
            )
            "sports_legend" -> AchievementProgressSpec(
                if (character?.career?.careerTrack == CareerTrack.PRO_SPORTS) character.career.trackLevel else 0,
                3
            )
            "intern_pro" -> AchievementProgressSpec(character?.education?.internshipYearsCompleted ?: 0, 2)
            "passion_virtuoso" -> AchievementProgressSpec(character?.education?.aptitudeScore ?: 0, 70)
            "passion_master" -> AchievementProgressSpec(character?.education?.aptitudeScore ?: 0, 90)
            "skill_master" -> AchievementProgressSpec(
                character?.skills?.maxOfOrNull { it.level } ?: 0,
                SkillEngine.TIER_MASTER_MIN
            )
            "skill_double_master" -> AchievementProgressSpec(
                character?.skills?.count { it.level >= 70 } ?: 0,
                2
            )
            "well_rounded" -> AchievementProgressSpec(
                character?.skills?.count { it.level >= SkillEngine.TIER_ADEPT_MIN } ?: 0,
                SkillType.entries.size
            )
            "guitar_virtuoso" -> AchievementProgressSpec(skillLevel(character, SkillType.GUITAR), 80)
            "master_chef_skill" -> AchievementProgressSpec(skillLevel(character, SkillType.COOKING), 80)
            "code_ninja" -> AchievementProgressSpec(skillLevel(character, SkillType.PROGRAMMING), 80)
            "bestselling_author" -> AchievementProgressSpec(skillLevel(character, SkillType.WRITING), 80)
            "martial_champion" -> AchievementProgressSpec(skillLevel(character, SkillType.MARTIAL_ARTS), 80)
            "growing_family" -> AchievementProgressSpec(character?.let { childCount(it) } ?: 0, 3)
            "big_house_pets" -> AchievementProgressSpec(character?.pets?.count { it.health > 0 } ?: 0, 3)
            "community_pillar" -> AchievementProgressSpec(character?.socialEcosystem?.communityStandingScore ?: 0, 80)
            "trusted_ally" -> AchievementProgressSpec(character?.socialEcosystem?.activeAlliances?.size ?: 0, 2)
            "full_house" -> AchievementProgressSpec(character?.family?.count { it.alive } ?: 0, 5)
            "heirloom_steward" -> AchievementProgressSpec(
                character?.assets?.count { it.isHeirloom || it.type == AssetType.HEIRLOOM || it.isFamilyEstate } ?: 0,
                3
            )
            "second_generation" -> AchievementProgressSpec(character?.generationNumber ?: 1, 2)
            "dynasty_builder" -> AchievementProgressSpec(character?.generationNumber ?: 1, 3)
            "four_generation_dynasty" -> AchievementProgressSpec(character?.generationNumber ?: 1, 4)
            "deep_roots" -> AchievementProgressSpec(character?.generationNumber ?: 1, 5)
            "pure_karma" -> AchievementProgressSpec(character?.stats?.karma ?: 0, 95)
            "land_baron" -> AchievementProgressSpec(
                character?.assets?.count { it.type == AssetType.HOUSE || it.type == AssetType.LAND } ?: 0,
                2
            )
            "landlord_tycoon" -> AchievementProgressSpec(character?.assets?.count { it.isRentedOut } ?: 0, 2)
            "multiple_streams" -> AchievementProgressSpec(character?.assets?.size ?: 0, 3)
            "prime_credit" -> AchievementProgressSpec(character?.finance?.creditScore ?: 650, 750)
            "quest_streak_5" -> AchievementProgressSpec(character?.questYearStreak ?: 0, 5)
            "quest_streak_10" -> AchievementProgressSpec(character?.questYearStreak ?: 0, 10)
            "bucket_list_3" -> AchievementProgressSpec(character?.bucketList?.count { it.completed } ?: 0, 3)
            "milestone_collector" -> AchievementProgressSpec(character?.unlockedMilestoneIds?.size ?: 0, 8)
            "repeat_offender" -> AchievementProgressSpec(character?.criminalRecord?.timesArrested ?: 0, 3)
            "first_heist_payday" -> AchievementProgressSpec(character?.criminalRecord?.notoriety ?: 0, 30)
            "kingpin_notoriety" -> AchievementProgressSpec(character?.criminalRecord?.notoriety ?: 0, 80)
            "bluff_artist" -> AchievementProgressSpec(character?.doubleLife?.successfulBluffs ?: 0, 2)
            "triple_passport" -> AchievementProgressSpec(character?.passportsHeld()?.size ?: 1, 3)
            "world_traveler" -> AchievementProgressSpec(character?.relocationCount ?: 0, 2)
            "world_explorer" -> AchievementProgressSpec(character?.relocationCount ?: 0, 3)
            "ten_years_abroad" -> AchievementProgressSpec(
                if (character != null && character.isLivingAbroad()) character.yearsInCurrentCountry else 0,
                10
            )
            "honor_roll" -> AchievementProgressSpec(
                if (character?.education?.stage == SchoolStage.UNIVERSITY) (character.education.gpa * 10f).roundToInt() else 0,
                35
            )
            else -> null
        }
    }

    private fun skillLevel(character: Character?, type: SkillType): Int =
        character?.skills?.find { it.type == type }?.level ?: 0

    private fun checkCondition(achievementId: String, character: Character, netWorth: Int): Boolean =
        when (achievementId) {
            // ── Original 43 ──
            "first_job" -> checkFirstJob(character)
            "corner_office" -> checkCornerOffice(character)
            "career_changer" -> checkCareerChanger(character)
            "graduate" -> checkGraduate(character)
            "straight_as" -> checkStraightAs(character)
            "dropout" -> checkDropout(character)
            "club_captain" ->
                character.education.clubRank == ClubRank.CAPTAIN ||
                    character.education.clubYearsAsCaptain > 0
            "club_champion" -> character.education.clubAwardsWon > 0
            "letter_jacket" -> character.education.clubLetterJacket
            "school_rebel" -> character.education.detentionYears >= 3
            "expelled" -> character.education.expelled
            "tied_the_knot" -> checkTiedTheKnot(character)
            "first_child" -> checkFirstChild(character)
            "growing_family" -> checkGrowingFamily(character)
            "family_person" -> checkFamilyPerson(character)
            "six_figures" -> netWorth >= AchievementWealth.sixFiguresThreshold(character.countryCode)
            "first_million" -> netWorth >= AchievementWealth.firstMillionThreshold(character.countryCode)
            "property_owner" -> checkPropertyOwner(character)
            "multiple_streams" -> checkMultipleStreams(character)
            "half_century" -> checkHalfCentury(character)
            "golden_years" -> checkGoldenYears(character)
            "centenarian" -> checkCentenarian(character)
            "brush_with_law" -> checkBrushWithLaw(character)
            "repeat_offender" -> checkRepeatOffender(character)
            "clean_record" -> checkCleanRecord(character)
            "world_citizen" -> checkWorldCitizen(character)
            "inseparable" -> checkInseparable(character)
            "second_generation" -> checkSecondGeneration(character)
            "dynasty_builder" -> checkDynastyBuilder(character)
            "true_friend" -> checkTrueFriend(character)
            "social_circle" -> checkSocialCircle(character)
            "passport_stamped" -> checkPassportStamped(character)
            "global_family" -> checkGlobalFamily(character)
            "home_away_from_home" -> checkHomeAwayFromHome(character)
            "world_traveler" -> checkWorldTraveler(character)
            "deep_roots" -> checkDeepRoots(character)
            "skill_master" -> character.skills.any { it.level >= SkillEngine.TIER_MASTER_MIN }
            "well_rounded" -> SkillType.entries.all { type ->
                (character.skills.find { it.type == type }?.level ?: 0) >= SkillEngine.TIER_ADEPT_MIN
            }
            "healer" -> character.career.careerTrack == CareerTrack.MEDICAL &&
                character.career.trackLevel >= 2
            "legal_eagle" -> character.career.careerTrack == CareerTrack.LEGAL &&
                character.career.trackLevel >= 2
            "adoptive_hero" -> character.family.any {
                it.relation == RelationType.CHILD && it.isAdopted
            }
            "fresh_start" -> character.criminalRecord.recordExpunged
            "property_flipper" -> character.assets.any {
                it.type == AssetType.HOUSE && it.renovationLevel >= 2
            }

            // ── Career (+20) ──
            "promotions_5" -> character.career.promotionsEarned >= 5
            "work_hard_grind" -> character.career.currentJob != null &&
                (character.career.workEffortThisYear == WorkEffort.GRIND ||
                    character.career.plannedWorkEffort == WorkEffort.GRIND)
            "corporate_exec" -> character.career.careerTrack == CareerTrack.CORPORATE &&
                character.career.trackLevel >= 3
            "tech_titan" -> character.career.careerTrack == CareerTrack.SOFTWARE &&
                character.career.trackLevel >= 3
            "medical_chief" -> character.career.careerTrack == CareerTrack.MEDICAL &&
                character.career.trackLevel >= 3
            "senior_partner" -> character.career.careerTrack == CareerTrack.LEGAL &&
                character.career.trackLevel >= 3
            "stage_headliner" -> character.career.careerTrack == CareerTrack.ENTERTAINMENT &&
                character.career.trackLevel >= 3
            "sports_legend" -> character.career.careerTrack == CareerTrack.PRO_SPORTS &&
                character.career.trackLevel >= 3
            "licensed_pro" -> character.career.acquiredLicenses.isNotEmpty()
            "license_collector" -> character.career.acquiredLicenses.size >= 3
            "trade_certified" -> character.education.tradeCertificates.isNotEmpty()
            "happy_retirement" -> character.career.isRetired && character.career.pensionAmount > 0
            "business_founder" -> character.businesses.isNotEmpty()
            "enterprise_mogul" -> character.businesses.any { it.stage == CompanyStage.ENTERPRISE }
            "public_mayor" -> character.politics.currentOffice != null
            "head_of_state" -> character.politics.currentOffice == PoliticalOffice.PRESIDENT
            "viral_sensation" -> character.socialMedia.followers >= 100_000
            "global_icon" -> character.socialMedia.fameTier == FameTier.GLOBAL
            "brand_ambassador_pro" -> character.career.endorsementActive ||
                !character.socialMedia.activeBrandDeal.isNullOrBlank()
            "five_year_tenure" -> character.career.currentJob != null &&
                character.career.yearsAtCurrentJob >= 10

            // ── Education (+12) ──
            "honor_roll" -> character.education.stage == SchoolStage.UNIVERSITY &&
                character.education.gpa >= 3.5f
            "summa_cum_laude" -> character.education.graduationHonors == GraduationHonors.SUMMA_CUM_LAUDE ||
                character.education.graduationHonors == GraduationHonors.FIRST_CLASS
            "merit_scholar" -> character.education.scholarshipActive
            "debt_free_grad" -> character.education.stage == SchoolStage.GRADUATED &&
                character.education.studentLoanBalance <= 0
            "intern_pro" -> character.education.internshipYearsCompleted >= 2
            "passion_virtuoso" -> character.education.aptitudeScore >= 70
            "passion_master" -> character.education.aptitudeScore >= 90
            "skill_double_master" -> character.skills.count { it.level >= 70 } >= 2
            "guitar_virtuoso" -> skillLevel(character, SkillType.GUITAR) >= 80
            "master_chef_skill" -> skillLevel(character, SkillType.COOKING) >= 80
            "code_ninja" -> skillLevel(character, SkillType.PROGRAMMING) >= 80
            "bestselling_author" -> skillLevel(character, SkillType.WRITING) >= 80

            // ── Family (+14) ──
            "happy_spouse" -> character.family.any {
                it.relation == RelationType.SPOUSE && it.alive && it.relationshipLevel >= 90
            }
            "first_pet" -> character.pets.any { it.health > 0 }
            "big_house_pets" -> character.pets.count { it.health > 0 } >= 3
            "community_pillar" -> character.socialEcosystem.communityStandingScore >= 80
            "trusted_ally" -> character.socialEcosystem.activeAlliances.size >= 2
            "family_employer" -> character.businesses.any { it.familyEmployeeIds.isNotEmpty() }
            "trusted_mentor" -> character.family.any {
                it.alive && it.socialBond == SocialBondType.BENEFACTOR_MENTOR
            }
            "big_romance" -> character.family.any {
                (it.relation == RelationType.SPOUSE || it.isMarried) && it.alive && it.relationshipLevel >= 95
            }
            "full_house" -> character.family.count { it.alive } >= 5
            "heirloom_steward" -> character.assets.count {
                it.isHeirloom || it.type == AssetType.HEIRLOOM || it.isFamilyEstate
            } >= 3
            "four_generation_dynasty" -> character.generationNumber >= 4
            "silver_anniversary" -> character.age >= 50 &&
                character.family.any { it.relation == RelationType.SPOUSE && it.alive && it.relationshipLevel >= 75 }
            "pure_karma" -> character.stats.karma >= 95
            "will_prepared" -> character.will != null

            // ── Wealth (+14) ──
            "first_nest_egg" -> character.savingsBalance >= AchievementWealth.nestEggThreshold(character.countryCode)
            "ten_millionaire" -> netWorth >= AchievementWealth.tenMillionThreshold(character.countryCode)
            "first_car" -> character.assets.any {
                it.type == AssetType.CAR || it.type == AssetType.MOTORBIKE
            }
            "luxury_yacht" -> character.assets.any { it.type == AssetType.BOAT }
            "private_aviator" -> character.assets.any { it.type == AssetType.PRIVATE_JET }
            "land_baron" -> character.assets.count {
                it.type == AssetType.HOUSE || it.type == AssetType.LAND
            } >= 2
            "landlord_tycoon" -> character.assets.count { it.isRentedOut } >= 2
            "prime_credit" -> character.finance.creditScore >= 750
            "market_investor" -> character.investmentPortfolioValue >=
                AchievementWealth.portfolioThreshold(character.countryCode)
            "country_saver" -> character.finance.countryInstrumentBalance >=
                AchievementWealth.countryInstrumentThreshold(character.countryCode)
            "zero_overdraft_pro" -> character.finance.creditLineBalance <= 0 &&
                character.finance.mobileOverdraftUsed <= 0 &&
                netWorth >= AchievementWealth.debtFreeHalfMillionThreshold(character.countryCode)
            "luxury_living" -> character.lifestyle.livingStandard == LivingStandard.LUXURY
            "remittance_hero" -> character.finance.lifetimeRemittancesSent >=
                AchievementWealth.remittanceThreshold(character.countryCode)
            "bankruptcy_survivor" -> (character.finance.yearsSinceBankruptcy ?: 0) >= 5 && netWorth > 0

            // ── Longevity (+8) ──
            "sweet_sixteen" -> character.age >= 16
            "quarter_century" -> character.age >= 25
            "vital_elder" -> character.age >= 70 && character.stats.health >= 80
            "joyful_senior" -> character.age >= 75 && character.stats.happiness >= 80
            "quest_streak_5" -> character.questYearStreak >= 5
            "quest_streak_10" -> character.questYearStreak >= 10
            "bucket_list_3" -> character.bucketList.count { it.completed } >= 3
            "milestone_collector" -> character.unlockedMilestoneIds.size >= 8

            // ── Mischief (+10) ──
            "first_heist_payday" -> character.criminalRecord.notoriety >= 30
            "kingpin_notoriety" -> character.criminalRecord.notoriety >= 80
            "double_life_agent" -> character.doubleLife.activeSecret != null
            "master_of_disguise" -> (character.doubleLife.activeSecret?.yearsActive ?: 0) >= 5 &&
                character.doubleLife.exposedHistory.isEmpty()
            "bluff_artist" -> character.doubleLife.successfulBluffs >= 2
            "prison_veteran" -> character.criminalRecord.currentlyIncarcerated &&
                character.criminalRecord.cellblockStanding >= 80
            "escape_artist" -> character.criminalRecord.escapeAttemptsCount >= 2 &&
                !character.criminalRecord.currentlyIncarcerated
            "bail_jumper" -> character.criminalRecord.bailPosted &&
                !character.criminalRecord.currentlyIncarcerated
            "feud_starter" -> character.socialEcosystem.activeFeuds.any { it.intensity >= 80 }
            "martial_champion" -> skillLevel(character, SkillType.MARTIAL_ARTS) >= 80

            // ── Worldly (+4) ──
            "triple_passport" -> character.passportsHeld().size >= 3
            "licensed_driver" -> character.hasDrivingLicense
            "world_explorer" -> character.relocationCount >= 3
            "ten_years_abroad" -> character.isLivingAbroad() && character.yearsInCurrentCountry >= 10

            else -> false
        }

    private fun checkFirstJob(character: Character): Boolean =
        character.career.currentJob != null || character.career.jobHistory.isNotEmpty()

    private fun checkCornerOffice(character: Character): Boolean {
        val job = character.career.currentJob ?: return character.career.promotionsEarned >= 3
        return job.level >= JobLadder.maxLevel(job.id) ||
            character.career.promotionsEarned >= 3 ||
            job.level >= 4
    }

    private fun checkCareerChanger(character: Character): Boolean =
        distinctJobCount(character) >= 3

    private fun checkGraduate(character: Character): Boolean =
        character.education.stage == SchoolStage.GRADUATED

    private fun checkStraightAs(character: Character): Boolean =
        character.education.gpa >= 3.7f &&
            character.education.stage in setOf(SchoolStage.UNIVERSITY, SchoolStage.GRADUATED)

    private fun checkDropout(character: Character): Boolean =
        character.education.expelled ||
            character.education.droppedOutFrom != null ||
            (character.education.kcpePassed == false) ||
            (character.education.kcseGrade?.uppercase() in setOf("D", "E"))

    private fun checkTiedTheKnot(character: Character): Boolean =
        character.isMarried()

    private fun checkFirstChild(character: Character): Boolean =
        childCount(character) >= 1

    private fun checkGrowingFamily(character: Character): Boolean =
        childCount(character) >= 3

    private fun checkFamilyPerson(character: Character): Boolean {
        val livingFamily = character.family.filter { it.alive }
        if (livingFamily.isEmpty()) return false
        return livingFamily.all { it.relationshipLevel >= 70 }
    }

    private fun checkPropertyOwner(character: Character): Boolean =
        character.assets.any { it.type == AssetType.HOUSE }

    private fun checkMultipleStreams(character: Character): Boolean =
        character.assets.size >= 3

    private fun checkHalfCentury(character: Character): Boolean =
        character.age >= 50

    private fun checkGoldenYears(character: Character): Boolean =
        character.age >= 80

    private fun checkCentenarian(character: Character): Boolean =
        character.age >= 100

    private fun checkBrushWithLaw(character: Character): Boolean =
        character.criminalRecord.timesArrested >= 1

    private fun checkRepeatOffender(character: Character): Boolean =
        character.criminalRecord.timesArrested >= 3

    private fun checkCleanRecord(character: Character): Boolean =
        character.age >= 60 && !character.criminalRecord.hasRecord

    private fun checkWorldCitizen(character: Character): Boolean =
        character.family.any {
            it.relation == RelationType.SPOUSE && it.countryCode != character.countryCode
        }

    private fun checkInseparable(character: Character): Boolean =
        character.family.any { relationshipTierFor(it.relationshipLevel) == RelationshipTier.INSEPARABLE }

    private fun checkSecondGeneration(character: Character): Boolean =
        character.generationNumber >= 2

    private fun checkDynastyBuilder(character: Character): Boolean =
        character.generationNumber >= 3

    private fun checkTrueFriend(character: Character): Boolean =
        character.family.any {
            (it.relation == RelationType.FRIEND || it.relation == RelationType.BEST_FRIEND) &&
                it.alive && it.relationshipLevel >= 70
        }

    private fun checkSocialCircle(character: Character): Boolean =
        character.family.count {
            (it.relation == RelationType.FRIEND || it.relation == RelationType.BEST_FRIEND) && it.alive
        } >= 2

    private fun checkPassportStamped(character: Character): Boolean =
        character.relocationCount >= 1

    private fun checkGlobalFamily(character: Character): Boolean =
        character.family.any {
            it.relation == RelationType.CHILD && it.secondaryCountryCode != null
        }

    private fun checkHomeAwayFromHome(character: Character): Boolean {
        val origin = character.birthCountryCode
        return character.family.any { person ->
            person.alive &&
                person.countryCode != origin &&
                relationshipTierFor(person.relationshipLevel) == RelationshipTier.INSEPARABLE
        }
    }

    private fun checkWorldTraveler(character: Character): Boolean =
        character.relocationCount >= 2

    private fun checkDeepRoots(character: Character): Boolean =
        character.generationNumber >= 5

    private fun distinctJobCount(character: Character): Int {
        val titles = character.career.jobHistory.toMutableSet()
        character.career.currentJob?.title?.let { titles.add(it) }
        return titles.size
    }

    private fun childCount(character: Character): Int =
        character.family.count { it.relation == RelationType.CHILD }
}
