package com.bansify.computer.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Triggers [onRightClick] when a physical USB/Bluetooth mouse secondary button is pressed.
 * Intercepts at [PointerEventPass.Initial] and consumes Press, Move, and the matching Release
 * so downstream clickable / combinedClickable / drag handlers NEVER fire on a right-click.
 */
fun Modifier.onMouseRightClick(onRightClick: () -> Unit): Modifier = composed {
    val currentCallback by rememberUpdatedState(onRightClick)
    pointerInput(Unit) {
        awaitPointerEventScope {
            var trackingSecondary = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                    trackingSecondary = true
                    event.changes.forEach { it.consume() }
                    currentCallback()
                } else if (trackingSecondary) {
                    event.changes.forEach { it.consume() }
                    if (event.type == PointerEventType.Release || !event.buttons.isSecondaryPressed) {
                        trackingSecondary = false
                    }
                }
            }
        }
    }
}

/**
 * Triggers [onRightClick] with the exact pointer [Offset] in local coordinates for cursor-anchored context menus.
 * Intercepts at [PointerEventPass.Initial] and consumes the entire secondary-button sequence.
 */
fun Modifier.onMouseRightClickAt(onRightClick: (Offset) -> Unit): Modifier = composed {
    val currentCallback by rememberUpdatedState(onRightClick)
    pointerInput(Unit) {
        awaitPointerEventScope {
            var trackingSecondary = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                    trackingSecondary = true
                    val pos = event.changes.firstOrNull()?.position ?: Offset.Zero
                    event.changes.forEach { it.consume() }
                    currentCallback(pos)
                } else if (trackingSecondary) {
                    event.changes.forEach { it.consume() }
                    if (event.type == PointerEventType.Release || !event.buttons.isSecondaryPressed) {
                        trackingSecondary = false
                    }
                }
            }
        }
    }
}

/**
 * Applies crisp Windows 11-style subtle glass hover highlight when the mouse pointer moves over an element.
 */
fun Modifier.desktopHover(
    shape: Shape,
    hoverColor: Color = Color.White.copy(alpha = 0.10f)
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    this
        .hoverable(interactionSource)
        .background(if (isHovered) hoverColor else Color.Transparent, shape)
}

/**
 * Detects when the mouse pointer enters or moves inside a trigger zone (used for Auto-Hide Taskbar).
 */
@Composable
fun rememberHoverTrigger(onEnter: () -> Unit): Modifier {
    val currentOnEnter by rememberUpdatedState(onEnter)
    return Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Enter ||
                    event.type == PointerEventType.Move ||
                    event.type == PointerEventType.Press
                ) {
                    currentOnEnter()
                }
            }
        }
    }
}
