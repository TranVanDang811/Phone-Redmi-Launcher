package com.dang.launcher.data.local

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.dang.launcher.domain.model.AppSlot
import com.dang.launcher.domain.model.InstalledApp
import java.text.Collator
import java.util.Locale

sealed interface LaunchResult {
    data object Success : LaunchResult
    data object OpenAllApps : LaunchResult
    data class AppUnavailable(val slot: AppSlot, val reason: String) : LaunchResult
}

/**
 * Queries installed launchable applications and launches apps safely without
 * hardcoding device-specific package names.
 */
class InstalledAppsManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val ownPackageName: String = context.packageName

    fun getLaunchableApps(includeSystemApps: Boolean = true): List<InstalledApp> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = queryActivitiesCompat(intent)
        val collator = Collator.getInstance(Locale("vi", "VN"))

        return resolveInfos
            .asSequence()
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ownPackageName) return@mapNotNull null
                val appInfo = info.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                if (!includeSystemApps && isSystem) return@mapNotNull null
                val label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                    .ifEmpty { pkg }
                InstalledApp(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem
                )
            }
            .distinctBy { it.packageName }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
            .toList()
    }

    fun loadAppIcon(packageName: String): Drawable? = runCatching {
        packageManager.getApplicationIcon(packageName)
    }.getOrNull()

    fun launchPackage(packageName: String): Boolean {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false

        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun launchSlot(slot: AppSlot): LaunchResult {
        if (slot.iconIdentifier == "apps" && slot.packageName == null) {
            return LaunchResult.OpenAllApps
        }

        val explicitPackage = slot.packageName
        if (!explicitPackage.isNullOrBlank()) {
            return if (launchPackage(explicitPackage)) {
                LaunchResult.Success
            } else {
                LaunchResult.AppUnavailable(
                    slot = slot,
                    reason = "Ứng dụng \"${slot.label}\" không còn trên máy hoặc không thể khởi chạy."
                )
            }
        }

        val launched = when (slot.iconIdentifier) {
            "phone" -> startStandardIntent(Intent(Intent.ACTION_DIAL))
            "message" -> startStandardIntent(
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
            )
            "camera" -> startStandardIntent(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            "browser" -> startStandardIntent(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            )
            "store" -> startStandardIntent(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$ownPackageName"))
            )
            "gallery" -> launchByLabelKeywords(listOf("thư viện", "gallery", "ảnh", "photos"))
            "zalo" -> launchByLabelKeywords(listOf("zalo"))
            else -> false
        }

        return if (launched) {
            LaunchResult.Success
        } else {
            LaunchResult.AppUnavailable(
                slot = slot,
                reason = "Chưa tìm thấy ứng dụng phù hợp cho ô \"${slot.label}\". Bạn có thể chọn ứng dụng thay thế."
            )
        }
    }

    private fun startStandardIntent(intent: Intent): Boolean {
        val targetIntent = Intent(intent).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolved = resolveActivityCompat(targetIntent) ?: return false
        if (resolved.activityInfo?.packageName == ownPackageName) return false
        return runCatching {
            context.startActivity(targetIntent)
            true
        }.getOrDefault(false)
    }

    private fun launchByLabelKeywords(keywords: List<String>): Boolean {
        val apps = getLaunchableApps(includeSystemApps = true)
        val matched = apps.firstOrNull { app ->
            val normalized = app.label.lowercase(Locale.ROOT)
            keywords.any { kw -> normalized.contains(kw) }
        } ?: return false
        return launchPackage(matched.packageName)
    }

    private fun queryActivitiesCompat(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }
    }

    private fun resolveActivityCompat(intent: Intent): ResolveInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
    }
}
