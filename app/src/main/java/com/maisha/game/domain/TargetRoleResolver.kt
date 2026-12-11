package com.maisha.game.domain

import com.maisha.game.data.model.Character
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.data.model.WorkplacePerson

/**
 * Pure-Kotlin NPC target resolved from `LifeEvent.target` (or legacy tag hints).
 */
data class ResolvedEventTarget(
    val canonicalRole: String,
    val person: Person? = null,
    val workplacePerson: WorkplacePerson? = null,
    val fallbackName: String? = null
) {
    val displayName: String?
        get() = person?.name ?: workplacePerson?.name ?: fallbackName
}

/**
 * Binds Schema 2.0 `event.target` roles (`parent`, `spouse`, `bestFriend`, `friend`, `sibling`,
 * `boss`, `rival`, `child`) to concrete actors on [Character] for both narrative interpolation
 * (`{npcName}`) and relationship delta routing.
 */
object TargetRoleResolver {

    const val ROLE_PARENT = "parent"
    const val ROLE_SPOUSE = "spouse"
    const val ROLE_BEST_FRIEND = "bestFriend"
    const val ROLE_FRIEND = "friend"
    const val ROLE_SIBLING = "sibling"
    const val ROLE_BOSS = "boss"
    const val ROLE_RIVAL = "rival"
    const val ROLE_CHILD = "child"

    val VALID_TARGETS: Set<String> = setOf(
        ROLE_PARENT,
        ROLE_SPOUSE,
        ROLE_BEST_FRIEND,
        ROLE_FRIEND,
        ROLE_SIBLING,
        ROLE_BOSS,
        ROLE_RIVAL,
        ROLE_CHILD
    )

    /** Normalizes aliases (such as `best_friend` -> `bestFriend`) or returns `null` if unknown. */
    fun normalizeRole(raw: String?): String? {
        val cleaned = raw?.trim()?.lowercase() ?: return null
        return when (cleaned) {
            "parent" -> ROLE_PARENT
            "spouse", "partner" -> ROLE_SPOUSE
            "bestfriend", "best_friend" -> ROLE_BEST_FRIEND
            "friend" -> ROLE_FRIEND
            "sibling" -> ROLE_SIBLING
            "boss", "supervisor" -> ROLE_BOSS
            "rival", "enemy" -> ROLE_RIVAL
            "child" -> ROLE_CHILD
            else -> null
        }
    }

    /** Returns `true` when [rawTarget] is valid for Schema 2.0 `event.target`. */
    fun isValidTarget(rawTarget: String): Boolean {
        val trimmed = rawTarget.trim()
        return trimmed in VALID_TARGETS ||
            trimmed.equals("best_friend", ignoreCase = true)
    }

    /** Returns `true` if [character] currently has a concrete NPC/role matching [targetRole]. */
    fun hasTarget(character: Character, targetRole: String): Boolean {
        val role = normalizeRole(targetRole) ?: return false
        return resolveForRole(character, role) != null
    }

    /**
     * Resolves an explicit [event.target] first; when null, infers from legacy gate tags or
     * non-zero relationship effect fields so `{npcName}` and UI speaker portraits stay unified.
     */
    fun resolveForEvent(character: Character, event: LifeEvent): ResolvedEventTarget? {
        val explicit = normalizeRole(event.target)
        if (explicit != null) {
            return resolveForRole(character, explicit)
        }
        val inferredRole = inferLegacyRole(event) ?: return null
        return resolveForRole(character, inferredRole)
    }

    fun resolveForRole(character: Character, canonicalRole: String): ResolvedEventTarget? {
        val role = normalizeRole(canonicalRole) ?: return null
        return when (role) {
            ROLE_SPOUSE -> {
                val spouse = character.family.firstOrNull { it.relation == RelationType.SPOUSE }
                    ?: return null
                ResolvedEventTarget(role, person = spouse)
            }
            ROLE_PARENT -> {
                val parent = character.family.firstOrNull {
                    it.relation == RelationType.MOTHER || it.relation == RelationType.FATHER
                } ?: return null
                ResolvedEventTarget(role, person = parent)
            }
            ROLE_BEST_FRIEND -> {
                val best = character.family.firstOrNull { it.relation == RelationType.BEST_FRIEND }
                    ?: return null
                ResolvedEventTarget(role, person = best)
            }
            ROLE_FRIEND -> {
                val friend = character.family.firstOrNull {
                    it.relation == RelationType.BEST_FRIEND || it.relation == RelationType.FRIEND
                } ?: return null
                ResolvedEventTarget(role, person = friend)
            }
            ROLE_SIBLING -> {
                val sibling = character.family.firstOrNull { it.relation == RelationType.SIBLING }
                    ?: return null
                ResolvedEventTarget(role, person = sibling)
            }
            ROLE_CHILD -> {
                val child = character.family.firstOrNull { it.relation == RelationType.CHILD }
                    ?: return null
                ResolvedEventTarget(role, person = child)
            }
            ROLE_BOSS -> {
                val job = character.career.currentJob ?: return null
                val supervisor = character.career.workplaceRoster.firstOrNull { it.isSupervisor }
                val employerLabel = character.career.companyName?.takeIf { it.isNotBlank() } ?: job.title
                ResolvedEventTarget(
                    canonicalRole = role,
                    workplacePerson = supervisor,
                    fallbackName = supervisor?.name ?: "$employerLabel manager"
                )
            }
            ROLE_RIVAL -> {
                val enemyPerson = character.family.firstOrNull {
                    it.relation == RelationType.ENEMY || it.socialBond == SocialBondType.RECURRING_RIVAL
                }
                if (enemyPerson != null) {
                    return ResolvedEventTarget(role, person = enemyPerson)
                }
                val coworkerRival = character.career.workplaceRoster.firstOrNull { it.isRival }
                if (coworkerRival != null) {
                    return ResolvedEventTarget(role, workplacePerson = coworkerRival)
                }
                val feud = character.socialEcosystem.activeFeuds.firstOrNull()
                    ?: return null
                ResolvedEventTarget(role, fallbackName = feud.rivalFamilyName)
            }
            else -> null
        }
    }

    /** Returns the best display name for `{npcName}` on [event], falling back safely if missing. */
    fun resolveNpcName(character: Character, event: LifeEvent?): String {
        val targetName = if (event != null) resolveForEvent(character, event)?.displayName else null
        if (!targetName.isNullOrBlank()) return targetName
        return character.family.firstOrNull()?.name ?: "someone close"
    }

    private fun inferLegacyRole(event: LifeEvent): String? {
        val tags = event.tags
        return when {
            "requires_spouse" in tags || "requires_married" in tags || "relationship" in tags -> ROLE_SPOUSE
            "requires_child" in tags ||
                "requires_child_school_age" in tags ||
                "requires_child_toddler" in tags ||
                "requires_child_primary" in tags ||
                "requires_child_teen" in tags -> ROLE_CHILD
            "requires_parent" in tags || "family" in tags -> ROLE_PARENT
            "requires_best_friend" in tags -> ROLE_BEST_FRIEND
            "requires_friend" in tags -> ROLE_FRIEND
            "requires_enemy" in tags -> ROLE_RIVAL
            event.choices.any { it.siblingRelationshipEffect != 0 } -> ROLE_SIBLING
            event.choices.any { it.familyRelationshipEffect != 0 } -> ROLE_PARENT
            event.choices.any { it.spouseRelationshipEffect != 0 } -> ROLE_SPOUSE
            event.choices.any { it.childRelationshipEffect != 0 } -> ROLE_CHILD
            else -> null
        }
    }
}
