package com.appzx.manager

import com.appzx.manager.data.AppCategory
import com.appzx.manager.data.BloatwareDetectionOptions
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

    @Test
    fun customBloatwareRules_markMatchingPackagesAsBloatware() {
        val options = BloatwareDetectionOptions(
            customBloatwareRules = setOf("com.example.promo", "com.partner.ads.*")
        )
        val (exactCategory, _) = BloatwareDetector.classify(
            packageName = "com.example.promo",
            isSystemApp = false,
            isUpdatedSystemApp = false,
            sourceDir = "/data/app/com.example.promo/base.apk",
            isLaunchable = true,
            options = options
        )
        val (prefixCategory, _) = BloatwareDetector.classify(
            packageName = "com.partner.ads.banner",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            sourceDir = "/system/app/banner/base.apk",
            isLaunchable = false,
            options = options
        )
        assertEquals(AppCategory.BLOATWARE, exactCategory)
        assertEquals(AppCategory.BLOATWARE, prefixCategory)
    }

    @Test
    fun ignoredBloatwareRules_overrideKnownBloatwareDetection() {
        val options = BloatwareDetectionOptions(
            ignoredBloatwareRules = setOf("com.spotify.music", "com.samsung.android.scloud")
        )
        val (userCategory, _) = BloatwareDetector.classify(
            packageName = "com.spotify.music",
            isSystemApp = false,
            isUpdatedSystemApp = false,
            sourceDir = "/data/app/com.spotify.music/base.apk",
            isLaunchable = true,
            options = options
        )
        val (systemCategory, _) = BloatwareDetector.classify(
            packageName = "com.samsung.android.scloud",
            isSystemApp = true,
            isUpdatedSystemApp = true,
            sourceDir = "/system/priv-app/scloud/base.apk",
            isLaunchable = true,
            options = options
        )
        assertEquals(AppCategory.USER, userCategory)
        assertEquals(AppCategory.SYSTEM, systemCategory)
    }

    @Test
    fun disablingHeuristics_skipsPreloadedPartitionAndThirdPartyRules() {
        val options = BloatwareDetectionOptions(
            detectPreloadedPartitions = false,
            detectPreloadedThirdParty = false
        )
        val (partitionCategory, _) = BloatwareDetector.classify(
            packageName = "com.oem.custom.store",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            sourceDir = "/preload/app/store/base.apk",
            isLaunchable = true,
            options = options
        )
        val (thirdPartyCategory, _) = BloatwareDetector.classify(
            packageName = "com.shopee.br",
            isSystemApp = true,
            isUpdatedSystemApp = true,
            sourceDir = "/data/app/com.shopee.br/base.apk",
            isLaunchable = true,
            options = options
        )
        assertEquals(AppCategory.SYSTEM, partitionCategory)
        assertEquals(AppCategory.SYSTEM, thirdPartyCategory)
    }

    @Test
    fun coreSystemPackages_staySystemEvenWithCustomBloatwareRule() {
        val options = BloatwareDetectionOptions(
            customBloatwareRules = setOf("com.android.settings", "android")
        )
        val (category, _) = BloatwareDetector.classify(
            packageName = "com.android.settings",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            sourceDir = "/system/priv-app/Settings/base.apk",
            isLaunchable = true,
            options = options
        )
        assertEquals(AppCategory.SYSTEM, category)
    }
}
