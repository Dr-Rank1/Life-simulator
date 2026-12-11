// app/src/main/java/com/maisha/game/data/model/LifeEvent.kt
package com.maisha.game.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A narrative event offered to the player (loaded from JSON or built by system engines).
 */
@Immutable
@Serializable
data class LifeEvent(
    val id: String,
    val minAge: Int,
    val maxAge: Int,
    val text: String,
    val choices: List<EventChoice>,
    val weight: Int = 1,
    val tags: List<String> = emptyList(),
    val restrictedToCountry: String? = null,
    /** Optional NPC role binding (`parent`, `spouse`, `bestFriend`, `friend`, `sibling`, `boss`, `rival`, `child`). */
    val target: String? = null,
    /** Optional prerequisite event ID (in addition to `requires_event_<id>` tags). */
    @SerialName("requires_event")
    val requiresEvent: String? = null
)

@Serializable
data class LifeEventList(
    val events: List<LifeEvent>
)
