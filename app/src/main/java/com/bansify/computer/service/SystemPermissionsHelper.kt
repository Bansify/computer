package com.bansify.computer.service

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks the most recently used external (non-Bansify) Android app so the bottom-right
 * corner Home <-> Last App switch button works cleanly across Android apps and the desktop.
 */
object LastAppTracker {
    private val ignoredPackages = setOf(
        "com.bansify.computer",
        "com.android.systemui",
        "android",
        "com.google.android.inputmethod.latin",
        "com.android.inputmethod.latin",
        "com.google.android.leanbacklauncher.recommendations"
    )

    private val _lastExternalPackage = MutableStateFlow<String?>(null)
    val lastExternalPackage: StateFlow<String?> = _lastExternalPackage.asStateFlow()

    private val _lastExternalLabel = MutableStateFlow<String?>(null)
    val lastExternalLabel: StateFlow<String?> = _lastExternalLabel.asStateFlow()

    @Volatile
    var currentForegroundPackage: String? = null
        private set

    fun recordForegroundPackage(context: Context, packageName: String?) {
        if (packageName.isNullOrBlank()) return
        currentForegroundPackage = packageName
        if (packageName == context.packageName || packageName in ignoredPackages) return
        if (packageName.contains("inputmethod", ignoreCase = true) ||
            packageName.contains("keyboard", ignoreCase = true)
        ) return

        val pm = context.packageManager
        val launchable = pm.getLeanbackLaunchIntentForPackage(packageName) != null ||
            pm.getLaunchIntentForPackage(packageName) != null
        if (!launchable) return

        _lastExternalPackage.value = packageName
        val label = runCatching {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: packageName
        _lastExternalLabel.value = label
    }

    fun recordLaunchedExternalApp(context: Context, packageName: String) {
        if (packageName.isBlank() || packageName == context.packageName) return
        _lastExternalPackage.value = packageName
        val label = runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: packageName
        _lastExternalLabel.value = label
    }
}

/**
 * Centralized permission inspection, Settings deep-link intents, and hardware brightness helpers
 * for Android TV / Set-Top Boxes and desktop-mode devices.
 */
object SystemPermissionsHelper {

    fun canDrawOverlays(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val direct = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        if (direct) return true
        // On AOSP Android 11 / Android TV boxes, Settings.canDrawOverlays() can lag or report false
        // even after SYSTEM_ALERT_WINDOW is granted via Settings or AppOps. Verify AppOps directly.
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return@runCatching false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun openOverlayPermissionSettings(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                add(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri))
                add(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            }
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstWorking(context, candidates)
    }

    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun openAllFilesAccessSettings(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkgUri))
                add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstWorking(context, candidates)
    }

    fun canWriteSystemSettings(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        } else {
            true
        }

    fun openWriteSettingsPermission(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                add(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkgUri))
                add(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS))
            }
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstWorking(context, candidates)
    }

    fun hasWifiScanPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun hasBluetoothConnectPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun hasBluetoothScanPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }

    fun requiredBluetoothPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    @Volatile
    private var observedMaxSystemBrightnessRaw: Int = 255

    private fun readMaxSystemBrightnessRaw(context: Context): Int {
        val currentRaw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrNull()
        if (currentRaw != null && currentRaw > observedMaxSystemBrightnessRaw) {
            observedMaxSystemBrightnessRaw = currentRaw
        }
        val resId = context.resources.getIdentifier(
            "config_screenBrightnessSettingMaximum",
            "integer",
            "android"
        )
        if (resId != 0) {
            val configMax = runCatching { context.resources.getInteger(resId) }.getOrNull()
            if (configMax != null && configMax > observedMaxSystemBrightnessRaw) {
                observedMaxSystemBrightnessRaw = configMax
            }
        }
        return observedMaxSystemBrightnessRaw.coerceAtLeast(255)
    }

    fun readSystemBrightnessPercent(context: Context): Int? = runCatching {
        val maxRaw = readMaxSystemBrightnessRaw(context)
        val raw = Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS
        )
        ((raw * 100) / maxRaw).coerceIn(10, 100)
    }.getOrNull()

    fun writeSystemBrightnessPercent(context: Context, percent: Int): Boolean {
        if (!canWriteSystemSettings(context)) return false
        val maxRaw = readMaxSystemBrightnessRaw(context)
        val clamped = percent.coerceIn(15, 100)
        val rawValue = if (clamped >= 100) {
            maxRaw
        } else {
            ((clamped * maxRaw) / 100).coerceIn(12, maxRaw)
        }
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                rawValue
            )
            true
        }.getOrDefault(false)
    }

    private fun launchFirstWorking(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            val ok = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }
}
