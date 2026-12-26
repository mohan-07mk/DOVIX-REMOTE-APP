package com.boxremote.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boxremote.app.hid.HidController
import com.boxremote.app.hid.HidDescriptor
import com.boxremote.app.ui.components.BrutalButton
import com.boxremote.app.ui.components.BrutalCard
import com.boxremote.app.ui.theme.ArchivoBlackFont
import com.boxremote.app.ui.theme.DovixColors
import com.boxremote.app.ui.theme.DovixStyle
import com.boxremote.app.ui.theme.SpaceGroteskFont
import kotlin.math.hypot
import kotlin.math.truncate

/**
 * Merged Mouse & Keyboard tab.
 * Non-scrolling layout with `imePadding()` + weighted touchpad guarantees BOTH
 * the text field and touchpad + scroll strip stay visible when the phone keyboard opens.
 */
@Composable
fun MouseKeyboardScreen(
    hidController: HidController,
    isConnected: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var text by remember { mutableStateOf("") }
    var activePointers by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var isStripScrolling by remember { mutableStateOf(false) }
    var hintText by remember {
        mutableStateOf("DRAG: MOVE • TAP: CLICK • 2-FINGER / STRIP: SCROLL")
    }
    val unsupportedChars = remember(text) { HidDescriptor.findUnsupportedChars(text) }

    fun sendTypedText() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val result = hidController.sendText(text)
        hintText = result.message.uppercase()
        if (result.queued) {
            text = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Row 1: White neo-brutalist text field + Lime SEND button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrutalCard(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                backgroundColor = DovixColors.White,
                shadowOffset = 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (text.isEmpty()) {
                            Text(
                                text = "Type text for TV…",
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = DovixColors.MutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = DovixColors.Black,
                            ),
                            cursorBrush = SolidColor(DovixColors.Black),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Send,
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = { sendTypedText() },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (text.isNotEmpty()) {
                        IconButton(
                            onClick = { text = "" },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear",
                                tint = DovixColors.Black,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            BrutalButton(
                onClick = ::sendTypedText,
                modifier = Modifier.height(54.dp),
                backgroundColor = DovixColors.Lime,
                shadowOffset = 4.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "SEND",
                    fontFamily = ArchivoBlackFont,
                    fontSize = 14.sp,
                    color = DovixColors.Black,
                )
            }
        }

        // Unsupported characters warning (compact, appears only when needed)
        if (unsupportedChars.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DovixColors.Black)
                    .border(2.dp, DovixColors.Black)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = DovixColors.Lime,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "SKIPPED: ${unsupportedChars.joinToString(" ")}",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = DovixColors.Lime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Row 2: Compact Backspace & Enter keys
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrutalButton(
                onClick = {
                    val ok = hidController.sendKeyboardTap("Backspace", HidDescriptor.KEY_BACKSPACE)
                    hintText = if (ok) "SENT: BACKSPACE" else "NOT CONNECTED — TAP CONNECT"
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                backgroundColor = DovixColors.White,
                shadowOffset = 4.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        tint = DovixColors.Black,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BACKSPACE",
                        fontFamily = ArchivoBlackFont,
                        fontSize = 12.sp,
                        color = DovixColors.Black,
                        maxLines = 1,
                    )
                }
            }

            BrutalButton(
                onClick = {
                    val ok = hidController.sendKeyboardTap("Enter", HidDescriptor.KEY_ENTER)
                    hintText = if (ok) "SENT: ENTER" else "NOT CONNECTED — TAP CONNECT"
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                backgroundColor = DovixColors.White,
                shadowOffset = 4.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = "Enter",
                        tint = DovixColors.Black,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ENTER",
                        fontFamily = ArchivoBlackFont,
                        fontSize = 12.sp,
                        color = DovixColors.Black,
                        maxLines = 1,
                    )
                }
            }
        }

        // Row 3: Large White Touchpad + Black Vertical Scroll Strip (lime arrows)
        // Always takes remaining vertical space so it stays visible even with keyboard open!
        BrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 120.dp),
            backgroundColor = DovixColors.White,
            shadowOffset = DovixStyle.ShadowOffset,
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Touchpad surface
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(hidController) {
                            val touchSlop = viewConfiguration.touchSlop
                            val cursorSensitivity = 1.45f
                            val scrollPxPerTick = 22f

                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val downTime = firstDown.uptimeMillis
                                val startPos = firstDown.position

                                var maxPointerCount = 1
                                var movedBeyondSlop = false
                                var moveAccumX = 0f
                                var moveAccumY = 0f
                                var scrollAccumY = 0f

                                activePointers = listOf(startPos)

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break

                                    activePointers = pressed.map { it.position }

                                    if (pressed.size >= 2) {
                                        maxPointerCount = maxOf(maxPointerCount, pressed.size)
                                        val p1 = pressed[0]
                                        val p2 = pressed[1]
                                        val avgDy = ((p1.position.y - p1.previousPosition.y) +
                                            (p2.position.y - p2.previousPosition.y)) / 2f

                                        scrollAccumY += avgDy
                                        val ticks = truncate(scrollAccumY / scrollPxPerTick).toInt()
                                        if (ticks != 0) {
                                            scrollAccumY -= ticks * scrollPxPerTick
                                            hidController.sendMouseScroll(ticks)
                                            hintText = if (ticks > 0) "SCROLL UP" else "SCROLL DOWN"
                                        }
                                        pressed.forEach { it.consume() }
                                    } else if (pressed.size == 1 && maxPointerCount == 1) {
                                        val p = pressed[0]
                                        if (!movedBeyondSlop) {
                                            val dist = hypot(
                                                p.position.x - startPos.x,
                                                p.position.y - startPos.y,
                                            )
                                            if (dist > touchSlop) {
                                                movedBeyondSlop = true
                                            }
                                        }

                                        if (movedBeyondSlop) {
                                            moveAccumX += (p.position.x - p.previousPosition.x) * cursorSensitivity
                                            moveAccumY += (p.position.y - p.previousPosition.y) * cursorSensitivity
                                            val dx = truncate(moveAccumX).toInt()
                                            val dy = truncate(moveAccumY).toInt()
                                            if (dx != 0 || dy != 0) {
                                                moveAccumX -= dx
                                                moveAccumY -= dy
                                                hidController.sendMouseMove(dx, dy)
                                                hintText = "MOVING CURSOR"
                                            }
                                            p.consume()
                                        }
                                    }
                                }

                                val elapsed = eventTimeOrNow(firstDown.uptimeMillis) - downTime
                                activePointers = emptyList()

                                // Single-finger tap = Left Click
                                if (maxPointerCount == 1 && !movedBeyondSlop && elapsed <= 350L) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val ok = hidController.sendMouseClick(
                                        "Left Click",
                                        HidDescriptor.MOUSE_BUTTON_LEFT,
                                    )
                                    hintText = if (ok) "TAP → LEFT CLICK" else "NOT CONNECTED — TAP CONNECT"
                                }
                            }
                        },
                ) {
                    // Subtle square grid + bold neo-brutalist touch square indicator
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 28.dp.toPx()
                        val stroke = 1.dp.toPx()
                        var x = step
                        while (x < size.width) {
                            drawLine(
                                color = DovixColors.Black.copy(alpha = 0.06f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = stroke,
                            )
                            x += step
                        }
                        var y = step
                        while (y < size.height) {
                            drawLine(
                                color = DovixColors.Black.copy(alpha = 0.06f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = stroke,
                            )
                            y += step
                        }

                        activePointers.forEach { pt ->
                            val outer = 38.dp.toPx()
                            val inner = 16.dp.toPx()
                            drawRect(
                                color = DovixColors.Lime,
                                topLeft = Offset(pt.x - outer / 2f, pt.y - outer / 2f),
                                size = androidx.compose.ui.geometry.Size(outer, outer),
                            )
                            drawRect(
                                color = DovixColors.Black,
                                topLeft = Offset(pt.x - inner / 2f, pt.y - inner / 2f),
                                size = androidx.compose.ui.geometry.Size(inner, inner),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "TOUCHPAD",
                            fontFamily = ArchivoBlackFont,
                            fontSize = 16.sp,
                            letterSpacing = 1.6.sp,
                            color = DovixColors.Black.copy(alpha = 0.25f),
                        )
                        Box(
                            modifier = Modifier
                                .background(DovixColors.Black)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (!isConnected) "NOT CONNECTED — TAP CONNECT" else hintText,
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = DovixColors.Lime,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Vertical black divider between touchpad and scroll strip
                Box(
                    modifier = Modifier
                        .width(DovixStyle.BorderWidth)
                        .fillMaxHeight()
                        .background(DovixColors.Black),
                )

                // Black vertical scroll strip with lime arrows (min width 52dp >= 48dp)
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .fillMaxHeight()
                        .background(if (isStripScrolling) DovixColors.MutedInk else DovixColors.Black)
                        .pointerInput(hidController) {
                            val scrollPxPerTick = 18f
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                isStripScrolling = true
                                var scrollAccum = 0f
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break
                                    val p = pressed[0]
                                    val dy = p.position.y - p.previousPosition.y
                                    scrollAccum += dy
                                    val ticks = truncate(scrollAccum / scrollPxPerTick).toInt()
                                    if (ticks != 0) {
                                        scrollAccum -= ticks * scrollPxPerTick
                                        hidController.sendMouseScroll(ticks)
                                        hintText = if (ticks > 0) "SCROLL UP" else "SCROLL DOWN"
                                    }
                                    p.consume()
                                }
                                isStripScrolling = false
                            }
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Scroll up",
                            tint = DovixColors.Lime,
                            modifier = Modifier.size(26.dp),
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            repeat(5) {
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(3.dp)
                                        .background(DovixColors.Lime.copy(alpha = if (isStripScrolling) 1f else 0.7f)),
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Scroll down",
                            tint = DovixColors.Lime,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun eventTimeOrNow(fallback: Long): Long {
    val now = SystemClock.uptimeMillis()
    return if (now >= fallback) now else fallback
}
