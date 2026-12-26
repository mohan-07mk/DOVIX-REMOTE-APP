package com.boxremote.app.hid

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.math.abs

enum class StageStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILURE,
    TIMEOUT,
}

enum class HidStage(val label: String) {
    PERMISSION("Permission"),
    BLUETOOTH_ENABLED("Bluetooth enabled"),
    GET_PROFILE_PROXY("getProfileProxy()"),
    SERVICE_CONNECTED("onServiceConnected"),
    REGISTER_APP("registerApp()"),
    APP_STATUS_CHANGED("onAppStatusChanged"),
}

data class StageResult(
    val stage: HidStage,
    val status: StageStatus = StageStatus.PENDING,
    val detail: String = "—",
)

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
}

data class BondedDeviceItem(
    val name: String,
    val address: String,
    val isLastUsed: Boolean,
    val connectionState: ConnectionState,
)

sealed interface HidOverallStatus {
    data object Idle : HidOverallStatus
    data class Checking(val message: String) : HidOverallStatus
    data class Ready(val message: String) : HidOverallStatus
    data class Failure(val message: String) : HidOverallStatus
}

data class TextSendResult(
    val sentCount: Int,
    val skippedUnsupported: List<Char>,
    val queued: Boolean,
    val message: String,
)

data class HidUiState(
    val overall: HidOverallStatus = HidOverallStatus.Idle,
    val stages: List<StageResult> = HidStage.entries.map { StageResult(it) },
    val isRegistered: Boolean = false,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val bondedDevices: List<BondedDeviceItem> = emptyList(),
    val lastDeviceName: String? = null,
    val lastDeviceAddress: String? = null,
    val isDiscoverableActive: Boolean = false,
    val lastActionStatus: String = "Not connected — tap Connect",
) {
    fun withStage(stage: HidStage, status: StageStatus, detail: String): HidUiState {
        return copy(
            stages = stages.map {
                if (it.stage == stage) it.copy(status = status, detail = detail) else it
            }
        )
    }

    fun resetStagesForRegistration(): HidUiState {
        return copy(
            overall = HidOverallStatus.Checking("Starting Bluetooth HID registration…"),
            stages = HidStage.entries.map { StageResult(it) },
            isRegistered = false,
        )
    }

    val isConnected: Boolean
        get() = connectionState == ConnectionState.CONNECTED && connectedDeviceAddress != null
}

/**
 * Single process-scoped controller owning:
 *  - One composite [BluetoothHidDevice] registration (Keyboard + Mouse + Consumer Control)
 *  - One active connection to the selected Android TV box
 *  - Persistence of the last-used device (SharedPreferences)
 *  - Ordered background sender guaranteeing key/button release after every press
 */
class HidController(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainExecutor = Executor { command -> mainHandler.post(command) }
    private val senderExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "BoxRemoteHidSender").apply { isDaemon = true }
    }

    // Explicit strong references so callbacks/proxies are never garbage-collected.
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var hidDevice: BluetoothHidDevice? = null
    private var activeDevice: BluetoothDevice? = null
    private var targetDeviceAddress: String? = null

    private var isRegistered = false
    private var isRegisterInProgress = false
    private var awaitingUnregisterForRetry = false
    private var currentWaitingStage: HidStage? = null
    private var registerStartElapsedMs: Long = 0L
    private var activeCheckId: Int = 0
    private var pendingConnectAddress: String? = null

    private var timeoutRunnable: Runnable? = null
    private var unregisterFallbackRunnable: Runnable? = null
    private var discoverableEndRunnable: Runnable? = null

    private var listener: ((HidUiState) -> Unit)? = null
    var uiState: HidUiState = HidUiState(
        lastDeviceName = prefs.getString(KEY_LAST_NAME, null),
        lastDeviceAddress = prefs.getString(KEY_LAST_ADDRESS, null),
    )
        private set

    private val sdpSettings = BluetoothHidDeviceAppSdpSettings(
        "BoxRemote",
        "Android TV Remote",
        "BoxRemote",
        BluetoothHidDevice.SUBCLASS1_COMBO,
        HidDescriptor.COMPOSITE_DESCRIPTOR,
    )

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            val pluggedName = safeDeviceName(pluggedDevice)
            val pluggedAddr = pluggedDevice?.address
            Log.i(
                TAG,
                "onAppStatusChanged(pluggedDevice=$pluggedName [$pluggedAddr], " +
                    "registered=$registered, awaitingUnregisterForRetry=$awaitingUnregisterForRetry, " +
                    "elapsed=${elapsedMs()}ms)"
            )

            mainHandler.post {
                if (awaitingUnregisterForRetry) {
                    cancelUnregisterFallback()
                    awaitingUnregisterForRetry = false
                    isRegistered = registered
                    if (!registered) {
                        val device = hidDevice
                        if (device != null && isRegisterInProgress) {
                            performRegisterApp(device)
                        }
                        return@post
                    }
                }

                isRegistered = registered
                if (!isRegisterInProgress && currentWaitingStage == null) {
                    Log.i(TAG, "Late/unsolicited onAppStatusChanged(registered=$registered)")
                    updateState {
                        withStage(
                            HidStage.APP_STATUS_CHANGED,
                            if (registered) StageStatus.SUCCESS else StageStatus.FAILURE,
                            "late: registered=$registered (${elapsedMs()} ms)"
                        ).copy(isRegistered = registered)
                    }
                    if (registered && pluggedDevice != null) {
                        handlePluggedOrConnectedDevice(pluggedDevice, ConnectionState.CONNECTED)
                    }
                    return@post
                }

                cancelTimeout()
                isRegisterInProgress = false
                currentWaitingStage = null

                if (registered) {
                    updateState {
                        withStage(
                            HidStage.APP_STATUS_CHANGED,
                            StageStatus.SUCCESS,
                            "registered=true (${elapsedMs()} ms)"
                        ).copy(
                            isRegistered = true,
                            overall = HidOverallStatus.Ready("HID registered — select your box"),
                            lastActionStatus = if (isConnected) {
                                "Connected to ${connectedDeviceName ?: "TV box"}"
                            } else {
                                "Ready — tap Connect to select your box"
                            },
                        )
                    }
                    refreshBondedDevices()

                    // If the Bluetooth stack automatically plugged/reconnected the last box, reflect it.
                    if (pluggedDevice != null && activeDevice == null) {
                        handlePluggedOrConnectedDevice(pluggedDevice, ConnectionState.CONNECTED)
                    }

                    // If user already tapped a device while waiting for registration, connect now.
                    val queuedAddress = pendingConnectAddress
                    pendingConnectAddress = null
                    if (queuedAddress != null) {
                        connectToAddress(queuedAddress)
                    }
                } else {
                    pendingConnectAddress = null
                    updateState {
                        withStage(
                            HidStage.APP_STATUS_CHANGED,
                            StageStatus.FAILURE,
                            "registered=false (rejected)"
                        ).copy(
                            isRegistered = false,
                            overall = HidOverallStatus.Failure(
                                "HID registration rejected. Check \"Bluetooth HID device\" in Developer options."
                            ),
                        )
                    }
                }
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            val addr = device?.address
            val name = safeDeviceName(device)
            val mappedState = when (state) {
                BluetoothProfile.STATE_CONNECTED -> ConnectionState.CONNECTED
                BluetoothProfile.STATE_CONNECTING -> ConnectionState.CONNECTING
                BluetoothProfile.STATE_DISCONNECTING -> ConnectionState.DISCONNECTING
                else -> ConnectionState.DISCONNECTED
            }
            Log.i(TAG, "onConnectionStateChanged(device=$name [$addr], state=$mappedState)")

            mainHandler.post {
                if (device == null) return@post
                when (mappedState) {
                    ConnectionState.CONNECTED -> {
                        handlePluggedOrConnectedDevice(device, ConnectionState.CONNECTED)
                    }
                    ConnectionState.CONNECTING, ConnectionState.DISCONNECTING -> {
                        targetDeviceAddress = addr
                        updateState {
                            copy(
                                connectionState = mappedState,
                                connectedDeviceName = name,
                                connectedDeviceAddress = addr,
                                lastActionStatus = when (mappedState) {
                                    ConnectionState.CONNECTING -> "Connecting to $name…"
                                    ConnectionState.DISCONNECTING -> "Disconnecting from $name…"
                                    else -> lastActionStatus
                                },
                            )
                        }
                        refreshBondedDevices()
                    }
                    ConnectionState.DISCONNECTED -> {
                        if (activeDevice?.address == addr || targetDeviceAddress == addr) {
                            activeDevice = null
                            targetDeviceAddress = null
                            updateState {
                                copy(
                                    connectionState = ConnectionState.DISCONNECTED,
                                    connectedDeviceName = null,
                                    connectedDeviceAddress = null,
                                    lastActionStatus = "Disconnected from $name",
                                )
                            }
                        }
                        refreshBondedDevices()
                    }
                }
            }
        }
    }

    private val serviceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            Log.i(TAG, "onServiceConnected(profile=$profile, elapsed=${elapsedMs()}ms)")
            if (profile != BluetoothProfile.HID_DEVICE) return

            mainHandler.post {
                val device = proxy as? BluetoothHidDevice
                if (device == null) {
                    Log.e(TAG, "onServiceConnected: proxy returned null")
                    finishRegistrationFailure(
                        HidStage.SERVICE_CONNECTED,
                        "Proxy was null",
                        "HID_DEVICE proxy returned null",
                    )
                    return@post
                }

                hidDevice = device
                updateState {
                    withStage(
                        HidStage.SERVICE_CONNECTED,
                        StageStatus.SUCCESS,
                        "Connected (${elapsedMs()} ms)"
                    ).copy(overall = HidOverallStatus.Checking("Registering composite HID device…"))
                }

                if (!isRegisterInProgress) {
                    Log.w(TAG, "onServiceConnected arrived after registration timed out")
                    return@post
                }

                unregisterOldAndRegister(device)
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            Log.w(TAG, "onServiceDisconnected(profile=$profile)")
            if (profile != BluetoothProfile.HID_DEVICE) return
            mainHandler.post {
                hidDevice = null
                activeDevice = null
                targetDeviceAddress = null
                isRegistered = false
                if (isRegisterInProgress) {
                    val failedStage = currentWaitingStage ?: HidStage.SERVICE_CONNECTED
                    finishRegistrationFailure(
                        failedStage,
                        "Disconnected",
                        "Bluetooth HID service disconnected during ${failedStage.label}",
                    )
                } else {
                    updateState {
                        copy(
                            isRegistered = false,
                            connectionState = ConnectionState.DISCONNECTED,
                            connectedDeviceName = null,
                            connectedDeviceAddress = null,
                            overall = HidOverallStatus.Failure("Bluetooth HID service disconnected"),
                            lastActionStatus = "HID disconnected — tap Connect",
                        )
                    }
                }
                refreshBondedDevices()
            }
        }
    }

    fun attachListener(newListener: (HidUiState) -> Unit) {
        listener = newListener
        newListener(uiState)
    }

    fun detachListener() {
        listener = null
    }

    fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasBluetoothAdvertisePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_ADVERTISE,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun markRequestingPermission() {
        cancelTimeout()
        cancelUnregisterFallback()
        awaitingUnregisterForRetry = false
        isRegisterInProgress = false
        currentWaitingStage = null

        Log.i(TAG, "Requesting Bluetooth permission (timeout NOT started)")
        updateState {
            resetStagesForRegistration()
                .withStage(HidStage.PERMISSION, StageStatus.RUNNING, "Requesting…")
                .copy(overall = HidOverallStatus.Checking("Requesting Bluetooth permission…"))
        }
    }

    fun reportPermissionDenied() {
        cancelTimeout()
        cancelUnregisterFallback()
        awaitingUnregisterForRetry = false
        isRegisterInProgress = false
        currentWaitingStage = null

        Log.w(TAG, "permission: DENIED (BLUETOOTH_CONNECT)")
        updateState {
            withStage(HidStage.PERMISSION, StageStatus.FAILURE, "Denied")
                .copy(overall = HidOverallStatus.Failure("BLUETOOTH_CONNECT permission denied"))
        }
    }

    /**
     * Ensures the single composite HID registration is active.
     * Reuses the existing registration & proxy if already registered.
     */
    @SuppressLint("MissingPermission")
    fun ensureRegistered(permissionJustGranted: Boolean = false, forceReRegister: Boolean = false) {
        if (!hasBluetoothConnectPermission()) {
            reportPermissionDenied()
            return
        }

        // Keep one registration for the whole app when already registered & healthy.
        if (isRegistered && hidDevice != null && !forceReRegister) {
            Log.i(TAG, "HID already registered — keeping existing registration and connection")
            refreshBondedDevices()
            return
        }

        if (isRegisterInProgress && !forceReRegister) {
            Log.i(TAG, "HID registration already in progress")
            return
        }

        cancelTimeout()
        cancelUnregisterFallback()
        awaitingUnregisterForRetry = false

        activeCheckId += 1
        val thisCheckId = activeCheckId
        registerStartElapsedMs = SystemClock.elapsedRealtime()
        isRegisterInProgress = true

        val permDetail = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> "Not required (API ${Build.VERSION.SDK_INT})"
            permissionJustGranted -> "Granted (just now)"
            else -> "Granted"
        }
        Log.i(TAG, "=== HID registration #$thisCheckId started (Android API ${Build.VERSION.SDK_INT}) ===")
        Log.i(TAG, "permission: $permDetail")

        val next = if (permissionJustGranted) {
            uiState
                .withStage(HidStage.PERMISSION, StageStatus.SUCCESS, permDetail)
                .copy(overall = HidOverallStatus.Checking("Checking Bluetooth state…"))
        } else {
            uiState
                .resetStagesForRegistration()
                .withStage(HidStage.PERMISSION, StageStatus.SUCCESS, permDetail)
                .copy(overall = HidOverallStatus.Checking("Checking Bluetooth state…"))
        }
        setState(next)

        // Start 15-second timeout ONLY after permission is granted.
        scheduleTimeout(thisCheckId)

        currentWaitingStage = HidStage.BLUETOOTH_ENABLED
        val bluetoothManager =
            appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bluetoothManager?.adapter
        if (adapter == null) {
            finishRegistrationFailure(
                HidStage.BLUETOOTH_ENABLED,
                "No Bluetooth adapter",
                "Bluetooth hardware not available",
            )
            return
        }
        bluetoothAdapter = adapter

        val enabled = try {
            adapter.isEnabled
        } catch (e: SecurityException) {
            finishRegistrationFailure(
                HidStage.BLUETOOTH_ENABLED,
                "SecurityException",
                "Cannot read Bluetooth state: ${e.message ?: "permission denied"}",
            )
            return
        }

        val stateName = try {
            when (adapter.state) {
                BluetoothAdapter.STATE_ON -> "STATE_ON"
                BluetoothAdapter.STATE_OFF -> "STATE_OFF"
                BluetoothAdapter.STATE_TURNING_ON -> "STATE_TURNING_ON"
                BluetoothAdapter.STATE_TURNING_OFF -> "STATE_TURNING_OFF"
                else -> "STATE_${adapter.state}"
            }
        } catch (_: Exception) {
            "unknown"
        }
        Log.i(TAG, "Bluetooth enabled: $enabled ($stateName)")
        if (!enabled) {
            finishRegistrationFailure(
                HidStage.BLUETOOTH_ENABLED,
                "false ($stateName)",
                "Bluetooth is turned off — enable it and retry",
            )
            return
        }
        updateState {
            withStage(HidStage.BLUETOOTH_ENABLED, StageStatus.SUCCESS, "true ($stateName)")
        }

        refreshBondedDevices()

        val existingProxy = hidDevice
        if (existingProxy != null) {
            Log.i(TAG, "getProfileProxy(): reusing live BluetoothHidDevice proxy")
            updateState {
                withStage(HidStage.GET_PROFILE_PROXY, StageStatus.SUCCESS, "Reusing live proxy")
                    .withStage(HidStage.SERVICE_CONNECTED, StageStatus.SUCCESS, "Already connected")
                    .copy(overall = HidOverallStatus.Checking("Unregistering previous app if active…"))
            }
            unregisterOldAndRegister(existingProxy)
            return
        }

        currentWaitingStage = HidStage.GET_PROFILE_PROXY
        updateState {
            withStage(HidStage.GET_PROFILE_PROXY, StageStatus.RUNNING, "Calling…")
                .copy(overall = HidOverallStatus.Checking("Calling getProfileProxy(HID_DEVICE)…"))
        }

        val requested = try {
            adapter.getProfileProxy(
                appContext,
                serviceListener,
                BluetoothProfile.HID_DEVICE,
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "getProfileProxy(): SecurityException", e)
            finishRegistrationFailure(
                HidStage.GET_PROFILE_PROXY,
                "SecurityException",
                "getProfileProxy failed: ${e.message ?: "SecurityException"}",
            )
            return
        } catch (e: Exception) {
            Log.e(TAG, "getProfileProxy(): exception", e)
            finishRegistrationFailure(
                HidStage.GET_PROFILE_PROXY,
                e.javaClass.simpleName,
                "getProfileProxy error: ${e.message ?: e.javaClass.simpleName}",
            )
            return
        }

        Log.i(TAG, "getProfileProxy() returned: $requested (elapsed=${elapsedMs()}ms)")
        if (!requested) {
            finishRegistrationFailure(
                HidStage.GET_PROFILE_PROXY,
                "returned false",
                "getProfileProxy(HID_DEVICE) returned false",
            )
            return
        }

        currentWaitingStage = HidStage.SERVICE_CONNECTED
        updateState {
            withStage(HidStage.GET_PROFILE_PROXY, StageStatus.SUCCESS, "returned true")
                .withStage(HidStage.SERVICE_CONNECTED, StageStatus.RUNNING, "Waiting…")
                .copy(overall = HidOverallStatus.Checking("Waiting for onServiceConnected…"))
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedDevices() {
        if (!hasBluetoothConnectPermission()) return
        val adapter = bluetoothAdapter ?: (
            appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            )?.adapter?.also { bluetoothAdapter = it } ?: return

        val bonded = try {
            adapter.bondedDevices.orEmpty()
        } catch (e: SecurityException) {
            Log.w(TAG, "refreshBondedDevices(): SecurityException", e)
            emptySet()
        }

        val lastAddr = prefs.getString(KEY_LAST_ADDRESS, null)
        val lastName = prefs.getString(KEY_LAST_NAME, null)
        val liveHid = hidDevice

        val items = bonded.map { device ->
            val connState = if (liveHid != null) {
                try {
                    when (liveHid.getConnectionState(device)) {
                        BluetoothProfile.STATE_CONNECTED -> ConnectionState.CONNECTED
                        BluetoothProfile.STATE_CONNECTING -> ConnectionState.CONNECTING
                        BluetoothProfile.STATE_DISCONNECTING -> ConnectionState.DISCONNECTING
                        else -> ConnectionState.DISCONNECTED
                    }
                } catch (_: Exception) {
                    if (activeDevice?.address == device.address) {
                        uiState.connectionState
                    } else {
                        ConnectionState.DISCONNECTED
                    }
                }
            } else {
                ConnectionState.DISCONNECTED
            }

            BondedDeviceItem(
                name = safeDeviceName(device),
                address = device.address,
                isLastUsed = device.address == lastAddr,
                connectionState = connState,
            )
        }.sortedWith(
            compareByDescending<BondedDeviceItem> { it.connectionState == ConnectionState.CONNECTED }
                .thenByDescending { it.isLastUsed }
                .thenBy { it.name.lowercase() }
        )

        val connectedItem = items.firstOrNull { it.connectionState == ConnectionState.CONNECTED }
        if (connectedItem != null && activeDevice == null) {
            activeDevice = bonded.firstOrNull { it.address == connectedItem.address }
            if (activeDevice != null) {
                saveLastDevice(connectedItem.name, connectedItem.address)
            }
        }

        updateState {
            copy(
                bondedDevices = items,
                lastDeviceName = lastName,
                lastDeviceAddress = lastAddr,
                connectionState = connectedItem?.connectionState ?: connectionState,
                connectedDeviceName = connectedItem?.name ?: connectedDeviceName,
                connectedDeviceAddress = connectedItem?.address ?: connectedDeviceAddress,
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToAddress(address: String) {
        if (!hasBluetoothConnectPermission()) {
            reportPermissionDenied()
            return
        }

        if (!isRegistered || hidDevice == null) {
            pendingConnectAddress = address
            ensureRegistered()
            return
        }

        val adapter = bluetoothAdapter ?: return
        val device = try {
            adapter.bondedDevices?.firstOrNull { it.address == address }
                ?: adapter.getRemoteDevice(address)
        } catch (e: Exception) {
            Log.e(TAG, "connectToAddress($address): failed to resolve device", e)
            updateState { copy(lastActionStatus = "Could not find device $address") }
            return
        }

        val name = safeDeviceName(device)
        val liveHid = hidDevice ?: return

        // Disconnect previous box if switching to a different one.
        val previous = activeDevice
        if (previous != null && previous.address != device.address) {
            try {
                liveHid.disconnect(previous)
                Log.i(TAG, "Disconnected previous box ${previous.address} before connecting new one")
            } catch (e: Exception) {
                Log.w(TAG, "Error disconnecting previous box", e)
            }
        }

        saveLastDevice(name, device.address)
        targetDeviceAddress = device.address

        val accepted = try {
            liveHid.connect(device)
        } catch (e: SecurityException) {
            Log.e(TAG, "hidDevice.connect(): SecurityException", e)
            updateState { copy(lastActionStatus = "Bluetooth permission denied") }
            return
        } catch (e: Exception) {
            Log.e(TAG, "hidDevice.connect(): exception", e)
            updateState { copy(lastActionStatus = "Connect failed: ${e.message}") }
            return
        }

        Log.i(TAG, "connect($name [${device.address}]) returned: $accepted")
        if (accepted) {
            updateState {
                copy(
                    connectionState = ConnectionState.CONNECTING,
                    connectedDeviceName = name,
                    connectedDeviceAddress = device.address,
                    lastActionStatus = "Connecting to $name…",
                )
            }
        } else {
            updateState {
                copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    lastActionStatus = "connect() returned false for $name — ensure box is awake & paired",
                )
            }
        }
        refreshBondedDevices()
    }

    @SuppressLint("MissingPermission")
    fun disconnectCurrent() {
        val liveHid = hidDevice
        val device = activeDevice ?: targetDeviceAddress?.let { addr ->
            try {
                bluetoothAdapter?.getRemoteDevice(addr)
            } catch (_: Exception) {
                null
            }
        }
        if (liveHid == null || device == null) {
            activeDevice = null
            targetDeviceAddress = null
            updateState {
                copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    lastActionStatus = "Disconnected",
                )
            }
            refreshBondedDevices()
            return
        }

        val name = safeDeviceName(device)
        val ok = try {
            liveHid.disconnect(device)
        } catch (e: Exception) {
            Log.w(TAG, "disconnect($name) threw", e)
            false
        }
        Log.i(TAG, "disconnect($name) returned: $ok")
        if (!ok) {
            activeDevice = null
            targetDeviceAddress = null
            updateState {
                copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    lastActionStatus = "Disconnected from $name",
                )
            }
        } else {
            updateState {
                copy(
                    connectionState = ConnectionState.DISCONNECTING,
                    lastActionStatus = "Disconnecting from $name…",
                )
            }
        }
        refreshBondedDevices()
    }

    fun markDiscoverableStarted(durationSeconds: Int) {
        discoverableEndRunnable?.let { mainHandler.removeCallbacks(it) }
        if (durationSeconds <= 0) {
            updateState { copy(isDiscoverableActive = false) }
            return
        }
        updateState {
            copy(
                isDiscoverableActive = true,
                lastActionStatus = "Phone discoverable for ${durationSeconds}s — pair from TV box",
            )
        }
        val runnable = Runnable {
            updateState { copy(isDiscoverableActive = false) }
        }
        discoverableEndRunnable = runnable
        mainHandler.postDelayed(runnable, durationSeconds * 1000L)
    }

    // =====================================================================
    // Input Sending Methods (all guarantee release after press!)
    // =====================================================================

    fun sendKeyboardTap(label: String, keyCode: Byte, modifier: Byte = HidDescriptor.MOD_NONE): Boolean {
        val (hid, device) = connectedPairOrWarn() ?: return false
        senderExecutor.execute {
            sendKeyStrokeInternal(hid, device, keyCode, modifier, holdMs = KEY_HOLD_MS)
        }
        updateState { copy(lastActionStatus = "Sent key: $label") }
        return true
    }

    fun sendConsumerTap(label: String, usageCode: Int): Boolean {
        val (hid, device) = connectedPairOrWarn() ?: return false
        senderExecutor.execute {
            try {
                val downOk = sendReportSafe(
                    hid,
                    device,
                    HidDescriptor.REPORT_ID_CONSUMER,
                    HidDescriptor.consumerReport(usageCode),
                )
                Log.d(TAG, "consumer down 0x${usageCode.toString(16)} ok=$downOk")
                sleepQuietly(KEY_HOLD_MS)
            } finally {
                val upOk = sendReportSafe(
                    hid,
                    device,
                    HidDescriptor.REPORT_ID_CONSUMER,
                    HidDescriptor.consumerReport(0),
                )
                Log.d(TAG, "consumer release ok=$upOk")
            }
        }
        updateState { copy(lastActionStatus = "Sent: $label") }
        return true
    }

    fun sendText(text: String): TextSendResult {
        val unsupported = HidDescriptor.findUnsupportedChars(text)
        val strokes = mutableListOf<HidDescriptor.HidKeyStroke>()
        for (ch in text) {
            if (ch == '\r') continue
            HidDescriptor.charToHidKeyStroke(ch)?.let { strokes.add(it) }
        }

        if (strokes.isEmpty()) {
            val msg = if (unsupported.isNotEmpty()) {
                "No supported characters to send (unsupported: ${unsupported.joinToString(" ")})"
            } else {
                "Type text first"
            }
            return TextSendResult(0, unsupported, queued = false, message = msg)
        }

        val (hid, device) = connectedPairOrWarn() ?: return TextSendResult(
            sentCount = 0,
            skippedUnsupported = unsupported,
            queued = false,
            message = "Not connected — tap Connect first",
        )

        senderExecutor.execute {
            for (stroke in strokes) {
                sendKeyStrokeInternal(
                    hid,
                    device,
                    stroke.keyCode,
                    stroke.modifier,
                    holdMs = TEXT_KEY_HOLD_MS,
                )
                sleepQuietly(TEXT_KEY_GAP_MS)
            }
        }

        val msg = buildString {
            append("Sent ${strokes.size} character(s)")
            if (unsupported.isNotEmpty()) {
                append(" • skipped unsupported: ")
                append(unsupported.joinToString(" "))
            }
        }
        updateState { copy(lastActionStatus = msg) }
        return TextSendResult(
            sentCount = strokes.size,
            skippedUnsupported = unsupported,
            queued = true,
            message = msg,
        )
    }

    fun sendMouseMove(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        val (hid, device) = connectedPairQuiet() ?: return
        senderExecutor.execute {
            var remX = dx
            var remY = dy
            while (remX != 0 || remY != 0) {
                val stepX = remX.coerceIn(-127, 127)
                val stepY = remY.coerceIn(-127, 127)
                sendReportSafe(
                    hid,
                    device,
                    HidDescriptor.REPORT_ID_MOUSE,
                    HidDescriptor.mouseReport(HidDescriptor.MOUSE_BUTTON_NONE, stepX, stepY, 0),
                )
                remX -= stepX
                remY -= stepY
                if (abs(remX) > 0 || abs(remY) > 0) {
                    sleepQuietly(4L)
                }
            }
        }
    }

    fun sendMouseScroll(wheelDelta: Int) {
        if (wheelDelta == 0) return
        val (hid, device) = connectedPairQuiet() ?: return
        senderExecutor.execute {
            var rem = wheelDelta
            while (rem != 0) {
                val step = rem.coerceIn(-127, 127)
                sendReportSafe(
                    hid,
                    device,
                    HidDescriptor.REPORT_ID_MOUSE,
                    HidDescriptor.mouseReport(HidDescriptor.MOUSE_BUTTON_NONE, 0, 0, step),
                )
                rem -= step
            }
        }
    }

    fun sendMouseClick(label: String, buttonMask: Byte): Boolean {
        val (hid, device) = connectedPairOrWarn() ?: return false
        senderExecutor.execute {
            try {
                sendReportSafe(
                    hid,
                    device,
                    HidDescriptor.REPORT_ID_MOUSE,
                    HidDescriptor.mouseReport(buttonMask, 0, 0, 0),
                )
                sleepQuietly(MOUSE_CLICK_HOLD_MS)
            } finally {
                sendReportSafe(
                    hid,
                    device,
                    HidDescriptor.REPORT_ID_MOUSE,
                    HidDescriptor.mouseReport(HidDescriptor.MOUSE_BUTTON_NONE, 0, 0, 0),
                )
            }
        }
        updateState { copy(lastActionStatus = "Sent: $label") }
        return true
    }

    private fun sendKeyStrokeInternal(
        hid: BluetoothHidDevice,
        device: BluetoothDevice,
        keyCode: Byte,
        modifier: Byte,
        holdMs: Long,
    ) {
        try {
            val downOk = sendReportSafe(
                hid,
                device,
                HidDescriptor.REPORT_ID_KEYBOARD,
                HidDescriptor.keyboardReport(modifier, keyCode),
            )
            Log.d(TAG, "key down 0x${keyCode.toUByte().toString(16)} mod=$modifier ok=$downOk")
            sleepQuietly(holdMs)
        } finally {
            val upOk = sendReportSafe(
                hid,
                device,
                HidDescriptor.REPORT_ID_KEYBOARD,
                HidDescriptor.keyboardReport(HidDescriptor.MOD_NONE, 0x00),
            )
            Log.d(TAG, "key release ok=$upOk")
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendReportSafe(
        hid: BluetoothHidDevice,
        device: BluetoothDevice,
        reportId: Int,
        payload: ByteArray,
    ): Boolean {
        return try {
            hid.sendReport(device, reportId, payload)
        } catch (e: SecurityException) {
            Log.e(TAG, "sendReport(id=$reportId): SecurityException", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "sendReport(id=$reportId): exception", e)
            false
        }
    }

    private fun connectedPairQuiet(): Pair<BluetoothHidDevice, BluetoothDevice>? {
        val hid = hidDevice ?: return null
        val device = activeDevice ?: return null
        if (!isRegistered || uiState.connectionState != ConnectionState.CONNECTED) return null
        return hid to device
    }

    private fun connectedPairOrWarn(): Pair<BluetoothHidDevice, BluetoothDevice>? {
        val pair = connectedPairQuiet()
        if (pair == null) {
            updateState {
                copy(lastActionStatus = "Not connected — tap Connect to link your box")
            }
        }
        return pair
    }

    // =====================================================================
    // Registration & Cleanup Internals
    // =====================================================================

    private fun handlePluggedOrConnectedDevice(device: BluetoothDevice, state: ConnectionState) {
        val name = safeDeviceName(device)
        activeDevice = device
        targetDeviceAddress = device.address
        saveLastDevice(name, device.address)
        updateState {
            copy(
                connectionState = state,
                connectedDeviceName = name,
                connectedDeviceAddress = device.address,
                lastDeviceName = name,
                lastDeviceAddress = device.address,
                lastActionStatus = "Connected to $name",
            )
        }
        refreshBondedDevices()
    }

    @SuppressLint("MissingPermission")
    private fun unregisterOldAndRegister(device: BluetoothHidDevice) {
        val reason = if (isRegistered) "old registration" else "best-effort clear"
        currentWaitingStage = HidStage.REGISTER_APP
        updateState {
            withStage(HidStage.REGISTER_APP, StageStatus.RUNNING, "Unregistering…")
                .copy(overall = HidOverallStatus.Checking("Unregistering previous HID registration…"))
        }

        val unregAccepted = try {
            device.unregisterApp()
        } catch (e: Exception) {
            Log.w(TAG, "unregisterApp() ($reason) threw", e)
            false
        }
        Log.i(TAG, "unregisterApp() ($reason) returned: $unregAccepted (elapsed=${elapsedMs()}ms)")

        if (unregAccepted) {
            awaitingUnregisterForRetry = true
            val fallback = Runnable {
                if (awaitingUnregisterForRetry && isRegisterInProgress) {
                    Log.w(
                        TAG,
                        "No onAppStatusChanged(false) after unregisterApp() within ${UNREGISTER_WAIT_MS}ms; proceeding"
                    )
                    awaitingUnregisterForRetry = false
                    isRegistered = false
                    hidDevice?.let { performRegisterApp(it) }
                }
            }
            unregisterFallbackRunnable = fallback
            mainHandler.postDelayed(fallback, UNREGISTER_WAIT_MS)
            return
        }

        isRegistered = false
        performRegisterApp(device)
    }

    @SuppressLint("MissingPermission")
    private fun performRegisterApp(device: BluetoothHidDevice) {
        currentWaitingStage = HidStage.REGISTER_APP
        updateState {
            withStage(HidStage.REGISTER_APP, StageStatus.RUNNING, "Calling…")
                .copy(overall = HidOverallStatus.Checking("Calling registerApp()…"))
        }

        val accepted = try {
            device.registerApp(
                sdpSettings,
                null,
                null,
                mainExecutor,
                hidCallback,
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "registerApp(): SecurityException", e)
            finishRegistrationFailure(
                HidStage.REGISTER_APP,
                "SecurityException",
                "registerApp permission error: ${e.message ?: "SecurityException"}",
            )
            return
        } catch (e: Exception) {
            Log.e(TAG, "registerApp(): exception", e)
            finishRegistrationFailure(
                HidStage.REGISTER_APP,
                e.javaClass.simpleName,
                "registerApp error: ${e.message ?: e.javaClass.simpleName}",
            )
            return
        }

        Log.i(TAG, "registerApp() returned: $accepted (elapsed=${elapsedMs()}ms)")
        if (!accepted) {
            finishRegistrationFailure(
                HidStage.REGISTER_APP,
                "returned false",
                "registerApp() returned false — turn on \"Bluetooth HID device\" in Developer options",
            )
            return
        }

        currentWaitingStage = HidStage.APP_STATUS_CHANGED
        updateState {
            withStage(HidStage.REGISTER_APP, StageStatus.SUCCESS, "returned true")
                .withStage(HidStage.APP_STATUS_CHANGED, StageStatus.RUNNING, "Waiting…")
                .copy(overall = HidOverallStatus.Checking("Waiting for onAppStatusChanged…"))
        }
    }

    private fun finishRegistrationFailure(stage: HidStage, stageDetail: String, overallMessage: String) {
        cancelTimeout()
        cancelUnregisterFallback()
        awaitingUnregisterForRetry = false
        isRegisterInProgress = false
        currentWaitingStage = null
        pendingConnectAddress = null

        updateState {
            withStage(stage, StageStatus.FAILURE, stageDetail)
                .copy(overall = HidOverallStatus.Failure(overallMessage))
        }
    }

    private fun scheduleTimeout(checkId: Int) {
        cancelTimeout()
        val runnable = Runnable {
            if (isRegisterInProgress && activeCheckId == checkId) {
                val timedOutStage = currentWaitingStage ?: HidStage.SERVICE_CONNECTED
                val message = "Timed out (${CHECK_TIMEOUT_MS / 1000}s) waiting for: ${timedOutStage.label}. " +
                    "Turn on \"Bluetooth HID device\" in Developer options."
                Log.e(TAG, "$message (elapsed=${elapsedMs()}ms)")
                cancelUnregisterFallback()
                awaitingUnregisterForRetry = false
                isRegisterInProgress = false
                currentWaitingStage = null
                pendingConnectAddress = null

                updateState {
                    withStage(
                        timedOutStage,
                        StageStatus.TIMEOUT,
                        "Timed out (${CHECK_TIMEOUT_MS / 1000}s)"
                    ).copy(overall = HidOverallStatus.Failure(message))
                }
            }
        }
        timeoutRunnable = runnable
        mainHandler.postDelayed(runnable, CHECK_TIMEOUT_MS)
        Log.d(TAG, "Timeout scheduled: ${CHECK_TIMEOUT_MS}ms for check #$checkId")
    }

    private fun saveLastDevice(name: String, address: String) {
        prefs.edit()
            .putString(KEY_LAST_NAME, name)
            .putString(KEY_LAST_ADDRESS, address)
            .apply()
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice?): String {
        if (device == null) return "Unknown device"
        return try {
            device.name?.takeIf { it.isNotBlank() } ?: device.address
        } catch (_: SecurityException) {
            device.address
        }
    }

    private fun cancelTimeout() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
    }

    private fun cancelUnregisterFallback() {
        unregisterFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        unregisterFallbackRunnable = null
    }

    private fun elapsedMs(): Long {
        return if (registerStartElapsedMs == 0L) 0L else SystemClock.elapsedRealtime() - registerStartElapsedMs
    }

    private fun sleepQuietly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private fun setState(newState: HidUiState) {
        uiState = newState
        listener?.invoke(newState)
    }

    private fun updateState(transform: HidUiState.() -> HidUiState) {
        setState(uiState.transform())
    }

    @SuppressLint("MissingPermission")
    fun release() {
        Log.i(TAG, "release(): releasing HID registration and connection")
        cancelTimeout()
        cancelUnregisterFallback()
        discoverableEndRunnable?.let { mainHandler.removeCallbacks(it) }
        discoverableEndRunnable = null
        awaitingUnregisterForRetry = false
        isRegisterInProgress = false
        currentWaitingStage = null
        pendingConnectAddress = null

        val device = hidDevice
        val adapter = bluetoothAdapter
        hidDevice = null
        activeDevice = null
        targetDeviceAddress = null

        if (device != null) {
            if (isRegistered) {
                try {
                    val res = device.unregisterApp()
                    Log.i(TAG, "release(): unregisterApp() returned $res")
                } catch (e: Exception) {
                    Log.w(TAG, "release(): unregisterApp() failed", e)
                }
                isRegistered = false
            }
            if (adapter != null) {
                try {
                    adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, device)
                } catch (e: Exception) {
                    Log.w(TAG, "release(): closeProfileProxy() failed", e)
                }
            }
        }
        senderExecutor.shutdownNow()
    }

    companion object {
        const val TAG = "BoxRemoteHID"
        private const val PREFS_NAME = "boxremote_prefs"
        private const val KEY_LAST_NAME = "last_device_name"
        private const val KEY_LAST_ADDRESS = "last_device_address"

        private const val CHECK_TIMEOUT_MS = 15_000L
        private const val UNREGISTER_WAIT_MS = 1_200L
        private const val KEY_HOLD_MS = 28L
        private const val TEXT_KEY_HOLD_MS = 18L
        private const val TEXT_KEY_GAP_MS = 20L
        private const val MOUSE_CLICK_HOLD_MS = 22L
    }
}

/**
 * Process-scoped holder keeping one [HidController] registration and connection alive
 * across tab switches, recompositions, permission dialogs, and configuration changes.
 */
object HidControllerHolder {
    @Volatile
    private var instance: HidController? = null

    fun get(context: Context): HidController {
        return instance ?: synchronized(this) {
            instance ?: HidController(context.applicationContext).also { instance = it }
        }
    }

    fun release() {
        synchronized(this) {
            instance?.release()
            instance = null
        }
    }
}
