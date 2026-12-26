package com.boxremote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.boxremote.app.ui.theme.DovixColors
import com.boxremote.app.ui.theme.DovixStyle

/**
 * Lime background (#B6FF00) with a faint square grid matching the DOVIX brand look.
 */
@Composable
fun DovixGridBackground(
    modifier: Modifier = Modifier,
    gridSpacing: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DovixColors.Lime)
            .drawBehind {
                val step = gridSpacing.toPx()
                val stroke = 1.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(
                        color = DovixColors.GridLine,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = stroke,
                    )
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = DovixColors.GridLine,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = stroke,
                    )
                    y += step
                }
            },
        content = content,
    )
}

/**
 * Sharp-cornered neo-brutalist card with a solid 3dp black border and 5dp hard black offset shadow.
 */
@Composable
fun BrutalCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = DovixColors.White,
    borderColor: Color = DovixColors.Black,
    shadowColor: Color = DovixColors.Black,
    borderWidth: Dp = DovixStyle.BorderWidth,
    shadowOffset: Dp = DovixStyle.ShadowOffset,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                val px = shadowOffset.toPx()
                drawRect(
                    color = shadowColor,
                    topLeft = Offset(px, px),
                    size = size,
                )
            }
            .background(backgroundColor, RectangleShape)
            .border(borderWidth, borderColor, RectangleShape),
        content = content,
    )
}

/**
 * Sharp-cornered neo-brutalist button:
 *  - 3dp solid black border
 *  - 5dp hard black offset shadow (no blur)
 *  - On press, translates smoothly straight into its shadow + haptic feedback
 */
@Composable
fun BrutalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundColor: Color = DovixColors.White,
    borderColor: Color = DovixColors.Black,
    shadowColor: Color = DovixColors.Black,
    borderWidth: Dp = DovixStyle.BorderWidth,
    shadowOffset: Dp = DovixStyle.ShadowOffset,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                val px = shadowOffset.toPx()
                drawRect(
                    color = if (enabled) shadowColor else DovixColors.MutedInk,
                    topLeft = Offset(px, px),
                    size = size,
                )
            }
            .graphicsLayer {
                val shift = if (isPressed && enabled) shadowOffset.toPx() else 0f
                translationX = shift
                translationY = shift
            }
            .background(if (enabled) backgroundColor else DovixColors.White.copy(alpha = 0.65f), RectangleShape)
            .border(borderWidth, borderColor, RectangleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            )
            .sizeIn(minWidth = DovixStyle.MinTouchTarget, minHeight = DovixStyle.MinTouchTarget)
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content,
    )
}
