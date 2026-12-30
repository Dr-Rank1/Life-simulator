// app/src/main/java/com/maisha/game/ui/main/EventDialog.kt
package com.maisha.game.ui.main

import androidx.compose.runtime.Composable
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.ui.components.EventDialogStyled

@Composable
fun EventDialog(
    event: LifeEvent,
    character: Character,
    expression: Expression = Expression.NEUTRAL,
    eventQueueIndex: Int = 1,
    eventQueueTotal: Int = 1,
    lockedChoiceRequirements: Map<Int, String> = emptyMap(),
    triggeredEventIds: Set<String> = emptySet(),
    showFirstEventCoachMark: Boolean = false,
    onDismissFirstEventCoachMark: () -> Unit = {},
    onSkipGuidedTour: () -> Unit = {},
    outcomeRerollNonce: Int = 0,
    canRerollOutcome: Boolean = false,
    onRequestOutcomeReroll: (() -> Unit)? = null,
    outcomeRerollMessage: String? = null,
    playerFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    instantResolve: Boolean = false,
    previousOutcome: com.maisha.game.ui.components.OutcomeNotice? = null,
    onPreviousOutcomeDismissed: (Long) -> Unit = {},
    onChoiceSelected: (EventChoice) -> Unit
) {
    EventDialogStyled(
        instantResolve = instantResolve,
        previousOutcome = previousOutcome,
        onPreviousOutcomeDismissed = onPreviousOutcomeDismissed,
        event = event,
        character = character,
        playerAvatarConfig = character.avatarConfig,
        playerAge = character.age,
        playerExpression = expression,
        eventQueueIndex = eventQueueIndex,
        eventQueueTotal = eventQueueTotal,
        lockedChoiceRequirements = lockedChoiceRequirements,
        triggeredEventIds = triggeredEventIds,
        showFirstEventCoachMark = showFirstEventCoachMark,
        onDismissFirstEventCoachMark = onDismissFirstEventCoachMark,
        onSkipGuidedTour = onSkipGuidedTour,
        outcomeRerollNonce = outcomeRerollNonce,
        canRerollOutcome = canRerollOutcome,
        onRequestOutcomeReroll = onRequestOutcomeReroll,
        outcomeRerollMessage = outcomeRerollMessage,
        playerFrameId = playerFrameId,
        onChoiceSelected = onChoiceSelected
    )
}
