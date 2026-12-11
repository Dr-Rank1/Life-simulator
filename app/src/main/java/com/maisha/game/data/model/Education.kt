// app/src/main/java/com/maisha/game/data/model/Education.kt
package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class SchoolStage {
    NONE,
    PRIMARY,
    SECONDARY,
    UNIVERSITY,
    GRADUATED
}

@Serializable
enum class TradeCertificate(
    val title: String,
    val tuitionBaseKenya: Int,
    val unlockedJobTitle: String,
    val description: String
) {
    AUTOMOTIVE_TECH(
        title = "Automotive Diagnostics",
        tuitionBaseKenya = 22_000,
        unlockedJobTitle = "Master Diagnostic Tech",
        description = "Master modern EV and powertrain systems (+8% pay)."
    ),
    ELECTRICAL_SYSTEMS(
        title = "Industrial Electrical Systems",
        tuitionBaseKenya = 26_000,
        unlockedJobTitle = "Industrial Electrical Lead",
        description = "High-voltage switchgear, automation & site grid certification (+8% pay)."
    ),
    CULINARY_ARTS(
        title = "Culinary Arts & Pastry",
        tuitionBaseKenya = 20_000,
        unlockedJobTitle = "Executive Head Chef",
        description = "Classical brigade kitchens, pastry arts & hospitality mastery (+8% pay)."
    ),
    IT_CLOUD_BOOTCAMP(
        title = "Cloud & Security Bootcamp",
        tuitionBaseKenya = 32_000,
        unlockedJobTitle = "Cloud Systems Specialist",
        description = "Intensive Linux, Kubernetes & cybersecurity practitioner track (+8% pay)."
    ),
    CONSTRUCTION_FOREMAN(
        title = "Site Foremanship & Surveying",
        tuitionBaseKenya = 28_000,
        unlockedJobTitle = "Commercial Site Foreman",
        description = "Structural scheduling, safety compliance & quantity surveying (+8% pay)."
    )
}

@Serializable
enum class StudyEffort {
    SLACK,
    NORMAL,
    HARD
}

/** Secondary-school extracurricular — one active club while enrolled. */
@Serializable
enum class SchoolClub {
    DEBATE,
    FOOTBALL,
    DRAMA,
    CODING,
    MUSIC
}

/** Childhood obsession / aptitude seed tracked from early childhood (ages 4–10) and developed across life via [Passion]. */
@Serializable
enum class ChildhoodAptitude {
    NONE,
    ATHLETICS,
    ARTS_MUSIC,
    TECH_TINKERING,
    ACADEMICS,
    STREET_HUSTLE
}

/**
 * Mastery ladder unifying the five [ChildhoodAptitude] tracks from childhood spark through adulthood mastery.
 */
@Serializable
enum class PassionTier(
    val rank: Int,
    val minScore: Int
) {
    UNEXPLORED(rank = 0, minScore = 0),
    SPARK(rank = 1, minScore = 1),
    HOBBY(rank = 2, minScore = 20),
    DEDICATED(rank = 3, minScore = 45),
    VIRTUOSO(rank = 4, minScore = 70),
    MASTER(rank = 5, minScore = 90);

    companion object {
        fun fromScore(track: ChildhoodAptitude, score: Int): PassionTier {
            if (track == ChildhoodAptitude.NONE || score <= 0) return UNEXPLORED
            val clamped = score.coerceIn(0, 100)
            return when {
                clamped >= MASTER.minScore -> MASTER
                clamped >= VIRTUOSO.minScore -> VIRTUOSO
                clamped >= DEDICATED.minScore -> DEDICATED
                clamped >= HOBBY.minScore -> HOBBY
                else -> SPARK
            }
        }

        fun nextThresholdFor(score: Int): Int? = when {
            score < SPARK.minScore -> SPARK.minScore
            score < HOBBY.minScore -> HOBBY.minScore
            score < DEDICATED.minScore -> DEDICATED.minScore
            score < VIRTUOSO.minScore -> VIRTUOSO.minScore
            score < MASTER.minScore -> MASTER.minScore
            else -> null
        }
    }
}

/**
 * Unified lifelong Passion view derived from [EducationState.childhoodAptitude] & [EducationState.aptitudeScore].
 * Keeps all legacy aptitude gates (`requires_aptitude_*`, school clubs, scholarships) compatible.
 */
@Immutable
@Serializable
data class Passion(
    val track: ChildhoodAptitude = ChildhoodAptitude.NONE,
    val score: Int = 0,
    val tier: PassionTier = PassionTier.fromScore(track, score),
    val practicedThisYear: Boolean = false
) {
    val isActive: Boolean get() = track != ChildhoodAptitude.NONE && score > 0
    val nextTierMinScore: Int? get() = PassionTier.nextThresholdFor(score)
    val masteryProgress: Float get() = (score.coerceIn(0, 100) / 100f)

    fun careerHireBonus(): Float = when (tier) {
        PassionTier.UNEXPLORED -> 0f
        PassionTier.SPARK -> 0.01f
        PassionTier.HOBBY -> 0.02f
        PassionTier.DEDICATED -> 0.04f
        PassionTier.VIRTUOSO -> 0.06f
        PassionTier.MASTER -> 0.09f
    }
}

/** Social clique standing in middle and secondary school (ages 11–17). */
@Serializable
enum class SchoolClique {
    UNAFFILIATED,
    NERDS,
    JOCKS,
    REBELS,
    POPULARS,
    OUTCASTS
}

/**
 * Progression rank inside a [SchoolClub].
 * Display titles vary by club (e.g. Starter vs Treasurer, Captain vs President).
 */
@Serializable
enum class ClubRank {
    MEMBER,
    OFFICER,
    CAPTAIN
}

/** How hard the player practices during a club activity this year. */
@Serializable
enum class ClubPracticeIntensity {
    LIGHT,
    NORMAL,
    INTENSE
}

/** University majors offered after secondary exams. */
@Serializable
enum class UniversityMajor(
    val courseLabel: String,
    /** Typical program length in years. */
    val programYears: Int,
    /** Career track this major unlocks more easily after graduation. */
    val careerTrack: CareerTrack
) {
    COMPUTER_SCIENCE("Computer Science", 4, CareerTrack.SOFTWARE),
    LAW("Law", 4, CareerTrack.LEGAL),
    MEDICINE("Medicine", 5, CareerTrack.MEDICAL),
    BUSINESS("Business", 3, CareerTrack.CORPORATE),
    COMMUNICATIONS("Communications", 3, CareerTrack.ENTERTAINMENT),
    ENGINEERING("Engineering", 4, CareerTrack.SOFTWARE),
    NURSING("Nursing", 4, CareerTrack.MEDICAL)
}

/** How the player finances university tuition. */
@Serializable
enum class UniversityFunding {
    CASH,
    LOAN,
    SCHOLARSHIP
}

/** Graduation distinction based on cumulative university GPA. */
@Serializable
enum class GraduationHonors {
    NONE,
    PASS,
    CUM_LAUDE,
    MAGNA_CUM_LAUDE,
    SUMMA_CUM_LAUDE,
    FIRST_CLASS
}

@Serializable
enum class ExamType {
    KCPE,
    KCSE
}

/** Kind of school exam on the yearly schedule. */
@Serializable
enum class ExamKind {
    MIDTERM,
    FINALS,
    NATIONAL_EXIT
}

/**
 * A scheduled exam the player can prepare for.
 *
 * @property yearsUntilDue 0 = imminent / this school year.
 * @property preparedness How ready the player is (0–100), raised by prep actions.
 */
@Serializable
data class ExamSchedule(
    val id: String,
    val kind: ExamKind,
    val title: String,
    val yearsUntilDue: Int = 0,
    val preparedness: Int = 40
)

/** Player choice when an exam prompt fires (or from the School card). */
@Serializable
enum class ExamPrepChoice {
    STUDY_HARD,
    STUDY_NORMAL,
    CRAM,
    CHEAT
}

@Serializable
data class ExamResult(
    val passed: Boolean,
    val grade: String,
    val score: Float
)

/** People you meet and interact with while enrolled. */
@Serializable
enum class SchoolRole {
    CLASSMATE,
    BEST_CLASSMATE,
    BULLY,
    TEACHER,
    CRUSH
}

/**
 * A named school NPC (classmate, bully, crush, or teacher).
 * Cleared when you leave school / graduate.
 *
 * @property traits BitLife-style personality tags shown on their profile.
 * @property secret Hidden detail revealed when bond is high enough.
 * @property status Public gossip / role status at school.
 * @property secretRevealed Whether the player has learned [secret].
 */
@Immutable
@Serializable
data class SchoolPerson(
    val id: String,
    val name: String,
    val role: SchoolRole,
    val gender: Gender = Gender.MALE,
    val age: Int,
    val relationshipLevel: Int = 50,
    val subject: String? = null,
    val avatarConfig: AvatarConfig = AvatarConfig.DEFAULT,
    val interactedThisYear: Boolean = false,
    val traits: List<String> = emptyList(),
    val secret: String? = null,
    val status: String? = null,
    val secretRevealed: Boolean = false,
    val clique: SchoolClique = SchoolClique.UNAFFILIATED
)

/** Direct BitLife-style interactions with a [SchoolPerson]. */
@Serializable
enum class SchoolPersonAction {
    CHAT,
    COMPLIMENT,
    INSULT,
    ASK_OUT,
    SPREAD_RUMOR,
    BRIBE_GIFT,
    PASS_NOTE,
    BEFRIEND_BULLY,
    JOIN_CLIQUE
}

/** Player-driven school activities (one academic + one social per year). */
@Serializable
enum class SchoolActivity {
    STUDY_GROUP,
    LIBRARY_STUDY,
    ASK_TEACHER_HELP,
    HANG_OUT,
    CONFRONT_BULLY,
    START_FIGHT,
    SKIP_CLASS,
    PULL_PRANK,
    TALK_BACK,
    SCHOOL_DANCE,
    CLUB_PRACTICE,
    GROUP_PROJECT,
    PLAYGROUND_HUSTLE
}

/** Choice at an expulsion hearing after repeated detentions. */
@Serializable
enum class ExpulsionHearingChoice {
    MERCY,
    DEFIANT,
    /** Leave for another school — keep enrolled, reset roster, start on probation. */
    TRANSFER
}

/**
 * School progression for a [Character].
 *
 * Internal exam fields use KCPE/KCSE names historically; UI shows country-specific exam names.
 *
 * @property expelled When true, blocks enrollment and grade advance (set by expulsion events).
 * @property droppedOutFrom Stage voluntarily left (SECONDARY or UNIVERSITY); blocks re-enrollment in that tier.
 * @property kcpePassed Primary exit exam pass flag; gates secondary enrollment at age 14.
 * @property kcseGrade Letter grade string; gates university via points threshold.
 * @property schoolPeople Classmates, teachers, bullies, and crushes while enrolled.
 * @property schoolReputation Standing with staff and peers (0–100).
 * @property pendingExams Upcoming midterms, finals, and national exit exams.
 * @property examStress Pressure from hard studying and imminent exams (0–100).
 */
@Immutable
@Serializable
data class EducationState(
    val stage: SchoolStage = SchoolStage.NONE,
    val currentGrade: Int = 0,
    val gpa: Float = 0f,
    val expelled: Boolean = false,
    val droppedOutFrom: SchoolStage? = null,
    val courseOfStudy: String? = null,
    /** Structured major while in / after university (preferred over free-text [courseOfStudy]). */
    val universityMajor: UniversityMajor? = null,
    /** How tuition is being paid. */
    val universityFunding: UniversityFunding? = null,
    /** Outstanding student loan principal (integer currency units). */
    val studentLoanBalance: Int = 0,
    /** Annual tuition billed while enrolled (0 if scholarship covers it). */
    val tuitionPerYear: Int = 0,
    /** True when a merit scholarship waived tuition. */
    val scholarshipActive: Boolean = false,
    /** Honors awarded on graduation. */
    val graduationHonors: GraduationHonors = GraduationHonors.NONE,
    /** Campus work-study shift claimed this year while at university. */
    val campusJobDoneThisYear: Boolean = false,
    /** Major internship claimed this year while at university. */
    val internshipDoneThisYear: Boolean = false,
    /** Cumulative internship seasons completed (resume signal). */
    val internshipYearsCompleted: Int = 0,
    /** After graduating, offer matching career track once on Age Up / Career tab. */
    val pendingCareerTrackOffer: Boolean = false,
    val schoolName: String? = null,
    val kcpePassed: Boolean? = null,
    val kcseGrade: String? = null,
    /** Applied on the next grade advance during Age Up. */
    val plannedStudyEffort: StudyEffort = StudyEffort.NORMAL,
    /** Active extracurricular while in upper primary or secondary. */
    val schoolClub: SchoolClub? = null,
    val clubRank: ClubRank = ClubRank.MEMBER,
    /** Ability / performance inside the active club (0–100). */
    val clubSkill: Int = 0,
    /** Standing of the club / your contribution (0–100). */
    val clubPrestige: Int = 0,
    /** Club practice / activity used this year. */
    val clubActivityDoneThisYear: Boolean = false,
    /** Captain/President unlocked a major yearly showcase event. */
    val clubMajorEventReady: Boolean = false,
    /** Championships / fairs won — persists after leaving school for scholarships & careers. */
    val clubAwardsWon: Int = 0,
    /** Years spent as Team Captain / President (cumulative). */
    val clubYearsAsCaptain: Int = 0,
    /** Last club remembered on the resume after membership ends. */
    val clubResumeClub: SchoolClub? = null,
    /** Officer+ fundraiser used this year. */
    val clubFundraiserDoneThisYear: Boolean = false,
    /** Inter-school rivalry / scrimmage used this year. */
    val clubRivalryDoneThisYear: Boolean = false,
    /** Officer+ leadership strategy session used this year. */
    val clubStrategyDoneThisYear: Boolean = false,
    /** Officer+ mentoring junior members used this year. */
    val clubMentoringDoneThisYear: Boolean = false,
    /** Extracurricular fame from wins and showcases (0–100); persists on resume. */
    val clubFame: Int = 0,
    /** Letter jacket / varsity mark earned through strong club performance. */
    val clubLetterJacket: Boolean = false,
    val schoolPeople: List<SchoolPerson> = emptyList(),
    val schoolReputation: Int = 50,
    /** Academic school activity used this year (study group, library, project…). */
    val academicActionDoneThisYear: Boolean = false,
    /** Social school activity used this year (hang out, dance, confront…). */
    val socialActionDoneThisYear: Boolean = false,
    /** Lifetime detentions served (resume / legacy). */
    val detentionYears: Int = 0,
    /** Detentions earned in the current school year — hearing triggers at threshold. */
    val detentionCountThisYear: Int = 0,
    /** Summoned to an expulsion hearing after too many detentions. */
    val pendingExpulsionHearing: Boolean = false,
    /** On probation after begging for mercy at a hearing. */
    val onProbation: Boolean = false,
    /** Served detention hall this year (clears one strike). */
    val detentionServedThisYear: Boolean = false,
    /** Appealed / apologized to the principal this year. */
    val principalAppealDoneThisYear: Boolean = false,
    /** Consecutive failed school exams (year finals / national). */
    val failedExamStreak: Int = 0,
    val pendingExams: List<ExamSchedule> = emptyList(),
    val examStress: Int = 0,
    /** School-card exam prep action used this year. */
    val examPrepDoneThisYear: Boolean = false,
    /** Set when cheat prep succeeds unnoticed — raises catch risk on exam day. */
    val plannedCheatOnExam: Boolean = false,
    /** Short summary of the last exam outcome for the School card. */
    val lastExamSummary: String? = null,
    /** Primary childhood obsession / aptitude seed explored ages 4–10. */
    val childhoodAptitude: ChildhoodAptitude = ChildhoodAptitude.NONE,
    /** Aptitude mastery score (0–100) feeding into clubs, scholarships, and careers. */
    val aptitudeScore: Int = 0,
    /** Childhood hobby/aptitude exploration claimed this year. */
    val aptitudeExploredThisYear: Boolean = false,
    /** Middle/secondary school social clique standing. */
    val schoolClique: SchoolClique = SchoolClique.UNAFFILIATED,
    /** Standing within the current school clique (0–100). */
    val cliqueStanding: Int = 50,
    /** Parental trust score (0–100) affecting curfew and teen freedom. */
    val parentalTrust: Int = 80,
    /** Curfew hour in 24h format (e.g. 21 = 9:00 PM, 22 = 10:00 PM). */
    val curfewHour: Int = 21,
    /** Lightweight multi-year narrative consequence flags for callbacks and story arcs. */
    val consequenceFlags: Set<String> = emptySet(),
    /** Accredited adult vocational certificates earned via Trade Academy. */
    val tradeCertificates: Set<TradeCertificate> = emptySet(),
    /** True when adult night school or trade academy was completed this year. */
    val nightSchoolAttendedThisYear: Boolean = false,
    /** True when teen/adult Passion mastery practice was done this year. */
    val passionPracticedThisYear: Boolean = false
) {
    fun passion(): Passion = Passion(
        track = childhoodAptitude,
        score = aptitudeScore.coerceIn(0, 100),
        tier = PassionTier.fromScore(childhoodAptitude, aptitudeScore),
        practicedThisYear = passionPracticedThisYear || aptitudeExploredThisYear
    )

    val passionTier: PassionTier
        get() = PassionTier.fromScore(childhoodAptitude, aptitudeScore)

    fun hasConsequenceFlag(flag: String): Boolean = consequenceFlags.contains(flag)
    fun addConsequenceFlag(flag: String): EducationState = copy(consequenceFlags = consequenceFlags + flag)
    fun removeConsequenceFlag(flag: String): EducationState = copy(consequenceFlags = consequenceFlags - flag)
}
