package com.maisha.game.domain.career

import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.ApprenticeshipSystem
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PublicSectorEntryRoute
import com.maisha.game.data.model.TradeCertificate
import com.maisha.game.data.model.VisaType
import com.maisha.game.domain.EventLogCap
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.GameRandom
import com.maisha.game.util.clampStat
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Pure-Kotlin engine executing country-authentic career entry systems (Prompt 54):
 * - Informal-sector work (variable cash earnings, zero statutory benefits/pension)
 * - Competitive civil-service entrance examinations (`KE`, `NG`, `EG`, `IN`, `PH`, `ID`, `BR`, `FR`, `JP`)
 * - National dual-training / SETA learnership / guild apprenticeship pipelines
 * - Mandatory or civic national service year (`NG` NYSC, `EG` Civic Service)
 * - Overseas contract deployment + remittances reusing [FinanceEngine.remitMoneyHome]
 */
object CountryWorkEngine {

    /** Performs an informal-economy work shift in countries where cash hustles provide accessible work. */
    fun workInformalRole(
        character: Character,
        roleTitle: String? = null,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val profile = CountryCatalog.workProfileFor(character.countryCode)
        val pickedRole = roleTitle ?: profile.typicalInformalRoles.firstOrNull() ?: "Informal Trader"
        // High variance informal income: no benefits, no pension match, low barrier
        val variance = rng.nextDouble(0.55, 1.48)
        val baseKenya = 135_000 + (character.stats.smarts * 450)
        val payout = EconomyScaler.scaleAmount((baseKenya * variance).roundToInt(), character.countryCode)
        val log = "Worked informally as $pickedRole (+${formatMoney(payout, character.countryCode)}, no formal benefits)."
        val updated = character.copy(
            career = character.career.copy(
                isInformalWork = true,
                energyLevel = (character.career.energyLevel - 14).coerceIn(0, 100),
                sideHustleDoneThisYear = true
            ),
            stats = character.stats.copy(
                money = character.stats.money + payout,
                happiness = clampStat(character.stats.happiness - 1)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, log)
        )
        return updated to log
    }

    /** Sits the national civil-service entrance examination where `publicSectorEntryRoute == EXAM`. */
    fun sitCivilServiceExam(
        character: Character,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val profile = CountryCatalog.workProfileFor(character.countryCode)
        if (profile.publicSectorEntryRoute != PublicSectorEntryRoute.EXAM) {
            return character to "${CountryCatalog.getCountry(character.countryCode).displayName} recruits public staff by structured interview."
        }
        if (character.career.civilExamPassed) {
            return character to "Already cleared the ${profile.publicExamName ?: "Civil Service Exam"}!"
        }
        val examFee = EconomyScaler.scaleAmount(12_000, character.countryCode)
        if (character.stats.money < examFee) {
            return character to "Need ${formatMoney(examFee, character.countryCode)} registration fee to sit the exam."
        }
        val passScore = ((character.stats.smarts * 0.55f) + (character.education.gpa * 10f)).coerceIn(32f, 94f)
        val passed = rng.nextFloat() < (passScore / 100f)
        val examName = profile.publicExamName ?: "Civil Service Exam"
        val log = if (passed) {
            "Passed $examName! Senior civil service and public administration posts are now unlocked."
        } else {
            "Missed the cutoff on $examName (-${formatMoney(examFee, character.countryCode)} fee); refine study and retake next year."
        }
        val baseUpdated = character.copy(
            career = character.career.copy(
                civilExamPassed = passed,
                reputation = (character.career.reputation + if (passed) 6 else 0).coerceIn(0, 100)
            ),
            stats = character.stats.copy(
                money = character.stats.money - examFee,
                happiness = clampStat(character.stats.happiness + if (passed) 7 else -4)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, log)
        )
        val updated = if (passed) baseUpdated.addConsequenceFlag("civil_service_passed") else baseUpdated
        return updated to log
    }

    /** Enrolls in country apprenticeship / dual training (e.g. German Ausbildung, SA SETA Learnership). */
    fun enrollCountryApprenticeship(
        character: Character,
        trade: TradeCertificate = TradeCertificate.ELECTRICAL_SYSTEMS
    ): Pair<Character, String> {
        val profile = CountryCatalog.workProfileFor(character.countryCode)
        if (profile.apprenticeshipSystem == ApprenticeshipSystem.NONE) {
            return character to "Formal dual apprenticeships are rare here; use direct entry roles or Trade Academy."
        }
        if (character.career.activeApprenticeshipYearsRemaining > 0) {
            return character to "Already training in ${profile.apprenticeshipName} (${character.career.activeApprenticeshipYearsRemaining}y remaining)."
        }
        if (trade in character.education.tradeCertificates) {
            return character to "You already hold ${trade.name.lowercase().replace('_', ' ')} credentials."
        }
        val programName = profile.apprenticeshipName ?: "Vocational Apprenticeship"
        val stipend = EconomyScaler.scaleAmount(150_000, character.countryCode)
        val log = "Enrolled in 2-year $programName (+${formatMoney(stipend, character.countryCode)} annual trainee stipend)."
        val updated = character.copy(
            career = character.career.copy(
                activeApprenticeshipYearsRemaining = 2,
                activeApprenticeshipTrade = trade
            ),
            stats = character.stats.copy(
                money = character.stats.money + stipend,
                happiness = clampStat(character.stats.happiness + 4)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, log)
        )
        return updated to log
    }

    /** Completes mandatory/civic national service year (`NG` NYSC, `EG` Civic Service). */
    fun completeNationalServiceYear(character: Character): Pair<Character, String> {
        val profile = CountryCatalog.workProfileFor(character.countryCode)
        if (!profile.nationalServiceRequired) {
            return character to "National service year is not required in ${CountryCatalog.getCountry(character.countryCode).displayName}."
        }
        if (character.career.nationalServiceCompleted) {
            return character to "${profile.nationalServiceName ?: "National Service"} is already completed on your record."
        }
        val allowance = EconomyScaler.scaleAmount(180_000, character.countryCode)
        val serviceName = profile.nationalServiceName ?: "National Service"
        val log = "Completed $serviceName posting (+${formatMoney(allowance, character.countryCode)} stipend, +5 rep, +4 karma)."
        val updated = character.copy(
            career = character.career.copy(
                nationalServiceCompleted = true,
                reputation = (character.career.reputation + 5).coerceIn(0, 100)
            ),
            stats = character.stats.copy(
                money = character.stats.money + allowance,
                karma = clampStat(character.stats.karma + 4),
                happiness = clampStat(character.stats.happiness + 3)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, log)
        ).addConsequenceFlag("national_service_completed")
        return updated to log
    }

    /** Launches an overseas work contract deployment using curated regional migration routes & risks/rewards. */
    fun startOverseasContract(
        character: Character,
        hostCountryCode: String? = null,
        rng: GameRandom = GameRandom.forCharacter(character)
    ): Pair<Character, String> {
        val homeProfile = CountryCatalog.workProfileFor(character.countryCode)
        val destination = hostCountryCode
            ?: homeProfile.commonMigrationRoutes.firstOrNull()
            ?: return character to "No overseas contract corridors active."
        val agencyFee = EconomyScaler.scaleAmount(85_000, character.countryCode)
        if (character.stats.money < agencyFee) {
            return character to "Need ${formatMoney(agencyFee, character.countryCode)} placement & visa processing fee."
        }
        // Accredited contracts pay strong foreign wages; rare unvetted delay risks extra fee
        val vettedSmooth = rng.nextFloat() < 0.85f
        val signingBonusHost = EconomyScaler.scaleAmount(if (vettedSmooth) 240_000 else 110_000, destination)
        val log = if (vettedSmooth) {
            "Signed accredited overseas work contract in ${CountryCatalog.getCountry(destination).displayName}!"
        } else {
            "Bureaucratic visa delays trimmed net contract advance in ${CountryCatalog.getCountry(destination).displayName}."
        }
        val updated = character.copy(
            countryCode = destination,
            currentVisa = VisaType.WORK,
            career = character.career.copy(
                isOverseasContractActive = true,
                overseasHostCountryCode = destination,
                stress = (character.career.stress + 6f).coerceIn(0f, 100f)
            ),
            stats = character.stats.copy(
                money = (character.stats.money - agencyFee + EconomyScaler.convertCurrency(signingBonusHost, destination, destination)).coerceAtLeast(0),
                happiness = clampStat(character.stats.happiness + if (vettedSmooth) 4 else -3)
            ),
            eventLog = EventLogCap.prepend(character.eventLog, log)
        )
        return updated to log
    }

    /** Sends home-country contract remittance using [FinanceEngine.remitMoneyHome]. */
    fun sendContractRemittance(
        character: Character,
        amountInHostCurrency: Int,
        financeEngine: FinanceEngine = FinanceEngine()
    ): FinanceEngine.RemittanceResult = financeEngine.remitMoneyHome(character, amountInHostCurrency)

    /** Advances multi-year apprenticeships cleanly during yearly tick. */
    fun tickCountryCareerSystemsYear(character: Character): Character {
        val yearsLeft = character.career.activeApprenticeshipYearsRemaining
        if (yearsLeft <= 0) return character
        val nextLeft = yearsLeft - 1
        return if (nextLeft <= 0) {
            val earnedTrade = character.career.activeApprenticeshipTrade ?: TradeCertificate.ELECTRICAL_SYSTEMS
            val profile = CountryCatalog.workProfileFor(character.countryCode)
            character.copy(
                career = character.career.copy(
                    activeApprenticeshipYearsRemaining = 0,
                    activeApprenticeshipTrade = null,
                    apprenticeshipCompleted = true,
                    reputation = (character.career.reputation + 6).coerceIn(0, 100)
                ),
                education = character.education.copy(
                    tradeCertificates = character.education.tradeCertificates + earnedTrade
                ),
                eventLog = EventLogCap.prepend(
                    character.eventLog,
                    "Graduated ${profile.apprenticeshipName ?: "Vocational Apprenticeship"} and earned ${earnedTrade.name.lowercase().replace('_', ' ')} credentials!"
                )
            )
        } else {
            val stipend = EconomyScaler.scaleAmount(150_000, character.countryCode)
            character.copy(
                career = character.career.copy(activeApprenticeshipYearsRemaining = nextLeft),
                stats = character.stats.copy(money = character.stats.money + stipend)
            )
        }
    }
}
