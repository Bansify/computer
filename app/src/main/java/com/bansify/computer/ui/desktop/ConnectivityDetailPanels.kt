package com.bansify.computer.ui.desktop

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.computer.data.repository.BluetoothDeviceEntry
import com.bansify.computer.data.repository.BluetoothDeviceKind
import com.bansify.computer.data.repository.ConnectivityController
import com.bansify.computer.data.repository.WifiNetworkEntry
import com.bansify.computer.service.SystemPermissionsHelper
import com.bansify.computer.ui.theme.WinSuccessGreen

@Composable
fun WifiDetailPanel(
    controller: ConnectivityController,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val wifi by controller.wifiState.collectAsStateWithLifecycle()
    var selectedNetworkForConnect by remember { mutableStateOf<WifiNetworkEntry?>(null) }
    var passwordInput by remember { mutableStateOf("") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            controller.startWifiScan()
        } else {
            controller.refreshWifiStatus()
        }
    }

    LaunchedEffect(Unit) {
        controller.refreshWifiStatus()
        if (wifi.isEnabled && SystemPermissionsHelper.hasWifiScanPermission(context)) {
            controller.startWifiScan()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wifi_detail_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Wi-Fi",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Switch(
                checked = wifi.isEnabled,
                onCheckedChange = { controller.toggleWifi(it) },
                modifier = Modifier.testTag("wifi_detail_switch")
            )
        }

        // Active Connection Details Card
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (wifi.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = if (wifi.isConnected) WinSuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                wifi.isEthernet -> "Ethernet Connected"
                                wifi.isConnected && wifi.connectedSsid.isNotBlank() -> wifi.connectedSsid
                                wifi.isConnected -> "Wi-Fi Connected"
                                wifi.isEnabled -> "Not connected"
                                else -> "Wi-Fi is turned off"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (wifi.isConnected) {
                        Text(
                            text = "Connected",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = WinSuccessGreen
                        )
                    }
                }
                if (wifi.isConnected) {
                    val band = when {
                        wifi.frequencyMhz >= 5000 -> "5 GHz"
                        wifi.frequencyMhz >= 2400 -> "2.4 GHz"
                        else -> ""
                    }
                    val details = buildList {
                        if (wifi.ipAddress.isNotBlank()) add("IP ${wifi.ipAddress}")
                        if (wifi.linkSpeedMbps > 0) add("${wifi.linkSpeedMbps} Mbps")
                        if (band.isNotBlank()) add(band)
                        if (wifi.rssiDbm > -100) add("${wifi.rssiDbm} dBm")
                    }.joinToString(" • ")
                    if (details.isNotBlank()) {
                        Text(
                            text = details,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Scan / System Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    if (SystemPermissionsHelper.hasWifiScanPermission(context)) {
                        controller.startWifiScan()
                    } else {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                },
                modifier = Modifier.weight(1f).testTag("wifi_scan_button")
            ) {
                if (wifi.isScanning) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (wifi.isScanning) "Scanning..." else "Scan Wi-Fi", maxLines = 1)
            }
            OutlinedButton(
                onClick = { controller.openSystemWifiSettings() },
                modifier = Modifier.testTag("wifi_system_settings_btn")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("More", maxLines = 1)
            }
        }

        if (!wifi.statusMessage.isNullOrBlank()) {
            Text(
                text = wifi.statusMessage!!,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Nearby Wi-Fi Networks List
        if (!wifi.isEnabled) {
            Text(
                text = "Turn Wi-Fi on to view and connect to nearby networks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (!SystemPermissionsHelper.hasWifiScanPermission(context)) {
            Text(
                text = "Tap 'Scan Wi-Fi' and allow Location permission so Android can show nearby Wi-Fi network names.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (wifi.availableNetworks.isEmpty()) {
            Text(
                text = if (wifi.isScanning) "Searching for nearby Wi-Fi networks..." else "No nearby Wi-Fi networks found. Tap Scan Wi-Fi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                wifi.availableNetworks.forEach { net ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (net.isConnected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .clickable {
                                if (!net.isConnected) {
                                    if (net.isSecured) {
                                        passwordInput = ""
                                        selectedNetworkForConnect = net
                                    } else {
                                        controller.connectToWifi(net.ssid, "", false)
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = if (net.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = net.ssid,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val bandTag = if (net.frequencyMhz >= 5000) "5G" else "2.4G"
                            Text(
                                text = "${net.securityLabel} • $bandTag • ${net.signalLevel}/4 bars",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (net.isConnected) {
                            Text(
                                text = "Connected",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = WinSuccessGreen
                            )
                        } else {
                            Icon(
                                imageVector = if (net.isSecured) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = net.securityLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    selectedNetworkForConnect?.let { net ->
        AlertDialog(
            onDismissRequest = { selectedNetworkForConnect = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Connect to ${net.ssid}", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter Wi-Fi password (${net.securityLabel}):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        placeholder = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.connectToWifi(net.ssid, passwordInput, true)
                        selectedNetworkForConnect = null
                    },
                    enabled = passwordInput.length >= 8
                ) { Text("Connect") }
            },
            dismissButton = {
                TextButton(onClick = { selectedNetworkForConnect = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun BluetoothDetailPanel(
    controller: ConnectivityController,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val bt by controller.bluetoothState.collectAsStateWithLifecycle()

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            controller.refreshBluetoothStatus()
            if (bt.isEnabled) {
                controller.startBluetoothDiscovery()
            }
        }
    }

    LaunchedEffect(Unit) {
        controller.refreshBluetoothStatus()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bluetooth_detail_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column {
                    Text(
                        text = "Bluetooth",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (bt.adapterName.isNotBlank()) {
                        Text(
                            text = bt.adapterName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Switch(
                checked = bt.isEnabled,
                enabled = bt.isSupported,
                onCheckedChange = { enable ->
                    if (!SystemPermissionsHelper.hasBluetoothConnectPermission(context)) {
                        btPermissionLauncher.launch(SystemPermissionsHelper.requiredBluetoothPermissions())
                    } else {
                        controller.toggleBluetooth(enable)
                    }
                },
                modifier = Modifier.testTag("bluetooth_detail_switch")
            )
        }

        // Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (!SystemPermissionsHelper.hasBluetoothScanPermission(context) ||
                        !SystemPermissionsHelper.hasBluetoothConnectPermission(context)
                    ) {
                        btPermissionLauncher.launch(SystemPermissionsHelper.requiredBluetoothPermissions())
                    } else if (bt.isScanning) {
                        controller.stopBluetoothDiscovery()
                    } else {
                        controller.startBluetoothDiscovery()
                    }
                },
                enabled = bt.isSupported && bt.isEnabled,
                modifier = Modifier.weight(1f).testTag("bluetooth_scan_button")
            ) {
                if (bt.isScanning) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (bt.isScanning) "Stop Scan" else "Scan Devices", maxLines = 1)
            }
            OutlinedButton(
                onClick = { controller.openSystemBluetoothSettings() },
                modifier = Modifier.testTag("bluetooth_system_settings_btn")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("More", maxLines = 1)
            }
        }

        if (!bt.statusMessage.isNullOrBlank()) {
            Text(
                text = bt.statusMessage!!,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (!bt.isSupported) {
            Text(
                text = "Bluetooth hardware is not available on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (!bt.isEnabled) {
            Text(
                text = "Turn Bluetooth on to connect wireless keyboards, mice, speakers, or headphones.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Paired Devices (${bt.pairedDevices.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (bt.pairedDevices.isEmpty()) {
                    Text(
                        text = if (!SystemPermissionsHelper.hasBluetoothConnectPermission(context))
                            "Grant Bluetooth permission to list paired devices."
                        else "No paired devices yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    bt.pairedDevices.forEach { dev ->
                        BluetoothDeviceRow(
                            device = dev,
                            onPrimaryClick = { controller.connectOrOpenBluetoothDevice(dev.address) },
                            onUnpair = { controller.unpairDevice(dev.address) }
                        )
                    }
                }

                if (bt.discoveredDevices.isNotEmpty() || bt.isScanning) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Available Nearby (${bt.discoveredDevices.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (bt.discoveredDevices.isEmpty()) {
                        Text(
                            text = "Searching for nearby Bluetooth accessories...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        bt.discoveredDevices.forEach { dev ->
                            BluetoothDeviceRow(
                                device = dev,
                                onPrimaryClick = { controller.pairDevice(dev.address) },
                                onUnpair = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BluetoothDeviceRow(
    device: BluetoothDeviceEntry,
    onPrimaryClick: () -> Unit,
    onUnpair: (() -> Unit)?
) {
    val icon = when (device.kind) {
        BluetoothDeviceKind.AUDIO -> Icons.Rounded.Headphones
        BluetoothDeviceKind.PERIPHERAL -> Icons.Rounded.Keyboard
        BluetoothDeviceKind.PHONE -> Icons.Rounded.PhoneAndroid
        BluetoothDeviceKind.COMPUTER -> Icons.Rounded.Computer
        BluetoothDeviceKind.OTHER -> if (device.isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (device.isConnected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .clickable(onClick = onPrimaryClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (device.isConnected) WinSuccessGreen else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    device.isConnected -> "Connected"
                    device.isBonded -> "Paired • Click to connect"
                    else -> "Available • Click to pair"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (device.isConnected) WinSuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onUnpair != null) {
            IconButton(onClick = onUnpair, modifier = Modifier.size(26.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Unpair ${device.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
