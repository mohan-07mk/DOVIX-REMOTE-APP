package com.boxremote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.boxremote.app.hid.HidController
import com.boxremote.app.hid.HidDescriptor
import com.boxremote.app.ui.theme.ArchivoBlackFont
import com.boxremote.app.ui.theme.DovixColors

@Composable
fun NumberPadDialog(
    hidController: HidController,
    onDismiss: () -> Unit,
) {
    fun sendDigit(digit: Char) {
        val stroke = HidDescriptor.charToHidKeyStroke(digit) ?: return
        hidController.sendKeyboardTap("Digit $digit", stroke.keyCode, stroke.modifier)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            backgroundColor = DovixColors.Lime,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "NUMBER PAD",
                        fontFamily = ArchivoBlackFont,
                        fontSize = 18.sp,
                        color = DovixColors.Black,
                    )
                    BrutalButton(
                        onClick = onDismiss,
                        backgroundColor = DovixColors.Black,
                        shadowOffset = 3.dp,
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close number pad",
                            tint = DovixColors.Lime,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Rows 1-3, 4-6, 7-9
                val digitRows = listOf(
                    listOf('1', '2', '3'),
                    listOf('4', '5', '6'),
                    listOf('7', '8', '9'),
                )
                digitRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { digit ->
                            BrutalButton(
                                onClick = { sendDigit(digit) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                backgroundColor = DovixColors.White,
                            ) {
                                Text(
                                    text = digit.toString(),
                                    fontFamily = ArchivoBlackFont,
                                    fontSize = 24.sp,
                                    color = DovixColors.Black,
                                )
                            }
                        }
                    }
                }

                // Bottom row: DEL, 0, OK (lime)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BrutalButton(
                        onClick = {
                            hidController.sendKeyboardTap("Delete", HidDescriptor.KEY_BACKSPACE)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        backgroundColor = DovixColors.Black,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Delete",
                                tint = DovixColors.Lime,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "DEL",
                                fontFamily = ArchivoBlackFont,
                                fontSize = 14.sp,
                                color = DovixColors.Lime,
                            )
                        }
                    }

                    BrutalButton(
                        onClick = { sendDigit('0') },
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        backgroundColor = DovixColors.White,
                    ) {
                        Text(
                            text = "0",
                            fontFamily = ArchivoBlackFont,
                            fontSize = 24.sp,
                            color = DovixColors.Black,
                        )
                    }

                    BrutalButton(
                        onClick = {
                            hidController.sendKeyboardTap("OK (Enter)", HidDescriptor.KEY_ENTER)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        backgroundColor = DovixColors.Lime,
                    ) {
                        Text(
                            text = "OK",
                            fontFamily = ArchivoBlackFont,
                            fontSize = 20.sp,
                            color = DovixColors.Black,
                        )
                    }
                }
            }
        }
    }
}
