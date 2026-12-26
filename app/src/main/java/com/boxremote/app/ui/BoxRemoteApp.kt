package com.boxremote.app.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boxremote.app.hid.HidController
import com.boxremote.app.ui.components.ConnectSheet
import com.boxremote.app.ui.components.ConnectionStatusCard
import com.boxremote.app.ui.components.DovixGridBackground
import com.boxremote.app.ui.components.DovixHeaderBar
import com.boxremote.app.ui.screens.MouseKeyboardScreen
import com.boxremote.app.ui.screens.RemoteScreen
import com.boxremote.app.ui.theme.ArchivoBlackFont
import com.boxremote.app.ui.theme.DovixColors
import com.boxremote.app.ui.theme.DovixStyle

enum class DovixTab(
    val label: String,
    val icon: ImageVector,
) {
    Remote("REMOTE", Icons.Rounded.SettingsRemote),
    MouseKeyboard("MOUSE & KEYBOARD", Icons.Rounded.Mouse),
}

@Composable
fun BoxRemoteApp(hidController: HidController) {
    var selectedTab by rememberSaveable { mutableStateOf(DovixTab.Remote) }
    var uiState by remember { mutableStateOf(hidController.uiState) }
    var showConnectSheet by rememberSaveable { mutableStateOf(false) }

    // Attach/detach only the UI listener; keep the single HID registration & connection alive.
    DisposableEffect(hidController) {
        hidController.attachListener { newState ->
            uiState = newState
        }
        onDispose {
            hidController.detachListener()
        }
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode > 0) {
            hidController.markDiscoverableStarted(result.resultCode)
        } else {
            hidController.markDiscoverableStarted(0)
        }
    }

    val advertisePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
            }
            discoverableLauncher.launch(intent)
        }
    }

    val connectPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val connectGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            results[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            true
        }
        if (connectGranted) {
            hidController.ensureRegistered(permissionJustGranted = true)
            showConnectSheet = true
        } else {
            hidController.reportPermissionDenied()
            showConnectSheet = true
        }
    }

    fun openConnectFlow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !hidController.hasBluetoothConnectPermission()
        ) {
            hidController.markRequestingPermission()
            connectPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_ADVERTISE,
                )
            )
        } else {
            hidController.ensureRegistered()
            showConnectSheet = true
        }
    }

    fun requestDiscoverable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !hidController.hasBluetoothAdvertisePermission()
        ) {
            advertisePermissionLauncher.launch(Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
            }
            discoverableLauncher.launch(intent)
        }
    }

    DovixGridBackground {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                DovixHeaderBar()
            },
            bottomBar = {
                DovixBottomTabBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            ) {
                // Compact black connection status card with lime text and Connect button
                ConnectionStatusCard(
                    uiState = uiState,
                    onConnectClick = ::openConnectFlow,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp),
                )

                // Active tab content
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    when (selectedTab) {
                        DovixTab.Remote -> RemoteScreen(
                            hidController = hidController,
                            statusMessage = uiState.lastActionStatus,
                        )
                        DovixTab.MouseKeyboard -> MouseKeyboardScreen(
                            hidController = hidController,
                            isConnected = uiState.isConnected,
                        )
                    }
                }
            }
        }
    }

    if (showConnectSheet) {
        ConnectSheet(
            uiState = uiState,
            onDismiss = { showConnectSheet = false },
            onMakeDiscoverable = ::requestDiscoverable,
            onRefreshDevices = { hidController.refreshBondedDevices() },
            onRetryRegistration = { hidController.ensureRegistered(forceReRegister = true) },
            onConnectDevice = { address -> hidController.connectToAddress(address) },
            onDisconnect = { hidController.disconnectCurrent() },
        )
    }
}

/**
 * Compact white bottom tab bar with 3dp solid black top border.
 * Selected tab is black with lime icon and uppercase Archivo Black text.
 */
@Composable
private fun DovixBottomTabBar(
    selectedTab: DovixTab,
    onSelectTab: (DovixTab) -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DovixColors.White),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DovixStyle.BorderWidth)
                .background(DovixColors.Black),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                )
                .height(54.dp),
        ) {
            DovixTab.entries.forEachIndexed { index, tab ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(DovixStyle.BorderWidth)
                            .fillMaxHeight()
                            .background(DovixColors.Black),
                    )
                }

                val isSelected = tab == selectedTab
                val bg = if (isSelected) DovixColors.Black else DovixColors.White
                val fg = if (isSelected) DovixColors.Lime else DovixColors.Black
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(bg)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectTab(tab)
                                }
                            },
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = fg,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            fontFamily = ArchivoBlackFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.3.sp,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
