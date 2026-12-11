package com.maisha.game.ui.kit

import androidx.compose.foundation.focusable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Wires hardware-keyboard, D-pad, and Android Switch Access focusability + activation
 * for custom gesture-driven tactile surfaces ([LedgeCard], [LedgeButton], [CenterAgeUpTrigger]).
 */
internal fun Modifier.kitSwitchFocusTarget(
    enabled: Boolean,
    onFocusedChanged: (Boolean) -> Unit,
    onActivate: () -> Unit
): Modifier {
    if (!enabled) {
        return this.focusable(enabled = false)
    }
    return this
        .onFocusChanged { onFocusedChanged(it.isFocused) }
        .onKeyEvent { event ->
            if (event.type == KeyEventType.KeyUp &&
                (event.key == Key.Enter ||
                    event.key == Key.NumPadEnter ||
                    event.key == Key.DirectionCenter ||
                    event.key == Key.Spacebar)
            ) {
                onActivate()
                true
            } else {
                false
            }
        }
        .focusable(enabled = true)
}
