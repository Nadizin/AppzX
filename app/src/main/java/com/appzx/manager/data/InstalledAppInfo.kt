package com.appzx.manager.data

data class InstalledAppInfo(
    val name: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val category: AppCategory,
    val categoryReason: String,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean,
    val isEnabled: Boolean,
    val canLaunch: Boolean,
    val sizeBytes: Long,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val targetSdk: Int,
    val installerLabel: String,
    val sourceDir: String? = null
)
