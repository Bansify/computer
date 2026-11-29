package com.bansify.computer.data.repository

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.Settings
import com.bansify.computer.service.SystemPermissionsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.Inet4Address

data class WifiNetworkEntry(
    val ssid: String,
    val bssid: String,
    val signalLevel: Int, // 0..4
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val isSecured: Boolean,
    val securityLabel: String,
    val isConnected: Boolean
)

data class WifiStatusInfo(
    val isEnabled: Boolean = false,
    val isConnected: Boolean = false,
    val isEthernet: Boolean = false,
    val connectedSsid: String = "",
    val signalLevel: Int = 0,
    val rssiDbm: Int = -100,
    val linkSpeedMbps: Int = 0,
    val frequencyMhz: Int = 0,
    val ipAddress: String = "",
    val isScanning: Boolean = false,
    val statusMessage: String? = null,
    val availableNetworks: List<WifiNetworkEntry> = emptyList()
)

enum class BluetoothDeviceKind {
    AUDIO,
    PERIPHERAL,
    PHONE,
    COMPUTER,
    OTHER
}

data class BluetoothDeviceEntry(
    val name: String,
    val address: String,
    val isBonded: Boolean,
    val isConnected: Boolean,
    val kind: BluetoothDeviceKind
)

data class BluetoothStatusInfo(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val adapterName: String = "",
    val isScanning: Boolean = false,
    val statusMessage: String? = null,
    val pairedDevices: List<BluetoothDeviceEntry> = emptyList(),
    val discoveredDevices: List<BluetoothDeviceEntry> = emptyList()
)

/**
 * Real Android Wi-Fi and Bluetooth controller with live scanning, connection info,
 * toggling, pairing, and clean BroadcastReceiver lifecycle (only registered while panel is open).
 */
class ConnectivityController(private val context: Context) {

    private val appContext = context.applicationContext
    private val wifiManager: WifiManager? =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager: ConnectivityManager? =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val bluetoothManager: BluetoothManager? =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _wifiState = MutableStateFlow(WifiStatusInfo())
    val wifiState: StateFlow<WifiStatusInfo> = _wifiState.asStateFlow()

    private val _bluetoothState = MutableStateFlow(BluetoothStatusInfo())
    val bluetoothState: StateFlow<BluetoothStatusInfo> = _bluetoothState.asStateFlow()

    private val discoveredMap = linkedMapOf<String, BluetoothDeviceEntry>()
    private val activeConnectedAddresses = mutableSetOf<String>()
    private var receiverRegistered = false
    private var activeSpecifierCallback: ConnectivityManager.NetworkCallback? = null

    private val systemReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                WifiManager.WIFI_STATE_CHANGED_ACTION,
                WifiManager.NETWORK_STATE_CHANGED_ACTION -> {
                    refreshWifiStatus()
                }
                WifiManager.SCAN_RESULTS_AVAILABLE_ACTION -> {
                    _wifiState.update { it.copy(isScanning = false) }
                    refreshWifiStatus()
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    refreshBluetoothStatus()
                }
                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _bluetoothState.update { it.copy(isScanning = true, statusMessage = "Scanning for nearby devices...") }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _bluetoothState.update {
                        it.copy(
                            isScanning = false,
                            statusMessage = if (it.discoveredDevices.isEmpty()) "Scan finished" else null
                        )
                    }
                }
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && SystemPermissionsHelper.hasBluetoothConnectPermission(appContext)) {
                        runCatching {
                            val addr = device.address ?: return
                            val rawName = device.name?.takeIf { it.isNotBlank() } ?: return
                            if (device.bondState == BluetoothDevice.BOND_BONDED) return
                            discoveredMap[addr] = BluetoothDeviceEntry(
                                name = rawName,
                                address = addr,
                                isBonded = false,
                                isConnected = false,
                                kind = classifyBluetoothDevice(device)
                            )
                            _bluetoothState.update {
                                it.copy(discoveredDevices = discoveredMap.values.toList())
                            }
                        }
                    }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null) {
                        discoveredMap.remove(device.address)
                    }
                    refreshBluetoothStatus()
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.address?.let { activeConnectedAddresses.add(it) }
                    refreshBluetoothStatus()
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.address?.let { activeConnectedAddresses.remove(it) }
                    refreshBluetoothStatus()
                }
            }
        }
    }

    fun startObserving() {
        refreshWifiStatus()
        refreshBluetoothStatus()
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(systemReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                appContext.registerReceiver(systemReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    fun stopObserving() {
        stopBluetoothDiscovery()
        if (!receiverRegistered) return
        runCatching { appContext.unregisterReceiver(systemReceiver) }
        receiverRegistered = false
    }

    // ==================== WI-FI ====================

    @SuppressLint("MissingPermission")
    fun refreshWifiStatus() {
        val wm = wifiManager
        val cm = connectivityManager
        val isEnabled = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)

        val activeNetwork = runCatching { cm?.activeNetwork }.getOrNull()
        val caps = runCatching { cm?.getNetworkCapabilities(activeNetwork) }.getOrNull()
        val hasWifiTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

        var ssid = ""
        var rssi = -100
        var signalLevel = 0
        var linkSpeed = 0
        var freq = 0

        runCatching {
            @Suppress("DEPRECATION")
            val info = wm?.connectionInfo
            if (info != null && info.networkId != -1) {
                val rawSsid = info.ssid?.removeSurrounding("\"") ?: ""
                if (rawSsid.isNotBlank() && !rawSsid.equals("<unknown ssid>", ignoreCase = true)) {
                    ssid = rawSsid
                }
                rssi = info.rssi
                @Suppress("DEPRECATION")
                signalLevel = WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
                linkSpeed = info.linkSpeed.coerceAtLeast(0)
                freq = info.frequency.coerceAtLeast(0)
            }
        }

        val ipAddress = runCatching {
            val props = cm?.getLinkProperties(activeNetwork)
            props?.linkAddresses
                ?.mapNotNull { it.address as? Inet4Address }
                ?.firstOrNull { !it.isLoopbackAddress }
                ?.hostAddress
                .orEmpty()
        }.getOrDefault("")

        val networks = if (isEnabled && SystemPermissionsHelper.hasWifiScanPermission(appContext)) {
            runCatching {
                @Suppress("DEPRECATION")
                val rawList = wm?.scanResults.orEmpty()
                val bestBySsid = linkedMapOf<String, WifiNetworkEntry>()
                for (sr in rawList) {
                    @Suppress("DEPRECATION")
                    val netSsid = sr.SSID?.trim().orEmpty()
                    if (netSsid.isBlank()) continue
                    @Suppress("DEPRECATION")
                    val level = WifiManager.calculateSignalLevel(sr.level, 5).coerceIn(0, 4)
                    val capStr = sr.capabilities.orEmpty()
                    val secured = capStr.contains("WPA", true) || capStr.contains("WEP", true) || capStr.contains("SAE", true)
                    val secLabel = when {
                        capStr.contains("WPA3", true) || capStr.contains("SAE", true) -> "WPA3"
                        capStr.contains("WPA2", true) -> "WPA2"
                        capStr.contains("WPA", true) -> "WPA"
                        capStr.contains("WEP", true) -> "WEP"
                        else -> "Open"
                    }
                    val existing = bestBySsid[netSsid]
                    if (existing == null || sr.level > existing.rssiDbm) {
                        bestBySsid[netSsid] = WifiNetworkEntry(
                            ssid = netSsid,
                            bssid = sr.BSSID.orEmpty(),
                            signalLevel = level,
                            rssiDbm = sr.level,
                            frequencyMhz = sr.frequency,
                            isSecured = secured,
                            securityLabel = secLabel,
                            isConnected = hasWifiTransport && ssid.isNotBlank() && netSsid == ssid
                        )
                    }
                }
                bestBySsid.values.sortedWith(
                    compareByDescending<WifiNetworkEntry> { it.isConnected }
                        .thenByDescending { it.rssiDbm }
                )
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        _wifiState.update { prev ->
            prev.copy(
                isEnabled = isEnabled,
                isConnected = hasWifiTransport || hasEthernet,
                isEthernet = hasEthernet,
                connectedSsid = ssid,
                signalLevel = signalLevel,
                rssiDbm = rssi,
                linkSpeedMbps = linkSpeed,
                frequencyMhz = freq,
                ipAddress = ipAddress,
                availableNetworks = networks
            )
        }
    }

    fun toggleWifi(enable: Boolean): String {
        val wm = wifiManager ?: return "Wi-Fi hardware not available"
        val changed = runCatching {
            @Suppress("DEPRECATION")
            wm.setWifiEnabled(enable)
        }.getOrDefault(false)
        if (changed) {
            refreshWifiStatus()
            val msg = if (enable) "Turning Wi-Fi on..." else "Turning Wi-Fi off..."
            _wifiState.update { it.copy(statusMessage = msg) }
            return msg
        }
        // Android 10+ restricts direct setWifiEnabled on non-system builds: open native Internet panel
        openSystemWifiPanel()
        val msg = "Opened Android Wi-Fi controls"
        _wifiState.update { it.copy(statusMessage = msg) }
        return msg
    }

    @SuppressLint("MissingPermission")
    fun startWifiScan(): Boolean {
        val wm = wifiManager ?: return false
        if (!wm.isWifiEnabled) {
            _wifiState.update { it.copy(statusMessage = "Turn Wi-Fi on to scan networks") }
            return false
        }
        if (!SystemPermissionsHelper.hasWifiScanPermission(appContext)) {
            _wifiState.update { it.copy(statusMessage = "Location permission needed to list Wi-Fi SSIDs") }
            return false
        }
        _wifiState.update { it.copy(isScanning = true, statusMessage = "Scanning nearby networks...") }
        @Suppress("DEPRECATION")
        val started = runCatching { wm.startScan() }.getOrDefault(false)
        if (!started) {
            // Even when Android throttles startScan(), cached scanResults are still readable
            _wifiState.update { it.copy(isScanning = false, statusMessage = "Showing latest Wi-Fi scan") }
        }
        refreshWifiStatus()
        return started
    }

    @SuppressLint("MissingPermission")
    fun connectToWifi(ssid: String, password: String, isSecured: Boolean): String {
        val wm = wifiManager ?: return "Wi-Fi unavailable"
        if (ssid.isBlank()) return "Invalid SSID"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // 1. Add system Wi-Fi suggestion so Android remembers it
            runCatching {
                val sugBuilder = WifiNetworkSuggestion.Builder().setSsid(ssid)
                if (isSecured && password.isNotEmpty()) {
                    sugBuilder.setWpa2Passphrase(password)
                }
                wm.addNetworkSuggestions(listOf(sugBuilder.build()))
            }
            // 2. Request immediate connection via WifiNetworkSpecifier
            val specOk = runCatching {
                val specBuilder = WifiNetworkSpecifier.Builder().setSsid(ssid)
                if (isSecured && password.isNotEmpty()) {
                    specBuilder.setWpa2Passphrase(password)
                }
                val request = NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .setNetworkSpecifier(specBuilder.build())
                    .build()
                activeSpecifierCallback?.let { prev ->
                    runCatching { connectivityManager?.unregisterNetworkCallback(prev) }
                }
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: android.net.Network) {
                        _wifiState.update { it.copy(statusMessage = "Connected to $ssid") }
                        refreshWifiStatus()
                    }
                    override fun onUnavailable() {
                        _wifiState.update { it.copy(statusMessage = "Could not connect to $ssid — check password") }
                    }
                }
                activeSpecifierCallback = callback
                connectivityManager?.requestNetwork(request, callback)
                true
            }.getOrDefault(false)

            val msg = if (specOk) "Connecting to $ssid..." else "Saved $ssid suggestion — confirm in system prompt"
            _wifiState.update { it.copy(statusMessage = msg) }
            return msg
        } else {
            @Suppress("DEPRECATION")
            val ok = runCatching {
                val cfg = WifiConfiguration().apply {
                    SSID = "\"$ssid\""
                    if (isSecured && password.isNotEmpty()) {
                        preSharedKey = "\"$password\""
                    } else {
                        allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
                    }
                }
                val netId = wm.addNetwork(cfg)
                if (netId != -1) {
                    wm.disconnect()
                    wm.enableNetwork(netId, true)
                    wm.reconnect()
                    true
                } else false
            }.getOrDefault(false)
            val msg = if (ok) "Connecting to $ssid..." else "Failed to add $ssid — opening Wi-Fi settings"
            _wifiState.update { it.copy(statusMessage = msg) }
            if (!ok) openSystemWifiSettings()
            return msg
        }
    }

    fun openSystemWifiPanel() {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
                add(Intent(Settings.Panel.ACTION_WIFI))
            }
            add(Intent(Settings.ACTION_WIFI_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        launchFirst(candidates)
    }

    fun openSystemWifiSettings() {
        launchFirst(listOf(Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_SETTINGS)))
    }

    // ==================== BLUETOOTH ====================

    @SuppressLint("MissingPermission")
    fun refreshBluetoothStatus() {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _bluetoothState.value = BluetoothStatusInfo(isSupported = false)
            return
        }
        val canRead = SystemPermissionsHelper.hasBluetoothConnectPermission(appContext)
        val enabled = runCatching { adapter.isEnabled }.getOrDefault(false)
        val adapterName = if (canRead) {
            runCatching { adapter.name.orEmpty() }.getOrDefault("")
        } else ""

        // Inspect currently connected profiles if available
        if (enabled && canRead) {
            runCatching {
                val connectedGatt = bluetoothManager?.getConnectedDevices(BluetoothProfile.GATT).orEmpty()
                connectedGatt.forEach { d -> d.address?.let { activeConnectedAddresses.add(it) } }
            }
        }

        val paired = if (enabled && canRead) {
            runCatching {
                adapter.bondedDevices.orEmpty().map { dev ->
                    val isConn = isDeviceConnected(dev)
                    BluetoothDeviceEntry(
                        name = dev.name?.takeIf { it.isNotBlank() } ?: dev.address,
                        address = dev.address,
                        isBonded = true,
                        isConnected = isConn,
                        kind = classifyBluetoothDevice(dev)
                    )
                }.sortedWith(
                    compareByDescending<BluetoothDeviceEntry> { it.isConnected }
                        .thenBy { it.name.lowercase() }
                )
            }.getOrDefault(emptyList())
        } else emptyList()

        _bluetoothState.update { prev ->
            prev.copy(
                isSupported = true,
                isEnabled = enabled,
                adapterName = adapterName,
                pairedDevices = paired,
                discoveredDevices = if (enabled) discoveredMap.values.filterNot { d ->
                    paired.any { it.address == d.address }
                } else emptyList()
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun isDeviceConnected(device: BluetoothDevice): Boolean {
        if (device.address in activeConnectedAddresses) return true
        return runCatching {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) == true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun toggleBluetooth(enable: Boolean): String {
        val adapter = bluetoothAdapter ?: return "Bluetooth hardware not available"
        if (!SystemPermissionsHelper.hasBluetoothConnectPermission(appContext)) {
            _bluetoothState.update { it.copy(statusMessage = "Bluetooth permission required") }
            return "Bluetooth permission required"
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val ok = runCatching {
                @Suppress("DEPRECATION")
                if (enable) adapter.enable() else adapter.disable()
            }.getOrDefault(false)
            if (ok) {
                val msg = if (enable) "Turning Bluetooth on..." else "Turning Bluetooth off..."
                _bluetoothState.update { it.copy(statusMessage = msg) }
                refreshBluetoothStatus()
                return msg
            }
        }
        // Android 13+ or restricted TV ROMs: request via system Intent
        if (enable) {
            launchFirst(
                listOf(
                    Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                )
            )
        } else {
            openSystemBluetoothSettings()
        }
        val msg = "Opened Bluetooth settings"
        _bluetoothState.update { it.copy(statusMessage = msg) }
        return msg
    }

    @SuppressLint("MissingPermission")
    fun startBluetoothDiscovery(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        if (!adapter.isEnabled) {
            _bluetoothState.update { it.copy(statusMessage = "Turn Bluetooth on to scan devices") }
            return false
        }
        if (!SystemPermissionsHelper.hasBluetoothScanPermission(appContext) ||
            !SystemPermissionsHelper.hasBluetoothConnectPermission(appContext)
        ) {
            _bluetoothState.update { it.copy(statusMessage = "Grant Bluetooth scan permission to discover devices") }
            return false
        }
        discoveredMap.clear()
        runCatching { if (adapter.isDiscovering) adapter.cancelDiscovery() }
        val ok = runCatching { adapter.startDiscovery() }.getOrDefault(false)
        _bluetoothState.update {
            it.copy(
                isScanning = ok,
                discoveredDevices = emptyList(),
                statusMessage = if (ok) "Scanning for Bluetooth devices..." else "Could not start scan"
            )
        }
        return ok
    }

    @SuppressLint("MissingPermission")
    fun stopBluetoothDiscovery() {
        val adapter = bluetoothAdapter ?: return
        if (!SystemPermissionsHelper.hasBluetoothScanPermission(appContext)) return
        runCatching {
            if (adapter.isDiscovering) adapter.cancelDiscovery()
        }
        _bluetoothState.update { it.copy(isScanning = false) }
    }

    @SuppressLint("MissingPermission")
    fun pairDevice(address: String): String {
        val adapter = bluetoothAdapter ?: return "Bluetooth unavailable"
        if (!SystemPermissionsHelper.hasBluetoothConnectPermission(appContext)) return "Permission required"
        stopBluetoothDiscovery()
        val ok = runCatching {
            val device = adapter.getRemoteDevice(address)
            device.createBond()
        }.getOrDefault(false)
        val msg = if (ok) "Pairing requested — confirm prompt if shown" else "Could not start pairing"
        _bluetoothState.update { it.copy(statusMessage = msg) }
        return msg
    }

    @SuppressLint("MissingPermission")
    fun unpairDevice(address: String): String {
        val adapter = bluetoothAdapter ?: return "Bluetooth unavailable"
        if (!SystemPermissionsHelper.hasBluetoothConnectPermission(appContext)) return "Permission required"
        val ok = runCatching {
            val device = adapter.getRemoteDevice(address)
            val method = device.javaClass.getMethod("removeBond")
            (method.invoke(device) as? Boolean) == true
        }.getOrDefault(false)
        if (ok) activeConnectedAddresses.remove(address)
        refreshBluetoothStatus()
        val msg = if (ok) "Device unpaired" else "Use Android Bluetooth Settings to forget device"
        _bluetoothState.update { it.copy(statusMessage = msg) }
        return msg
    }

    @SuppressLint("MissingPermission")
    fun connectOrOpenBluetoothDevice(address: String): String {
        val adapter = bluetoothAdapter ?: return "Bluetooth unavailable"
        if (!SystemPermissionsHelper.hasBluetoothConnectPermission(appContext)) return "Permission required"
        val device = runCatching { adapter.getRemoteDevice(address) }.getOrNull()
            ?: return "Device not found"
        // Try A2DP audio proxy connection first; fall back cleanly to Android Bluetooth settings
        val proxyRequested = runCatching {
            adapter.getProfileProxy(
                appContext,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                        runCatching {
                            val connectMethod = proxy?.javaClass?.getMethod("connect", BluetoothDevice::class.java)
                            connectMethod?.invoke(proxy, device)
                        }
                        runCatching { adapter.closeProfileProxy(profile, proxy) }
                    }
                    override fun onServiceDisconnected(profile: Int) = Unit
                },
                BluetoothProfile.A2DP
            )
        }.getOrDefault(false)
        if (!proxyRequested) {
            openSystemBluetoothSettings()
        }
        val msg = "Connecting to ${device.name ?: address}..."
        _bluetoothState.update { it.copy(statusMessage = msg) }
        return msg
    }

    fun openSystemBluetoothSettings() {
        launchFirst(listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), Intent(Settings.ACTION_SETTINGS)))
    }

    @SuppressLint("MissingPermission")
    private fun classifyBluetoothDevice(device: BluetoothDevice): BluetoothDeviceKind {
        val major = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
        return when (major) {
            BluetoothClass.Device.Major.AUDIO_VIDEO -> BluetoothDeviceKind.AUDIO
            BluetoothClass.Device.Major.PERIPHERAL -> BluetoothDeviceKind.PERIPHERAL
            BluetoothClass.Device.Major.PHONE -> BluetoothDeviceKind.PHONE
            BluetoothClass.Device.Major.COMPUTER -> BluetoothDeviceKind.COMPUTER
            else -> BluetoothDeviceKind.OTHER
        }
    }

    private fun launchFirst(intents: List<Intent>) {
        for (intent in intents) {
            val ok = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return
        }
    }
}
