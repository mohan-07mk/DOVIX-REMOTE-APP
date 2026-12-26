package com.boxremote.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boxremote.app.hid.HidController
import com.boxremote.app.hid.HidDescriptor
import com.boxremote.app.ui.components.BrutalButton
import com.boxremote.app.ui.components.BrutalCard
import com.boxremote.app.ui.components.NumberPadDialog
import com.boxremote.app.ui.theme.ArchivoBlackFont
import com.boxremote.app.ui.theme.DovixColors
import com.boxremote.app.ui.theme.SpaceGroteskFont

@Composable
fun RemoteScreen(
    hidController: HidController,
    statusMessage: String,
    modifier: Modifier = Modifier,
) {
    var showNumberPad by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Row 1: Power (black + lime icon) | Mute | 123 (number pad)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BrutalButton(
                onClick = { hidController.sendConsumerTap("Power", HidDescriptor.CONSUMER_POWER) },
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                backgroundColor = DovixColors.Black,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Power",
                        tint = DovixColors.Lime,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "POWER",
                        fontFamily = ArchivoBlackFont,
                        fontSize = 10.sp,
                        color = DovixColors.Lime,
                    )
                }
            }

            SmallStackButton(
                label = "MUTE",
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                onClick = { hidController.sendConsumerTap("Mute", HidDescriptor.CONSUMER_MUTE) },
            )

            SmallStackButton(
                label = "123",
                icon = Icons.Rounded.Dialpad,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                onClick = { showNumberPad = true },
            )
        }

        // Cross D-pad: square neo-brutalist buttons with lime OK in center
        DPadCross(
            onUp = { hidController.sendKeyboardTap("Up", HidDescriptor.KEY_UP) },
            onDown = { hidController.sendKeyboardTap("Down", HidDescriptor.KEY_DOWN) },
            onLeft = { hidController.sendKeyboardTap("Left", HidDescriptor.KEY_LEFT) },
            onRight = { hidController.sendKeyboardTap("Right", HidDescriptor.KEY_RIGHT) },
            onOk = { hidController.sendKeyboardTap("OK (Enter)", HidDescriptor.KEY_ENTER) },
        )

        // Row 3: Back | Home | Menu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmallStackButton(
                label = "BACK",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                onClick = { hidController.sendConsumerTap("Back", HidDescriptor.CONSUMER_BACK) },
            )
            SmallStackButton(
                label = "HOME",
                icon = Icons.Rounded.Home,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                onClick = { hidController.sendConsumerTap("Home", HidDescriptor.CONSUMER_HOME) },
            )
            SmallStackButton(
                label = "MENU",
                icon = Icons.Rounded.Menu,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                onClick = { hidController.sendConsumerTap("Menu", HidDescriptor.CONSUMER_MENU) },
            )
        }

        // Row 4: Vol - / Vol +
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WideActionButton(
                label = "VOL −",
                icon = Icons.AutoMirrored.Rounded.VolumeDown,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                onClick = {
                    hidController.sendConsumerTap("Volume Down", HidDescriptor.CONSUMER_VOLUME_DOWN)
                },
            )
            WideActionButton(
                label = "VOL +",
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                onClick = {
                    hidController.sendConsumerTap("Volume Up", HidDescriptor.CONSUMER_VOLUME_UP)
                },
            )
        }

        // Row 5: CH - / CH + (consumer control 0x009D / 0x009C)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WideActionButton(
                label = "CH −",
                icon = Icons.Rounded.KeyboardArrowDown,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                onClick = {
                    hidController.sendConsumerTap("CH−", HidDescriptor.CONSUMER_CHANNEL_DOWN)
                },
            )
            WideActionButton(
                label = "CH +",
                icon = Icons.Rounded.KeyboardArrowUp,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                onClick = {
                    hidController.sendConsumerTap("CH+", HidDescriptor.CONSUMER_CHANNEL_UP)
                },
            )
        }

        // Compact last-action status bar
        BrutalCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = DovixColors.White,
            shadowOffset = 3.dp,
        ) {
            Text(
                text = statusMessage.uppercase(),
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = DovixColors.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }

    if (showNumberPad) {
        NumberPadDialog(
            hidController = hidController,
            onDismiss = { showNumberPad = false },
        )
    }
}

@Composable
private fun DPadCross(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit,
) {
    val cellSize = 72.dp
    val gap = 8.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
        modifier = Modifier.padding(vertical = 2.dp),
    ) {
        // Top: Up
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            Spacer(modifier = Modifier.size(cellSize))
            BrutalButton(
                onClick = onUp,
                modifier = Modifier.size(cellSize),
                backgroundColor = DovixColors.White,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Up",
                    tint = DovixColors.Black,
                    modifier = Modifier.size(38.dp),
                )
            }
            Spacer(modifier = Modifier.size(cellSize))
        }

        // Middle: Left | OK (Lime) | Right
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            BrutalButton(
                onClick = onLeft,
                modifier = Modifier.size(cellSize),
                backgroundColor = DovixColors.White,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = "Left",
                    tint = DovixColors.Black,
                    modifier = Modifier.size(38.dp),
                )
            }

            BrutalButton(
                onClick = onOk,
                modifier = Modifier.size(cellSize),
                backgroundColor = DovixColors.Lime,
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = "OK",
                    fontFamily = ArchivoBlackFont,
                    fontSize = 20.sp,
                    color = DovixColors.Black,
                )
            }

            BrutalButton(
                onClick = onRight,
                modifier = Modifier.size(cellSize),
                backgroundColor = DovixColors.White,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowRight,
                    contentDescription = "Right",
                    tint = DovixColors.Black,
                    modifier = Modifier.size(38.dp),
                )
            }
        }

        // Bottom: Down
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            Spacer(modifier = Modifier.size(cellSize))
            BrutalButton(
                onClick = onDown,
                modifier = Modifier.size(cellSize),
                backgroundColor = DovixColors.White,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Down",
                    tint = DovixColors.Black,
                    modifier = Modifier.size(38.dp),
                )
            }
            Spacer(modifier = Modifier.size(cellSize))
        }
    }
}

@Composable
private fun SmallStackButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    backgroundColor: Color = DovixColors.White,
    contentColor: Color = DovixColors.Black,
    onClick: () -> Unit,
) {
    BrutalButton(
        onClick = onClick,
        modifier = modifier,
        backgroundColor = backgroundColor,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(21.dp),
            )
            Text(
                text = label,
                fontFamily = ArchivoBlackFont,
                fontSize = 11.sp,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WideActionButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    BrutalButton(
        onClick = onClick,
        modifier = modifier,
        backgroundColor = DovixColors.White,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = DovixColors.Black,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = ArchivoBlackFont,
                fontSize = 15.sp,
                color = DovixColors.Black,
                maxLines = 1,
            )
        }
    }
}
