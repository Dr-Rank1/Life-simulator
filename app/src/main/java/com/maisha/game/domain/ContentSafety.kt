package com.maisha.game.domain

import com.maisha.game.data.model.LifeEvent

/**
 * Pure domain representation of player content-comfort preferences persisted under `Settings > Content`.
 * All four categories default to `true` so standard gameplay remains unchanged unless opted out.
 */
data class ContentComfortSettings(
    val allowViolenceAndCrime: Boolean = true,
    val allowMatureRomance: Boolean = true,
    val allowSubstanceUse: Boolean = true,
    val allowDeathAndSelfHarm: Boolean = true
)

/**
 * Content safety categories used to tag [LifeEvent] JSON packs and filter eligible story events.
 */
enum class ContentSafetyCategory(val tag: String) {
    VIOLENCE_AND_CRIME(ContentSafetyCatalog.TAG_VIOLENCE_AND_CRIME),
    MATURE_ROMANCE(ContentSafetyCatalog.TAG_MATURE_ROMANCE),
    SUBSTANCE_USE(ContentSafetyCatalog.TAG_SUBSTANCE_USE),
    DEATH_AND_SELF_HARM(ContentSafetyCatalog.TAG_DEATH_AND_SELF_HARM)
}

/**
 * Pure Kotlin audit rules and safe-messaging helpers for story events.
 *
 * Defines:
 * - Canonical `content_*` JSON tags filtered by [ContentComfortSettings] in [EventRepository].
 * - Curated sensitive keyword detectors used to verify complete tagging coverage across all asset packs.
 * - Safe-messaging guards ensuring zero events describe suicide or self-harm methods and surfacing
 *   a global helpline link (`findahelpline.com`) whenever suicide/self-harm themes appear.
 */
object ContentSafetyCatalog {

    const val TAG_VIOLENCE_AND_CRIME = "content_violence_crime"
    const val TAG_MATURE_ROMANCE = "content_mature_romance"
    const val TAG_SUBSTANCE_USE = "content_substance_use"
    const val TAG_DEATH_AND_SELF_HARM = "content_death_self_harm"
    const val TAG_SELF_HARM_SUPPORT = "content_self_harm_support"

    const val HELPLINE_URL = "https://findahelpline.com"

    val allComfortTags: Set<String> = ContentSafetyCategory.entries.map { it.tag }.toSet()

    /**
     * Keywords indicating genuine violence, bodily threat, weaponry, bullying, incarceration, or crime.
     * Deliberately excludes idiomatic sports/music phrases and non-prison safety stewards.
     */
    private val violenceCrimePatterns: List<Regex> = listOf(
        Regex("""\b(gunfire|gunshot|handgun|firearm|with a weapon|deadly weapon|knife|knives|ambush|ambushed|assault|murder|murdered|stab|stabbed|shooting)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(fight back|yard fight|fight breaks out|shove|shoved|shoves|shoving|bully|bullies|bullying)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(prison|inmate|inmates|solitary|jail|prison warden|cellmate|expunge|expungement)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(crime|crimes|criminal|shoplift|shoplifting|pickpocket|burglar|burglars|burglary|heist|theft|stolen|smuggler|smugglers|smuggling|trafficking|blackmail|extort|extorted|extortion|hush money|accepted a bribe|bribery|counterfeit|counterfeiting|forged|embezzle|embezzlement|fraud|fraudster|fraudulent|scam|scammer|scammers|scams|phish|phishing)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(arrest|arrested|arresting|police|squatters)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bthreatening notes\b""", RegexOption.IGNORE_CASE)
    )

    /**
     * Keywords indicating mature romantic intimacy, infidelity/affairs, or explicit sexual temptation.
     */
    private val matureRomancePatterns: List<Regex> = listOf(
        Regex("""\b(intimacy|intimate|an affair|love affair|extramarital|unfaithful|one[- ]night stand|sexual|contraception|condom|flirt|flirting|seductive|seduce)\b""", RegexOption.IGNORE_CASE)
    )

    /**
     * Keywords indicating alcohol venues/consumption, binge drinking, smoking/nicotine, or illicit drugs.
     */
    private val substanceUsePatterns: List<Regex> = listOf(
        Regex("""\b(alcohol|beer|whiskey|vodka|rum|gin|tequila|cocktail|cocktails|pint|pints|pub|tavern|wine bar|at a bar|drunk|hangover|intoxicated|booze|liquor|oktoberfest|drinking song|one drink)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(cigarette|cigarettes|cigar|vape|vaping|nicotine|tobacco|cannabis|marijuana|cocaine|heroin|narcotic|narcotics|overdose|rehab|sober|sobriety)\b""", RegexOption.IGNORE_CASE)
    )

    /**
     * Keywords indicating death, bereavement, memorials/graves, terminal illness, grief, or self-harm.
     */
    private val deathAndSelfHarmPatterns: List<Regex> = listOf(
        Regex("""\b(cemetery|grave|graves|burial|funeral|funerals|ofrenda|eulogy|condolences|bereavement|hospice|cremation|widow|widows|widower|orphan|terminal illness|grief)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(half-dead)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(suicide|suicides|suicidal|self[- ]harm|kill myself|kill yourself|end my life|end your life|take my life|take your life)\b""", RegexOption.IGNORE_CASE)
    )

    /**
     * Specific detector for events touching suicide or self-harm themes that must display a
     * helpline support link (`findahelpline.com`).
     */
    private val selfHarmSupportPatterns: List<Regex> = listOf(
        Regex("""\b(suicide|suicides|suicidal|self[- ]harm|self[- ]injury|kill myself|kill yourself|end my life|end your life|take my life|take your life|don't want to live|want to disappear forever)\b""", RegexOption.IGNORE_CASE)
    )

    /**
     * Safe-messaging prohibition guard: fails automated content tests if any event ever describes
     * actionable suicide or self-harm methods.
     */
    private val unsafeSelfHarmMethodPatterns: List<Regex> = listOf(
        Regex("""\b(how to (?:hang|overdose|cut|kill yourself|end your life)|tie a noose|swallow (?:all )?(?:the )?pills to|slit (?:your|my) wrists|lethal dose)\b""", RegexOption.IGNORE_CASE)
    )

    /** Returns all text fields of [event] concatenated for keyword inspection. */
    fun combinedText(event: LifeEvent): String = buildString {
        append(event.text)
        event.choices.forEach { choice ->
            append(' ')
            append(choice.label)
            append(' ')
            append(choice.resultText)
        }
    }

    /** Infers all [ContentSafetyCategory] classifications required by text or structural tags on [event]. */
    fun detectCategories(event: LifeEvent): Set<ContentSafetyCategory> {
        val text = combinedText(event)
        val detected = linkedSetOf<ContentSafetyCategory>()

        val hasCrimeStructuralTag = event.tags.any {
            it == "crime" || it == "prison" || it == "requires_incarcerated"
        } || event.choices.any { !it.triggersCrime.isNullOrBlank() }
        if (hasCrimeStructuralTag || violenceCrimePatterns.any { it.containsMatchIn(text) }) {
            detected += ContentSafetyCategory.VIOLENCE_AND_CRIME
        }
        if (matureRomancePatterns.any { it.containsMatchIn(text) }) {
            detected += ContentSafetyCategory.MATURE_ROMANCE
        }
        if (substanceUsePatterns.any { it.containsMatchIn(text) }) {
            detected += ContentSafetyCategory.SUBSTANCE_USE
        }
        if (deathAndSelfHarmPatterns.any { it.containsMatchIn(text) } || TAG_SELF_HARM_SUPPORT in event.tags) {
            detected += ContentSafetyCategory.DEATH_AND_SELF_HARM
        }
        return detected
    }

    /** Returns true when [event] is missing any required `content_*` tag for its detected sensitive keywords. */
    fun missingRequiredTags(event: LifeEvent): Set<String> {
        val required = detectCategories(event).map { it.tag }.toSet()
        return required - event.tags.toSet()
    }

    /**
     * Evaluates whether [event] is permitted under [comfort], checking both explicit `content_*` tags
     * and runtime structural/keyword safety classification so dynamic events are also respected.
     */
    fun isEventAllowed(
        event: LifeEvent,
        comfort: ContentComfortSettings
    ): Boolean {
        if (comfort.allowViolenceAndCrime &&
            comfort.allowMatureRomance &&
            comfort.allowSubstanceUse &&
            comfort.allowDeathAndSelfHarm
        ) {
            return true
        }

        val tags = event.tags
        var cachedText: String? = null
        fun text(): String = cachedText ?: combinedText(event).also { cachedText = it }

        if (!comfort.allowViolenceAndCrime) {
            if (tags.any {
                    it == TAG_VIOLENCE_AND_CRIME ||
                        it == "crime" ||
                        it == "prison" ||
                        it == "requires_incarcerated"
                } ||
                event.choices.any { !it.triggersCrime.isNullOrBlank() } ||
                violenceCrimePatterns.any { it.containsMatchIn(text()) }
            ) {
                return false
            }
        }
        if (!comfort.allowMatureRomance) {
            if (TAG_MATURE_ROMANCE in tags || matureRomancePatterns.any { it.containsMatchIn(text()) }) {
                return false
            }
        }
        if (!comfort.allowSubstanceUse) {
            if (TAG_SUBSTANCE_USE in tags || substanceUsePatterns.any { it.containsMatchIn(text()) }) {
                return false
            }
        }
        if (!comfort.allowDeathAndSelfHarm) {
            if (TAG_DEATH_AND_SELF_HARM in tags ||
                TAG_SELF_HARM_SUPPORT in tags ||
                deathAndSelfHarmPatterns.any { it.containsMatchIn(text()) }
            ) {
                return false
            }
        }
        return true
    }

    /**
     * Returns true when [event] touches suicide or self-harm themes and should show the
     * global helpline support link (`https://findahelpline.com`).
     */
    fun requiresSelfHarmSupport(event: LifeEvent): Boolean {
        if (TAG_SELF_HARM_SUPPORT in event.tags) return true
        val text = combinedText(event)
        return selfHarmSupportPatterns.any { it.containsMatchIn(text) }
    }

    /** Returns true if any text in [event] violates safe messaging by describing self-harm methods. */
    fun containsUnsafeSelfHarmMethod(event: LifeEvent): Boolean {
        val text = combinedText(event)
        return unsafeSelfHarmMethodPatterns.any { it.containsMatchIn(text) }
    }

    /** Returns true if arbitrary [rawText] describes actionable suicide or self-harm methods. */
    fun containsUnsafeSelfHarmMethodText(rawText: String): Boolean =
        unsafeSelfHarmMethodPatterns.any { it.containsMatchIn(rawText) }
}
