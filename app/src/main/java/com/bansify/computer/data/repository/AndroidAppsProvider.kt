package com.bansify.computer.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.bansify.computer.model.InstalledAndroidApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidAppsProvider(private val context: Context) {

    suspend fun loadInstalledApps(): List<InstalledAndroidApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val found = linkedMapOf<String, InstalledAndroidApp>()

        // Standard Android apps
        runCatching {
            val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val launcherActivities = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            for (info in launcherActivities) {
                runCatching {
                    val pkg = info.activityInfo?.packageName ?: return@runCatching
                    if (pkg == context.packageName || found.containsKey(pkg)) return@runCatching
                    found[pkg] = InstalledAndroidApp(
                        packageName = pkg,
                        label = runCatching { info.loadLabel(pm)?.toString() }.getOrNull()?.ifBlank { pkg } ?: pkg,
                        icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                        isTvApp = false
                    )
                }
            }
        }

        // Smart TV / Leanback apps
        runCatching {
            val tvIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            }
            val tvActivities = pm.queryIntentActivities(tvIntent, PackageManager.MATCH_ALL)
            for (info in tvActivities) {
                runCatching {
                    val pkg = info.activityInfo?.packageName ?: return@runCatching
                    if (pkg == context.packageName) return@runCatching
                    found[pkg] = InstalledAndroidApp(
                        packageName = pkg,
                        label = runCatching { info.loadLabel(pm)?.toString() }.getOrNull()?.ifBlank { pkg } ?: pkg,
                        icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                        isTvApp = true
                    )
                }
            }
        }

        found.values.sortedBy { it.label.lowercase() }
    }

    fun launchApp(packageName: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAndroidHomeSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAndroidSystemSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
