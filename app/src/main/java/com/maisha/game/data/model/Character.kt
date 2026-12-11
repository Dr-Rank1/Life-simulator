// app/src/main/java/com/maisha/game/data/model/Character.kt (modified — birthCountryCode for relocation)
package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import com.maisha.game.domain.YearQuest
import kotlinx.serialization.Serializable

/**
 * Complete playable state for one life in a save slot.
 *
 * Immutable between engine calls; engines return updated copies via [copy].
 * Persisted by [com.maisha.game.data.local.CharacterRepository] as a Room row with JSON blobs.
 *
 * @property countryCode Current country of residence (jobs, events, flavor).
 * @property birthCountryCode Country where this life began; used for heritage and relocation achievements.
 * @property secondaryCountryCode Optional second nationality (mixed-heritage flows); usually null on Character.
 * @property citizenships Passport countries held; defaults to [birthCountryCode] when empty (legacy saves).
 * @property currentVisa Active visa when living without citizenship in [countryCode]; null if citizen.
 * @property visaYearsRemaining Years left on [currentVisa] before deportation risk.
 * @property hasDrivingLicense Whether the character has passed a driving test.
 * @property will Custom estate shares: person id → percentage (1–100). Null uses even split among children.
 * @property generationNumber Starts at 1 for a new slot life; increments on legacy continuation.
 * @property ancestryHistory Deceased prior generations in this slot (append-only on legacy).
 * @property eventLog Newest-first text lines; capped on save via [com.maisha.game.domain.EventLogCap].
 */
@Immutable
@Serializable
data class Character(
    val name: String,
    val age: Int,
    val gender: Gender,
    val stats: Stats,
    val birthYear: Int,
    val alive: Boolean = true,
    val countryCode: String = "XX",
    val birthCountryCode: String = "XX",
    val secondaryCountryCode: String? = null,
    val citizenships: List<String> = emptyList(),
    val currentVisa: VisaType? = null,
    val visaYearsRemaining: Int = 0,
    val hasDrivingLicense: Boolean = false,
    /** Person id → estate percentage. Null triggers even split among living children. */
    val will: Map<String, Int>? = null,
    val relocationCount: Int = 0,
    val yearsInCurrentCountry: Int = 0,
    val lastRelocationAge: Int? = null,
    val lastHolidayAge: Int? = null,
    val relocationHistory: List<String> = emptyList(),
    val ancestryHistory: List<AncestryEntry> = emptyList(),
    val avatarConfig: AvatarConfig = AvatarConfig.DEFAULT,
    val eventLog: List<String> = emptyList(),
    val family: List<Person> = emptyList(),
    val education: EducationState = EducationState(),
    val career: CareerState = CareerState(),
    val assets: List<Asset> = emptyList(),
    val pets: List<Pet> = emptyList(),
    val criminalRecord: CriminalRecord = CriminalRecord(),
    val activeConditions: List<HealthCondition> = emptyList(),
    val generationNumber: Int = 1,
    val economicState: EconomicState = EconomicState(),
    /** Fictional stock/investment portfolio (cash at risk, not gambling). */
    val investmentPortfolioValue: Int = 0,
    /** Last yearly portfolio return percentage (for UI). */
    val lastPortfolioReturnPercent: Int = 0,
    /** Safe bank-style savings (modest interest; not market risk). */
    val savingsBalance: Int = 0,
    /** Last yearly savings interest percentage (for UI). */
    val lastSavingsInterestPercent: Int = 0,
    val lifestyle: LifestyleState = LifestyleState(),
    val socialMedia: SocialMediaState = SocialMediaState(),
    val skills: List<SkillProgress> = emptyList(),
    val businesses: List<Business> = emptyList(),
    val politics: PoliticalState = PoliticalState(),
    /** Soft goals for the current in-game year (persisted). */
    val activeYearQuests: List<YearQuest> = emptyList(),
    /** Consecutive years with every year-quest completed. */
    val questYearStreak: Int = 0,
    val questsCompletedThisYear: Int = 0,
    val unlockedMilestoneIds: List<String> = emptyList(),
    val bucketList: List<BucketGoal> = emptyList(),
    /** Master-skill showcase payout claimed this year. */
    val skillShowcaseDoneThisYear: Boolean = false,
    val doubleLife: DoubleLifeState = DoubleLifeState(),
    val socialEcosystem: SocialEcosystemState = SocialEcosystemState(),
    val finance: PersonalFinanceState = PersonalFinanceState(),
    /** Annual end-of-year checkpoints recorded once per age-up (capped at 120 entries). */
    val yearSnapshots: List<YearSnapshot> = emptyList(),
    /** Delayed consequences scheduled by Schema 2.0 choices (`choice.schedules`). */
    val pendingEvents: List<PendingScheduledEvent> = emptyList(),
    /** Personality / life traits active on this character (used by `trait:` conditions & TraitEngine). */
    val traits: List<String> = emptyList(),
    /** Deterministic per-life PRNG seed used by [com.maisha.game.domain.GameRandom]. */
    val rngSeed: Long = 0L,
    /** Number of PRNG draws already consumed in this life so reloads resume identically. */
    val rngDrawCount: Long = 0L,
    /** Persisted calendar era, active bounded world modifiers, and recent yearly headlines. */
    val worldState: WorldState = WorldState(),
    /** Equipped Legacy Family Perk IDs (max 3 active) carried into new lives & heirs. */
    val activeFamilyPerkIds: List<String> = emptyList()
) {
    /** Current in-world calendar year derived deterministically from [birthYear] + [age]. */
    fun currentCalendarYear(): Int = birthYear + age

    /** Read-only active world modifiers, collapsing safely to [WorldModifiers.NEUTRAL] when toggled off. */
    fun activeWorldModifiers(): WorldModifiersReadOnly =
        if (worldState.enabled) worldState.modifiers else WorldModifiers.NEUTRAL
    /** Passports held; falls back to birth country for pre-immigration saves. */
    fun passportsHeld(): List<String> =
        citizenships.ifEmpty { listOf(birthCountryCode) }.distinct()

    fun holdsCitizenship(countryCode: String = this.countryCode): Boolean =
        countryCode in passportsHeld()

    fun isLivingAbroad(): Boolean = !holdsCitizenship(countryCode)

    fun hasConsequenceFlag(flag: String): Boolean = education.hasConsequenceFlag(flag)
    fun addConsequenceFlag(flag: String): Character = copy(education = education.addConsequenceFlag(flag))
    fun removeConsequenceFlag(flag: String): Character = copy(education = education.removeConsequenceFlag(flag))

    fun hasTrait(traitId: String): Boolean {
        val target = traitId.trim()
        return traits.any { it.equals(target, ignoreCase = true) }
    }

    fun addTrait(traitId: String): Character {
        val normalized = traitId.trim().uppercase()
        if (normalized.isEmpty() || hasTrait(normalized)) return this
        return copy(traits = traits + normalized)
    }

    fun removeTrait(traitId: String): Character {
        val normalized = traitId.trim()
        return copy(traits = traits.filterNot { it.equals(normalized, ignoreCase = true) })
    }
}
