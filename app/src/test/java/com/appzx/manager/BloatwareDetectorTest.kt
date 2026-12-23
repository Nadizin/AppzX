package com.appzx.manager

import com.appzx.manager.data.AppCategory
import com.appzx.manager.data.BloatwareDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class BloatwareDetectorTest {

    @Test
    fun userInstalledApp_isClassifiedAsUser() {
        val (category, _) = BloatwareDetector.classify(
            packageName = "org.telegram.messenger",
            isSystemApp = false,
            isUpdatedSystemApp = false,
            sourceDir = "/data/app/org.telegram.messenger/base.apk",
            isLaunchable = true
        )
        assertEquals(AppCategory.USER, category)
    }

    @Test
    fun coreAndroidPackages_areAlwaysClassifiedAsSystem() {
        val corePackages = listOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.vending",
            "com.google.android.gms"
        )
        corePackages.forEach { pkg ->
            val (category, _) = BloatwareDetector.classify(
                packageName = pkg,
                isSystemApp = true,
                isUpdatedSystemApp = false,
                sourceDir = "/system/priv-app/core/base.apk",
                isLaunchable = false
            )
            assertEquals("Expected SYSTEM for $pkg", AppCategory.SYSTEM, category)
        }
    }

    @Test
    fun knownBloatwarePackages_areClassifiedAsBloatware() {
        val bloatPackages = listOf(
            "com.facebook.system",
            "com.facebook.appmanager",
            "com.facebook.services",
            "com.miui.analytics",
            "com.miui.msa.global",
            "com.samsung.android.bixby.agent",
            "com.samsung.android.arzone",
            "com.claro.minhaclaro",
            "com.netflix.partner.activation",
            "com.aura.oobe.motorola"
        )
        bloatPackages.forEach { pkg ->
            val (category, _) = BloatwareDetector.classify(
                packageName = pkg,
                isSystemApp = true,
                isUpdatedSystemApp = false,
                sourceDir = "/system/app/sample/base.apk",
                isLaunchable = true
            )
            assertEquals("Expected BLOATWARE for $pkg", AppCategory.BLOATWARE, category)
        }
    }

    @Test
    fun preloadedThirdPartySystemApp_isClassifiedAsBloatware() {
        val (category, _) = BloatwareDetector.classify(
            packageName = "com.shopee.br",
            isSystemApp = true,
            isUpdatedSystemApp = true,
            sourceDir = "/data/app/com.shopee.br/base.apk",
            isLaunchable = true
        )
        assertEquals(AppCategory.BLOATWARE, category)
    }

    @Test
    fun genericSystemApp_isClassifiedAsSystem() {
        val (category, _) = BloatwareDetector.classify(
            packageName = "com.oem.hardware.thermalservice",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            sourceDir = "/vendor/app/thermal/base.apk",
            isLaunchable = false
        )
        assertEquals(AppCategory.SYSTEM, category)
    }
}
