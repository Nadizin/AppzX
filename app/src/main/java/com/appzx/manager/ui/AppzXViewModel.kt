package com.appzx.manager.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appzx.manager.data.AppCategory
import com.appzx.manager.data.AppRepository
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
    val counts: CategoryCounts = CategoryCounts()
)

class AppzXViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AppzXUiState())
    val uiState: StateFlow<AppzXUiState> = _uiState.asStateFlow()

    private var hasLoadedOnce = false

    fun loadIfNeeded(context: Context) {
        if (!hasLoadedOnce) {
            hasLoadedOnce = true
            refresh(context.applicationContext)
        }
    }

    fun refresh(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                AppRepository.loadInstalledApps(appContext)
            }.onSuccess { apps ->
                val counts = CategoryCounts(
                    user = apps.count { it.category == AppCategory.USER },
                    bloatware = apps.count { it.category == AppCategory.BLOATWARE },
                    system = apps.count { it.category == AppCategory.SYSTEM }
                )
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
                            sortOrder = current.sortOrder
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
                    sortOrder = current.sortOrder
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
                    sortOrder = current.sortOrder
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
                    sortOrder = current.sortOrder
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
                    sortOrder = sortOrder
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

    private fun applyFilters(
        apps: List<InstalledAppInfo>,
        query: String,
        category: AppCategory?,
        hideSystemApps: Boolean,
        sortOrder: SortOrder
    ): List<InstalledAppInfo> {
        val trimmedQuery = query.trim().lowercase()

        val filtered = apps.filter { app ->
            if (hideSystemApps && app.category == AppCategory.SYSTEM) return@filter false
            if (category != null && app.category != category) return@filter false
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
