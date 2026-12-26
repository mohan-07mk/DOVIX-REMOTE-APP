package com.boxremote.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boxremote.app.hid.BondedDeviceItem
import com.boxremote.app.hid.ConnectionState
import com.boxremote.app.hid.HidOverallStatus
import com.boxremote.app.hid.HidUiState
import com.boxremote.app.hid.StageResult
import com.boxremote.app.hid.StageStatus
import com.boxremote.app.ui.theme.ArchivoBlackFont
import com.boxremote.app.ui.theme.DovixColors
import com.boxremote.app.ui.theme.DovixStyle
import com.boxremote.app.ui.theme.SpaceGroteskFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectSheet(
    uiState: HidUiState,
    onDismiss: () -> Unit,
    onMakeDiscoverable: () -> Unit,
    onRefreshDevices: () -> Unit,
    onRetryRegistration: () -> Unit,
    onConnectDevice: (String) -> Unit,
    onDisconnect: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDiagnostics by rememberSaveable(uiState.overall is HidOverallStatus.Failure) {
        mutableStateOf(uiState.overall is HidOverallStatus.Failure || !uiState.isRegistered)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RectangleShape,
        containerColor = DovixColors.White,
        contentColor = DovixColors.Black,
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DovixStyle.BorderWidth)
                        .background(DovixColors.Black),
                )
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(44.dp)
                        .height(5.dp)
                        .background(DovixColors.Black),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONNECT TO BOX",
                        fontFamily = ArchivoBlackFont,
                        fontSize = 18.sp,
                        color = DovixColors.Black,
                    )
                    Text(
                        text = "Pair once, then tap your TV box below.",
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = DovixColors.MutedInk,
                    )
                }

                BrutalButton(
                    onClick = onRefreshDevices,
                    backgroundColor = DovixColors.White,
                    shadowOffset = 3.dp,
                    contentPadding = PaddingValues(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh paired devices",
                        tint = DovixColors.Black,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Make discoverable button
            BrutalButton(
                onClick = onMakeDiscoverable,
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = if (uiState.isDiscoverableActive) DovixColors.Black else DovixColors.Lime,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                        contentDescription = null,
                        tint = if (uiState.isDiscoverableActive) DovixColors.Lime else DovixColors.Black,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isDiscoverableActive) {
                            "DISCOVERABLE ACTIVE (120S)"
                        } else {
                            "MAKE PHONE DISCOVERABLE"
                        },
                        fontFamily = ArchivoBlackFont,
                        fontSize = 13.sp,
                        color = if (uiState.isDiscoverableActive) DovixColors.Lime else DovixColors.Black,
                    )
                }
            }

            // Failure / Developer Options warning card
            if (uiState.overall is HidOverallStatus.Failure) {
                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = DovixColors.Black,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = uiState.overall.message,
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = DovixColors.Lime,
                        )
                        BrutalButton(
                            onClick = onRetryRegistration,
                            backgroundColor = DovixColors.Lime,
                            borderColor = DovixColors.Lime,
                            shadowColor = DovixColors.White,
                            borderWidth = 2.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "RETRY HID REGISTRATION",
                                fontFamily = ArchivoBlackFont,
                                fontSize = 11.sp,
                                color = DovixColors.Black,
                            )
                        }
                    }
                }
            }

            // Paired devices heading
            Text(
                text = "PAIRED DEVICES",
                fontFamily = ArchivoBlackFont,
                fontSize = 13.sp,
                letterSpacing = 0.8.sp,
                color = DovixColors.Black,
                modifier = Modifier.padding(top = 2.dp),
            )

            if (uiState.bondedDevices.isEmpty()) {
                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = DovixColors.White,
                ) {
                    Text(
                        text = "No paired devices yet. Tap \"MAKE PHONE DISCOVERABLE\", pair from your Airtel Xstream box Bluetooth settings, then tap Refresh.",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 13.sp,
                        color = DovixColors.Black,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.bondedDevices.forEach { device ->
                        BondedDeviceRow(
                            device = device,
                            onConnect = { onConnectDevice(device.address) },
                            onDisconnect = onDisconnect,
                        )
                    }
                }
            }

            // Collapsible HID Registration Details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DovixColors.White)
                    .border(DovixStyle.BorderWidth, DovixColors.Black, RectangleShape)
                    .clickable { showDiagnostics = !showDiagnostics }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "HID DIAGNOSTICS",
                        fontFamily = ArchivoBlackFont,
                        fontSize = 12.sp,
                        color = DovixColors.Black,
                    )
                    Icon(
                        imageVector = if (showDiagnostics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = DovixColors.Black,
                        modifier = Modifier.size(20.dp),
                    )
                }

                AnimatedVisibility(visible = showDiagnostics) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(DovixColors.Black),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        uiState.stages.forEach { stage ->
                            DiagnosticStageRow(stage)
                        }
                        Text(
                            text = "ID 1 Keyboard • ID 2 Mouse • ID 3 Consumer • tag: BoxRemoteHID",
                            fontFamily = SpaceGroteskFont,
                            fontSize = 10.sp,
                            color = DovixColors.MutedInk,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BondedDeviceRow(
    device: BondedDeviceItem,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val isConnected = device.connectionState == ConnectionState.CONNECTED
    val isConnecting = device.connectionState == ConnectionState.CONNECTING

    BrutalCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = if (isConnected) DovixColors.Black else DovixColors.White,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(if (isConnected) DovixColors.Lime else DovixColors.Black),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = if (isConnected) DovixColors.Black else DovixColors.Lime,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = device.name.uppercase(),
                        fontFamily = ArchivoBlackFont,
                        fontSize = 12.sp,
                        color = if (isConnected) DovixColors.Lime else DovixColors.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (device.isLastUsed) {
                        Box(
                            modifier = Modifier
                                .background(if (isConnected) DovixColors.Lime else DovixColors.Black)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "LAST",
                                fontFamily = ArchivoBlackFont,
                                fontSize = 9.sp,
                                color = if (isConnected) DovixColors.Black else DovixColors.Lime,
                            )
                        }
                    }
                }
                Text(
                    text = device.address,
                    fontFamily = SpaceGroteskFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = if (isConnected) DovixColors.White else DovixColors.MutedInk,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            when {
                isConnected -> {
                    BrutalButton(
                        onClick = onDisconnect,
                        backgroundColor = DovixColors.Lime,
                        borderColor = DovixColors.Lime,
                        shadowColor = DovixColors.White,
                        borderWidth = 2.dp,
                        shadowOffset = 3.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "DROP",
                            fontFamily = ArchivoBlackFont,
                            fontSize = 11.sp,
                            color = DovixColors.Black,
                        )
                    }
                }
                isConnecting -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = DovixColors.Black,
                    )
                }
                else -> {
                    BrutalButton(
                        onClick = onConnect,
                        backgroundColor = DovixColors.Lime,
                        shadowOffset = 3.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "LINK",
                            fontFamily = ArchivoBlackFont,
                            fontSize = 11.sp,
                            color = DovixColors.Black,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticStageRow(result: StageResult) {
    val badgeBg = when (result.status) {
        StageStatus.SUCCESS -> DovixColors.Lime
        StageStatus.FAILURE, StageStatus.TIMEOUT -> DovixColors.Black
        StageStatus.RUNNING -> DovixColors.Black
        StageStatus.PENDING -> DovixColors.White
    }
    val badgeFg = when (result.status) {
        StageStatus.SUCCESS -> DovixColors.Black
        StageStatus.FAILURE, StageStatus.TIMEOUT -> DovixColors.Lime
        StageStatus.RUNNING -> DovixColors.Lime
        StageStatus.PENDING -> DovixColors.Black
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(badgeBg)
                .border(1.5.dp, DovixColors.Black),
            contentAlignment = Alignment.Center,
        ) {
            when (result.status) {
                StageStatus.SUCCESS -> Icon(
                    Icons.Rounded.Check,
                    null,
                    tint = badgeFg,
                    modifier = Modifier.size(12.dp),
                )
                StageStatus.FAILURE -> Icon(
                    Icons.Rounded.Close,
                    null,
                    tint = badgeFg,
                    modifier = Modifier.size(12.dp),
                )
                StageStatus.TIMEOUT -> Icon(
                    Icons.Rounded.Schedule,
                    null,
                    tint = badgeFg,
                    modifier = Modifier.size(11.dp),
                )
                StageStatus.RUNNING -> CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.6.dp,
                    color = badgeFg,
                )
                StageStatus.PENDING -> Unit
            }
        }

        Text(
            text = result.stage.label,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = DovixColors.Black,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = result.detail,
            fontFamily = SpaceGroteskFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = DovixColors.MutedInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
