package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.WebAppEntity
import com.example.data.repository.WebAppRepository
import com.example.util.FaviconHelper
import com.example.util.TurboPowerManager
import com.example.util.WebShortcutHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainNavTab {
    MY_APPS,
    EXPLORE_CATALOG,
    TURBO_STUDIO
}

data class WebAppUiState(
    val webApps: List<WebAppEntity> = emptyList(),
    val filteredWebApps: List<WebAppEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "Todas",
    val activeTab: MainNavTab = MainNavTab.MY_APPS,
    val isHardwareBoostGlobal: Boolean = true,
    val isAdBlockGlobal: Boolean = true,
    val isBatterySaverBypassed: Boolean = false,
    val totalBlockedAds: Int = 0,
    val activeRunningApp: WebAppEntity? = null,
    val isCreateDialogOpen: Boolean = false,
    val editingApp: WebAppEntity? = null,
    val instantBrowseUrl: String? = null
)

class WebAppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WebAppRepository
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("Todas")
    private val _activeTab = MutableStateFlow(MainNavTab.MY_APPS)
    private val _isHardwareBoostGlobal = MutableStateFlow(true)
    private val _isAdBlockGlobal = MutableStateFlow(true)
    private val _totalBlockedAds = MutableStateFlow(0)
    private val _activeRunningApp = MutableStateFlow<WebAppEntity?>(null)
    private val _isCreateDialogOpen = MutableStateFlow(false)
    private val _editingApp = MutableStateFlow<WebAppEntity?>(null)
    private val _instantBrowseUrl = MutableStateFlow<String?>(null)
    private val _isBatterySaverBypassed = MutableStateFlow(false)

    val uiState: StateFlow<WebAppUiState>

    init {
        val database = AppDatabase.getDatabase(application, viewModelScope)
        repository = WebAppRepository(database.webAppDao())
        _isBatterySaverBypassed.value = TurboPowerManager.isIgnoringBatteryOptimizations(application)

        uiState = combine(
            repository.allWebApps,
            _searchQuery,
            _selectedCategory,
            _activeTab,
            _isHardwareBoostGlobal,
            _isAdBlockGlobal,
            _totalBlockedAds,
            _activeRunningApp,
            _isCreateDialogOpen,
            _editingApp,
            _instantBrowseUrl,
            _isBatterySaverBypassed
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            val apps = values[0] as List<WebAppEntity>
            val query = values[1] as String
            val category = values[2] as String
            val tab = values[3] as MainNavTab
            val hwBoost = values[4] as Boolean
            val adBlock = values[5] as Boolean
            val blockedAds = values[6] as Int
            val activeApp = values[7] as WebAppEntity?
            val createDialog = values[8] as Boolean
            val editing = values[9] as WebAppEntity?
            val instantUrl = values[10] as String?
            val batteryBypassed = values[11] as Boolean

            val filtered = apps.filter { app ->
                val matchesQuery = query.isBlank() ||
                        app.name.contains(query, ignoreCase = true) ||
                        app.url.contains(query, ignoreCase = true)
                val matchesCat = category == "Todas" || app.category.equals(category, ignoreCase = true)
                matchesQuery && matchesCat
            }

            WebAppUiState(
                webApps = apps,
                filteredWebApps = filtered,
                searchQuery = query,
                selectedCategory = category,
                activeTab = tab,
                isHardwareBoostGlobal = hwBoost,
                isAdBlockGlobal = adBlock,
                totalBlockedAds = blockedAds,
                activeRunningApp = activeApp,
                isCreateDialogOpen = createDialog,
                editingApp = editing,
                instantBrowseUrl = instantUrl,
                isBatterySaverBypassed = batteryBypassed
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WebAppUiState()
        )
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setActiveTab(tab: MainNavTab) {
        _activeTab.value = tab
    }

    fun openCreateDialog(prefillUrl: String = "", prefillName: String = "") {
        _isCreateDialogOpen.value = true
    }

    fun closeCreateDialog() {
        _isCreateDialogOpen.value = false
    }

    fun openEditDialog(app: WebAppEntity) {
        _editingApp.value = app
    }

    fun closeEditDialog() {
        _editingApp.value = null
    }

    fun createOrSaveApp(
        name: String,
        url: String,
        iconType: String = "EMOJI",
        iconValue: String = "⚡",
        accentColor: Long = 0xFF00F5D4,
        category: String = "Productividad",
        isFullscreen: Boolean = true,
        isHardwareBoostEnabled: Boolean = true,
        isAdBlockEnabled: Boolean = true,
        isBatterySaverBypassEnabled: Boolean = true,
        isDesktopMode: Boolean = false,
        customCss: String = "",
        customJs: String = "",
        isOledBlackMode: Boolean = false
    ) {
        val cleanUrl = FaviconHelper.cleanUrl(url)
        val finalName = if (name.isBlank()) FaviconHelper.extractDomainName(cleanUrl) else name.trim()

        viewModelScope.launch {
            val newApp = WebAppEntity(
                name = finalName,
                url = cleanUrl,
                iconType = iconType,
                iconValue = iconValue,
                accentColor = accentColor,
                category = category,
                isFullscreen = isFullscreen,
                isHardwareBoostEnabled = isHardwareBoostEnabled,
                isAdBlockEnabled = isAdBlockEnabled,
                isBatterySaverBypassEnabled = isBatterySaverBypassEnabled,
                isDesktopMode = isDesktopMode,
                customCss = customCss,
                customJs = customJs,
                isOledBlackMode = isOledBlackMode
            )
            val id = repository.insertWebApp(newApp)
            _isCreateDialogOpen.value = false
        }
    }

    fun updateExistingApp(app: WebAppEntity) {
        viewModelScope.launch {
            repository.updateWebApp(app)
            _editingApp.value = null
        }
    }

    fun deleteApp(app: WebAppEntity) {
        viewModelScope.launch {
            repository.deleteWebApp(app)
        }
    }

    fun launchAppInPlayer(app: WebAppEntity) {
        viewModelScope.launch {
            repository.recordAppOpen(app.id)
            _activeRunningApp.value = app
        }
    }

    fun launchInstantUrl(url: String) {
        val cleanUrl = FaviconHelper.cleanUrl(url)
        _instantBrowseUrl.value = cleanUrl
    }

    fun closePlayer() {
        _activeRunningApp.value = null
        _instantBrowseUrl.value = null
        TurboPowerManager.releaseWakeLock()
    }

    fun pinShortcut(context: Context, app: WebAppEntity) {
        viewModelScope.launch {
            WebShortcutHelper.pinWebAppShortcut(context, app) { success ->
                if (success) {
                    viewModelScope.launch {
                        repository.updatePinnedStatus(app.id, true)
                    }
                }
            }
        }
    }

    fun incrementBlockedAds() {
        _totalBlockedAds.value += 1
    }

    fun clearWebData(context: Context) {
        TurboPowerManager.clearAllWebData(context)
    }

    fun requestBatterySaverBypass(context: Context) {
        TurboPowerManager.requestIgnoreBatteryOptimization(context)
        _isBatterySaverBypassed.value = TurboPowerManager.isIgnoringBatteryOptimizations(context)
    }

    fun refreshBatteryOptimizationStatus(context: Context) {
        _isBatterySaverBypassed.value = TurboPowerManager.isIgnoringBatteryOptimizations(context)
    }
}
