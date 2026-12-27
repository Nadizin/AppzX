package com.appzx.manager.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object AppRepository {

    suspend fun loadInstalledApps(
        context: Context,
        detectionOptions: BloatwareDetectionOptions = BloatwareDetectionOptions()
    ): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages: List<PackageInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }

            packages.mapNotNull { packageInfo ->
                val appInfo = packageInfo.applicationInfo ?: return@mapNotNull null
                val pkgName = packageInfo.packageName ?: return@mapNotNull null

                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystemApp = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val isLaunchable = pm.getLaunchIntentForPackage(pkgName) != null

                val (category, reason) = BloatwareDetector.classify(
                    packageName = pkgName,
                    isSystemApp = isSystemApp,
                    isUpdatedSystemApp = isUpdatedSystemApp,
                    sourceDir = appInfo.sourceDir,
                    isLaunchable = isLaunchable,
                    options = detectionOptions
                )

                val label = runCatching {
                    appInfo.loadLabel(pm).toString().trim()
                }.getOrDefault(pkgName).ifEmpty { pkgName }

                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.versionCode.toLong()
                }

                val versionName = packageInfo.versionName?.takeIf { it.isNotBlank() } ?: "—"
                val sizeBytes = computeApkSize(appInfo)
                val installerLabel = resolveInstallerLabel(pm, pkgName, isSystemApp)

                InstalledAppInfo(
                    name = label,
                    packageName = pkgName,
                    versionName = versionName,
                    versionCode = versionCode,
                    category = category,
                    categoryReason = reason,
                    isSystemApp = isSystemApp,
                    isUpdatedSystemApp = isUpdatedSystemApp,
                    isEnabled = appInfo.enabled,
                    canLaunch = isLaunchable,
                    sizeBytes = sizeBytes,
                    firstInstallTime = packageInfo.firstInstallTime,
                    lastUpdateTime = packageInfo.lastUpdateTime,
                    targetSdk = appInfo.targetSdkVersion,
                    installerLabel = installerLabel,
                    sourceDir = appInfo.sourceDir
                )
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        }

    private fun computeApkSize(appInfo: ApplicationInfo): Long {
        return try {
            var total = 0L
            appInfo.sourceDir?.let { path ->
                val file = File(path)
                if (file.exists()) total += file.length()
            }
            appInfo.splitSourceDirs?.forEach { splitPath ->
                val file = File(splitPath)
                if (file.exists()) total += file.length()
            }
            total
        } catch (_: SecurityException) {
            0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun resolveInstallerLabel(
        pm: PackageManager,
        packageName: String,
        isSystemApp: Boolean
    ): String {
        val installerPackage = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()

        return when {
            installerPackage == "com.android.vending" -> "Google Play"
            installerPackage == "com.sec.android.app.samsungapps" -> "Galaxy Store"
            installerPackage == "com.amazon.venezia" -> "Amazon Appstore"
            installerPackage == "com.xiaomi.mipicks" -> "GetApps"
            installerPackage == null && isSystemApp -> "Pré-instalado"
            installerPackage == null -> "Instalação externa"
            else -> "Instalação externa"
        }
    }
}

object AppIconCache {
    private const val ICON_SIZE_PX = 128
    private const val MAX_CACHE_ENTRIES = 160

    private val cache = LruCache<String, ImageBitmap>(MAX_CACHE_ENTRIES)

    fun getCached(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun loadIcon(context: Context, packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bitmap = drawable.toSquareBitmap(ICON_SIZE_PX)
                val imageBitmap = bitmap.asImageBitmap()
                cache.put(packageName, imageBitmap)
                imageBitmap
            }.getOrNull()
        }
    }

    private fun Drawable.toSquareBitmap(sizePx: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            return Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
        }
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return output
    }
}
