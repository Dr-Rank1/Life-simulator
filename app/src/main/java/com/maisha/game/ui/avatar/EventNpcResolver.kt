// app/src/main/java/com/maisha/game/ui/avatar/EventNpcResolver.kt
package com.maisha.game.ui.avatar

import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.domain.TargetRoleResolver
import kotlin.math.abs

/** Speaker candidate resolved for StoryScene portraits and relation badges. */
data class ResolvedNpcSpeaker(
    val config: AvatarConfig,
    val age: Int,
    val expression: Expression,
    val name: String,
    val canonicalRole: String,
    val person: Person? = null,
    val relation: RelationType? = null,
    val relationshipLevel: Int = 50,
    val seed: String
)

object EventNpcResolver {

    fun resolveNpc(character: Character, event: LifeEvent): Person? =
        TargetRoleResolver.resolveForEvent(character, event)?.person

    fun resolveSpeakerTarget(character: Character, event: LifeEvent): ResolvedNpcSpeaker? {
        val target = TargetRoleResolver.resolveForEvent(character, event) ?: return null
        target.person?.let { npc ->
            return ResolvedNpcSpeaker(
                config = npc.avatarConfig,
                age = npc.age,
                expression = ExpressionResolver.resolvePersonExpression(npc),
                name = npc.name,
                canonicalRole = target.canonicalRole,
                person = npc,
                relation = npc.relation,
                relationshipLevel = npc.relationshipLevel,
                seed = npc.id
            )
        }
        target.workplacePerson?.let { worker ->
            val approxAge = (character.age + if (worker.isSupervisor) 10 else 2).coerceIn(22, 68)
            val expr = when {
                worker.relationshipLevel >= 70 -> Expression.HAPPY
                worker.relationshipLevel <= 30 -> Expression.SAD
                else -> Expression.NEUTRAL
            }
            return ResolvedNpcSpeaker(
                config = worker.avatarConfig,
                age = approxAge,
                expression = expr,
                name = worker.name,
                canonicalRole = target.canonicalRole,
                relation = null,
                relationshipLevel = worker.relationshipLevel,
                seed = worker.id
            )
        }
        val displayName = target.displayName ?: return null
        val pseudoSeed = abs(displayName.hashCode())
        val fallbackConfig = character.avatarConfig.copy(
            skinTone = (character.avatarConfig.skinTone + 2 + pseudoSeed % 3) % AvatarConfig.SKIN_TONE_COUNT,
            hairStyle = (pseudoSeed / 3) % 6,
            hairColor = (pseudoSeed / 7) % 5
        )
        return ResolvedNpcSpeaker(
            config = fallbackConfig,
            age = (character.age + 8).coerceIn(22, 70),
            expression = Expression.NEUTRAL,
            name = displayName,
            canonicalRole = target.canonicalRole,
            relation = null,
            relationshipLevel = if (target.canonicalRole == TargetRoleResolver.ROLE_BOSS) {
                character.career.bossRelationship
            } else {
                30
            },
            seed = "${target.canonicalRole}-$displayName"
        )
    }
}
