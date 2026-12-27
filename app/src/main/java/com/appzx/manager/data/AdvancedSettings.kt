package com.appzx.manager.data

import android.content.Context
import java.util.Locale

enum class CsvDelimiter(val symbol: String, val label: String) {
    COMMA(",", "Vírgula (,)"),
    SEMICOLON(";", "Ponto e vírgula (;)")
}

enum class AdbCommandMode(
    val commandPrefix: String,
    val label: String,
    val description: String
) {
    UNINSTALL_USER_0(
        commandPrefix = "adb shell pm uninstall --user 0",
        label = "Desinstalar (--user 0)",
        description = "Remove para o usuário atual sem root"
    ),
    DISABLE_USER_0(
        commandPrefix = "adb shell pm disable-user --user 0",
        label = "Desativar (disable-user)",
        description = "Congela o app de forma reversível"
    )
}

data class BloatwareDetectionOptions(
    val detectPreloadedPartitions: Boolean = true,
    val detectPreloadedThirdParty: Boolean = true,
    val customBloatwareRules: Set<String> = emptySet(),
    val ignoredBloatwareRules: Set<String> = emptySet()
)

data class AdvancedSettings(
    val defaultHideSystemApps: Boolean = false,
    val onlyLaunchableApps: Boolean = false,
    val onlyDisabledApps: Boolean = false,
    val showExtendedMetadata: Boolean = false,
    val compactListMode: Boolean = false,
    val defaultSortOrder: SortOrder = SortOrder.NAME_ASC,
    val detectPreloadedPartitions: Boolean = true,
    val detectPreloadedThirdParty: Boolean = true,
    val customBloatwareRules: List<String> = emptyList(),
    val ignoredBloatwareRules: List<String> = emptyList(),
    val defaultExportFormat: ExportFormat = ExportFormat.TXT,
    val defaultCsvDelimiter: CsvDelimiter = CsvDelimiter.COMMA,
    val defaultAdbCommandMode: AdbCommandMode = AdbCommandMode.UNINSTALL_USER_0,
    val defaultIncludeExportHeader: Boolean = true
) {
    fun toDetectionOptions(): BloatwareDetectionOptions = BloatwareDetectionOptions(
        detectPreloadedPartitions = detectPreloadedPartitions,
        detectPreloadedThirdParty = detectPreloadedThirdParty,
        customBloatwareRules = customBloatwareRules.toSet(),
        ignoredBloatwareRules = ignoredBloatwareRules.toSet()
    )

    fun hasActiveListFilters(): Boolean = onlyLaunchableApps || onlyDisabledApps
}

fun parsePackageRules(raw: String): List<String> {
    return raw.split(',', ';', '\n', '\r')
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotBlank() }
        .distinct()
}

object AdvancedSettingsStore {
    private const val PREFS_NAME = "appzx_advanced_settings"

    private const val KEY_DEFAULT_HIDE_SYSTEM = "default_hide_system_apps"
    private const val KEY_ONLY_LAUNCHABLE = "only_launchable_apps"
    private const val KEY_ONLY_DISABLED = "only_disabled_apps"
    private const val KEY_EXTENDED_METADATA = "show_extended_metadata"
    private const val KEY_COMPACT_LIST = "compact_list_mode"
    private const val KEY_DEFAULT_SORT = "default_sort_order"
    private const val KEY_DETECT_PARTITIONS = "detect_preloaded_partitions"
    private const val KEY_DETECT_THIRD_PARTY = "detect_preloaded_third_party"
    private const val KEY_CUSTOM_BLOAT_RULES = "custom_bloatware_rules"
    private const val KEY_IGNORED_BLOAT_RULES = "ignored_bloatware_rules"
    private const val KEY_DEFAULT_EXPORT_FORMAT = "default_export_format"
    private const val KEY_DEFAULT_CSV_DELIMITER = "default_csv_delimiter"
    private const val KEY_DEFAULT_ADB_MODE = "default_adb_command_mode"
    private const val KEY_DEFAULT_EXPORT_HEADER = "default_include_export_header"

    fun load(context: Context): AdvancedSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaults = AdvancedSettings()

        val sortOrder = prefs.getString(KEY_DEFAULT_SORT, null)
            ?.let { raw -> runCatching { SortOrder.valueOf(raw) }.getOrNull() }
            ?: defaults.defaultSortOrder

        val exportFormat = prefs.getString(KEY_DEFAULT_EXPORT_FORMAT, null)
            ?.let { raw -> runCatching { ExportFormat.valueOf(raw) }.getOrNull() }
            ?: defaults.defaultExportFormat

        val csvDelimiter = prefs.getString(KEY_DEFAULT_CSV_DELIMITER, null)
            ?.let { raw -> runCatching { CsvDelimiter.valueOf(raw) }.getOrNull() }
            ?: defaults.defaultCsvDelimiter

        val adbMode = prefs.getString(KEY_DEFAULT_ADB_MODE, null)
            ?.let { raw -> runCatching { AdbCommandMode.valueOf(raw) }.getOrNull() }
            ?: defaults.defaultAdbCommandMode

        return AdvancedSettings(
            defaultHideSystemApps = prefs.getBoolean(KEY_DEFAULT_HIDE_SYSTEM, defaults.defaultHideSystemApps),
            onlyLaunchableApps = prefs.getBoolean(KEY_ONLY_LAUNCHABLE, defaults.onlyLaunchableApps),
            onlyDisabledApps = prefs.getBoolean(KEY_ONLY_DISABLED, defaults.onlyDisabledApps),
            showExtendedMetadata = prefs.getBoolean(KEY_EXTENDED_METADATA, defaults.showExtendedMetadata),
            compactListMode = prefs.getBoolean(KEY_COMPACT_LIST, defaults.compactListMode),
            defaultSortOrder = sortOrder,
            detectPreloadedPartitions = prefs.getBoolean(KEY_DETECT_PARTITIONS, defaults.detectPreloadedPartitions),
            detectPreloadedThirdParty = prefs.getBoolean(KEY_DETECT_THIRD_PARTY, defaults.detectPreloadedThirdParty),
            customBloatwareRules = parsePackageRules(prefs.getString(KEY_CUSTOM_BLOAT_RULES, "").orEmpty()),
            ignoredBloatwareRules = parsePackageRules(prefs.getString(KEY_IGNORED_BLOAT_RULES, "").orEmpty()),
            defaultExportFormat = exportFormat,
            defaultCsvDelimiter = csvDelimiter,
            defaultAdbCommandMode = adbMode,
            defaultIncludeExportHeader = prefs.getBoolean(KEY_DEFAULT_EXPORT_HEADER, defaults.defaultIncludeExportHeader)
        )
    }

    fun save(context: Context, settings: AdvancedSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_DEFAULT_HIDE_SYSTEM, settings.defaultHideSystemApps)
            .putBoolean(KEY_ONLY_LAUNCHABLE, settings.onlyLaunchableApps)
            .putBoolean(KEY_ONLY_DISABLED, settings.onlyDisabledApps)
            .putBoolean(KEY_EXTENDED_METADATA, settings.showExtendedMetadata)
            .putBoolean(KEY_COMPACT_LIST, settings.compactListMode)
            .putString(KEY_DEFAULT_SORT, settings.defaultSortOrder.name)
            .putBoolean(KEY_DETECT_PARTITIONS, settings.detectPreloadedPartitions)
            .putBoolean(KEY_DETECT_THIRD_PARTY, settings.detectPreloadedThirdParty)
            .putString(KEY_CUSTOM_BLOAT_RULES, settings.customBloatwareRules.joinToString("\n"))
            .putString(KEY_IGNORED_BLOAT_RULES, settings.ignoredBloatwareRules.joinToString("\n"))
            .putString(KEY_DEFAULT_EXPORT_FORMAT, settings.defaultExportFormat.name)
            .putString(KEY_DEFAULT_CSV_DELIMITER, settings.defaultCsvDelimiter.name)
            .putString(KEY_DEFAULT_ADB_MODE, settings.defaultAdbCommandMode.name)
            .putBoolean(KEY_DEFAULT_EXPORT_HEADER, settings.defaultIncludeExportHeader)
            .apply()
    }

    fun reset(context: Context): AdvancedSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        return AdvancedSettings()
    }
}
