package com.appzx.manager.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appzx.manager.data.AdvancedSettings
import com.appzx.manager.data.AdvancedSettingsStore
import com.appzx.manager.data.AppCategory
import com.appzx.manager.data.AppRepository
import com.appzx.manager.data.BloatwareDetector
import com.appzx.manager.data.ExportConfig
import com.appzx.manager.data.InstalledAppInfo
import com.appzx.manager.data.SortOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryCounts(
    val user: Int = 0,
    val bloatware: Int = 0,
    val system: Int = 0
) {
    val total: Int get() = user + bloatware + system

    fun visibleTotal(hideSystemApps: Boolean): Int =
        if (hideSystemApps) user + bloatware else total

    fun countFor(category: AppCategory): Int = when (category) {
        AppCategory.USER -> user
        AppCategory.BLOATWARE -> bloatware
        AppCategory.SYSTEM -> system
    }
}

data class AppzXUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val allApps: List<InstalledAppInfo> = emptyList(),
    val filteredApps: List<InstalledAppInfo> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: AppCategory? = null,
    val hideSystemApps: Boolean = false,
    val sortOrder: SortOrder = SortOrder.NAME_ASC,
    val selectedApp: InstalledAppInfo? = null,
    val counts: CategoryCounts = CategoryCounts(),
    val advancedSettings: AdvancedSettings = AdvancedSettings(),
    val showExportSheet: Boolean = false,
    val showAdvancedSettingsSheet: Boolean = false,
    val exportConfig: ExportConfig = ExportConfig()
)

class AppzXViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AppzXUiState())
    val uiState: StateFlow<AppzXUiState> = _uiState.asStateFlow()

    private var hasLoadedOnce = false

    fun loadIfNeeded(context: Context) {
        if (!hasLoadedOnce) {
            hasLoadedOnce = true
            val appContext = context.applicationContext
            val settings = AdvancedSettingsStore.load(appContext)
            _uiState.update {
                it.copy(
                    advancedSettings = settings,
                    hideSystemApps = settings.defaultHideSystemApps,
                    sortOrder = settings.defaultSortOrder,
                    exportConfig = ExportConfig.fromSettings(settings)
                )
            }
            refresh(appContext)
        }
    }

    fun refresh(context: Context) {
        val appContext = context.applicationContext
        val detectionOptions = _uiState.value.advancedSettings.toDetectionOptions()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                AppRepository.loadInstalledApps(appContext, detectionOptions)
            }.onSuccess { apps ->
                val counts = computeCounts(apps)
                _uiState.update { current ->
                    val updatedSelected = current.selectedApp?.let { sel ->
                        apps.find { it.packageName == sel.packageName }
                    }
                    current.copy(
                        isLoading = false,
                        allApps = apps,
                        counts = counts,
                        selectedApp = updatedSelected,
                        filteredApps = applyFilters(
                            apps = apps,
                            query = current.searchQuery,
                            category = current.selectedCategory,
                            hideSystemApps = current.hideSystemApps,
                            sortOrder = current.sortOrder,
                            settings = current.advancedSettings
                        )
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Não foi possível carregar os aplicativos."
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredApps = applyFilters(
                    apps = current.allApps,
                    query = query,
                    category = current.selectedCategory,
                    hideSystemApps = current.hideSystemApps,
                    sortOrder = current.sortOrder,
                    settings = current.advancedSettings
                )
            )
        }
    }

    fun onCategorySelect(category: AppCategory?) {
        _uiState.update { current ->
            if (category == AppCategory.SYSTEM && current.hideSystemApps) {
                return@update current
            }
            val nextCategory = if (current.selectedCategory == category && category != null) {
                null
            } else {
                category
            }
            current.copy(
                selectedCategory = nextCategory,
                filteredApps = applyFilters(
                    apps = current.allApps,
                    query = current.searchQuery,
                    category = nextCategory,
                    hideSystemApps = current.hideSystemApps,
                    sortOrder = current.sortOrder,
                    settings = current.advancedSettings
                )
            )
        }
    }

    fun onToggleHideSystemApps(hide: Boolean) {
        _uiState.update { current ->
            val nextCategory = if (hide && current.selectedCategory == AppCategory.SYSTEM) {
                null
            } else {
                current.selectedCategory
            }
            current.copy(
                hideSystemApps = hide,
                selectedCategory = nextCategory,
                filteredApps = applyFilters(
                    apps = current.allApps,
                    query = current.searchQuery,
                    category = nextCategory,
                    hideSystemApps = hide,
                    sortOrder = current.sortOrder,
                    settings = current.advancedSettings
                )
            )
        }
    }

    fun onSortOrderChange(sortOrder: SortOrder) {
        _uiState.update { current ->
            current.copy(
                sortOrder = sortOrder,
                filteredApps = applyFilters(
                    apps = current.allApps,
                    query = current.searchQuery,
                    category = current.selectedCategory,
                    hideSystemApps = current.hideSystemApps,
                    sortOrder = sortOrder,
                    settings = current.advancedSettings
                )
            )
        }
    }

    fun onAppClick(app: InstalledAppInfo) {
        _uiState.update { it.copy(selectedApp = app) }
    }

    fun onDismissDetail() {
        _uiState.update { it.copy(selectedApp = null) }
    }

    fun onOpenExportSheet() {
        _uiState.update { it.copy(showExportSheet = true) }
    }

    fun onDismissExportSheet() {
        _uiState.update { it.copy(showExportSheet = false) }
    }

    fun onUpdateExportConfig(transform: (ExportConfig) -> ExportConfig) {
        _uiState.update { current ->
            current.copy(exportConfig = transform(current.exportConfig))
        }
    }

    fun onOpenAdvancedSettings() {
        _uiState.update { it.copy(showAdvancedSettingsSheet = true) }
    }

    fun onDismissAdvancedSettings() {
        _uiState.update { it.copy(showAdvancedSettingsSheet = false) }
    }

    fun onUpdateAdvancedSettings(context: Context, updated: AdvancedSettings) {
        AdvancedSettingsStore.save(context.applicationContext, updated)
        _uiState.update { current ->
            val previous = current.advancedSettings
            val detectionChanged = updated.toDetectionOptions() != previous.toDetectionOptions()

            val updatedAllApps = if (detectionChanged && current.allApps.isNotEmpty()) {
                val options = updated.toDetectionOptions()
                current.allApps.map { app ->
                    val (category, reason) = BloatwareDetector.classify(
                        packageName = app.packageName,
                        isSystemApp = app.isSystemApp,
                        isUpdatedSystemApp = app.isUpdatedSystemApp,
                        sourceDir = app.sourceDir,
                        isLaunchable = app.canLaunch,
                        options = options
                    )
                    app.copy(category = category, categoryReason = reason)
                }
            } else {
                current.allApps
            }

            val updatedCounts = if (detectionChanged) computeCounts(updatedAllApps) else current.counts
            val updatedSelected = current.selectedApp?.let { sel ->
                updatedAllApps.find { it.packageName == sel.packageName }
            }

            val nextHideSystem = if (updated.defaultHideSystemApps != previous.defaultHideSystemApps) {
                updated.defaultHideSystemApps
            } else {
                current.hideSystemApps
            }
            val nextCategory = if (nextHideSystem && current.selectedCategory == AppCategory.SYSTEM) {
                null
            } else {
                current.selectedCategory
            }
            val nextSortOrder = if (updated.defaultSortOrder != previous.defaultSortOrder) {
                updated.defaultSortOrder
            } else {
                current.sortOrder
            }

            val nextExportConfig = current.exportConfig.copy(
                format = if (updated.defaultExportFormat != previous.defaultExportFormat) {
                    updated.defaultExportFormat
                } else {
                    current.exportConfig.format
                },
                csvDelimiter = if (updated.defaultCsvDelimiter != previous.defaultCsvDelimiter) {
                    updated.defaultCsvDelimiter
                } else {
                    current.exportConfig.csvDelimiter
                },
                adbCommandMode = if (updated.defaultAdbCommandMode != previous.defaultAdbCommandMode) {
                    updated.defaultAdbCommandMode
                } else {
                    current.exportConfig.adbCommandMode
                },
                includeHeader = if (updated.defaultIncludeExportHeader != previous.defaultIncludeExportHeader) {
                    updated.defaultIncludeExportHeader
                } else {
                    current.exportConfig.includeHeader
                }
            )

            current.copy(
                allApps = updatedAllApps,
                counts = updatedCounts,
                selectedApp = updatedSelected,
                advancedSettings = updated,
                hideSystemApps = nextHideSystem,
                selectedCategory = nextCategory,
                sortOrder = nextSortOrder,
                exportConfig = nextExportConfig,
                filteredApps = applyFilters(
                    apps = updatedAllApps,
                    query = current.searchQuery,
                    category = nextCategory,
                    hideSystemApps = nextHideSystem,
                    sortOrder = nextSortOrder,
                    settings = updated
                )
            )
        }
    }

    fun onResetAdvancedSettings(context: Context) {
        val defaults = AdvancedSettingsStore.reset(context.applicationContext)
        _uiState.update { current ->
            val options = defaults.toDetectionOptions()
            val updatedAllApps = if (current.allApps.isNotEmpty()) {
                current.allApps.map { app ->
                    val (category, reason) = BloatwareDetector.classify(
                        packageName = app.packageName,
                        isSystemApp = app.isSystemApp,
                        isUpdatedSystemApp = app.isUpdatedSystemApp,
                        sourceDir = app.sourceDir,
                        isLaunchable = app.canLaunch,
                        options = options
                    )
                    app.copy(category = category, categoryReason = reason)
                }
            } else {
                current.allApps
            }
            val updatedSelected = current.selectedApp?.let { sel ->
                updatedAllApps.find { it.packageName == sel.packageName }
            }
            current.copy(
                allApps = updatedAllApps,
                counts = computeCounts(updatedAllApps),
                selectedApp = updatedSelected,
                advancedSettings = defaults,
                hideSystemApps = defaults.defaultHideSystemApps,
                sortOrder = defaults.defaultSortOrder,
                exportConfig = ExportConfig.fromSettings(defaults),
                filteredApps = applyFilters(
                    apps = updatedAllApps,
                    query = current.searchQuery,
                    category = current.selectedCategory,
                    hideSystemApps = defaults.defaultHideSystemApps,
                    sortOrder = defaults.defaultSortOrder,
                    settings = defaults
                )
            )
        }
    }

    private fun computeCounts(apps: List<InstalledAppInfo>): CategoryCounts = CategoryCounts(
        user = apps.count { it.category == AppCategory.USER },
        bloatware = apps.count { it.category == AppCategory.BLOATWARE },
        system = apps.count { it.category == AppCategory.SYSTEM }
    )

    private fun applyFilters(
        apps: List<InstalledAppInfo>,
        query: String,
        category: AppCategory?,
        hideSystemApps: Boolean,
        sortOrder: SortOrder,
        settings: AdvancedSettings
    ): List<InstalledAppInfo> {
        val trimmedQuery = query.trim().lowercase()

        val filtered = apps.filter { app ->
            if (hideSystemApps && app.category == AppCategory.SYSTEM) return@filter false
            if (category != null && app.category != category) return@filter false
            if (settings.onlyLaunchableApps && !app.canLaunch) return@filter false
            if (settings.onlyDisabledApps && app.isEnabled) return@filter false
            if (trimmedQuery.isNotEmpty()) {
                val matchesName = app.name.lowercase().contains(trimmedQuery)
                val matchesPackage = app.packageName.lowercase().contains(trimmedQuery)
                if (!matchesName && !matchesPackage) return@filter false
            }
            true
        }

        return when (sortOrder) {
            SortOrder.NAME_ASC -> filtered.sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
            SortOrder.SIZE_DESC -> filtered.sortedWith(
                compareByDescending<InstalledAppInfo> { it.sizeBytes }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
            SortOrder.RECENT_DESC -> filtered.sortedWith(
                compareByDescending<InstalledAppInfo> { it.lastUpdateTime }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
        }
    }
}
