package com.boxremote.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boxremote.app.R
import com.boxremote.app.hid.ConnectionState
import com.boxremote.app.hid.HidOverallStatus
import com.boxremote.app.hid.HidUiState
import com.boxremote.app.ui.theme.ArchivoBlackFont
import com.boxremote.app.ui.theme.DovixColors
import com.boxremote.app.ui.theme.DovixStyle
import com.boxremote.app.ui.theme.SpaceGroteskFont

/**
 * Compact DOVIX white header bar (logo, title, subtitle) with 3dp solid black bottom border.
 */
@Composable
fun DovixHeaderBar(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DovixColors.White),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.dovix_logo_mark),
                contentDescription = "DOVIX logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DOVIX REMOTE",
                    fontFamily = ArchivoBlackFont,
                    fontSize = 18.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.4.sp,
                    color = DovixColors.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "DOVIX DIGITAL LABS",
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    letterSpacing = 2.4.sp,
                    color = DovixColors.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DovixStyle.BorderWidth)
                .background(DovixColors.Black),
        )
    }
}

/**
 * Black connection status card with lime text and Connect button.
 */
@Composable
fun ConnectionStatusCard(
    uiState: HidUiState,
    onConnectClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnecting = uiState.connectionState == ConnectionState.CONNECTING ||
        uiState.connectionState == ConnectionState.DISCONNECTING
    val isRegistering = uiState.overall is HidOverallStatus.Checking
    val isBusy = isConnecting || isRegistering

    val statusText = when {
        uiState.isConnected -> "CONNECTED: ${(uiState.connectedDeviceName ?: "TV BOX").uppercase()}"
        uiState.connectionState == ConnectionState.CONNECTING ->
            "CONNECTING: ${(uiState.connectedDeviceName ?: "TV BOX").uppercase()}"
        uiState.connectionState == ConnectionState.DISCONNECTING -> "DISCONNECTING…"
        uiState.overall is HidOverallStatus.Checking -> uiState.overall.message.uppercase()
        uiState.overall is HidOverallStatus.Failure -> uiState.overall.message.uppercase()
        uiState.isRegistered -> "HID READY — TAP CONNECT"
        else -> "DISCONNECTED — TAP CONNECT"
    }

    val statusIcon = when {
        uiState.isConnected -> Icons.Rounded.BluetoothConnected
        uiState.overall is HidOverallStatus.Failure -> Icons.Rounded.BluetoothDisabled
        else -> Icons.Rounded.Bluetooth
    }

    BrutalCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = DovixColors.Black,
        borderColor = DovixColors.Black,
        shadowColor = DovixColors.Black,
        borderWidth = DovixStyle.BorderWidth,
        shadowOffset = DovixStyle.ShadowOffset,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = DovixColors.Lime,
                    )
                } else {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = DovixColors.Lime,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusText,
                        fontFamily = ArchivoBlackFont,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = DovixColors.Lime,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!uiState.isConnected && uiState.lastDeviceName != null && uiState.overall !is HidOverallStatus.Failure) {
                        Text(
                            text = "LAST: ${uiState.lastDeviceName}",
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            color = DovixColors.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            BrutalButton(
                onClick = onConnectClick,
                backgroundColor = if (uiState.isConnected) DovixColors.White else DovixColors.Lime,
                borderColor = DovixColors.Lime,
                shadowColor = DovixColors.White,
                borderWidth = 2.dp,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (uiState.isConnected) "BOX" else "CONNECT",
                    fontFamily = ArchivoBlackFont,
                    fontSize = 12.sp,
                    color = DovixColors.Black,
                    maxLines = 1,
                )
            }
        }
    }
}
