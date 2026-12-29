package com.ag.sampleadsfirstflow.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepository
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySwitch
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarMetrics
import com.ag.sampleadsfirstflow.utils.PreferenceHelper
import com.ag.sampleadsfirstflow.utils.permission.AccessibilityPermissionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

/** Trạng thái dùng chung của các tab và các dialog trong MainActivity. */
class MainViewModel(
    private val settingsRepository: EmojiBatterySettingsRepository,
    private val emojiBatterySwitch: EmojiBatterySwitch,
    private val permissionManager: AccessibilityPermissionManager,
    private val preferenceHelper: PreferenceHelper,
    private val metrics: StatusBarMetrics,
    catalog: EmojiBatteryCatalog,
) : ViewModel() {

    val settings: StateFlow<EmojiBatterySettings> = settingsRepository.settings
    val catalog: StateFlow<EmojiCatalog> = catalog.data

    /** Status bar giả đang hiện: đã có quyền và đang bật. */
    val checked: StateFlow<Boolean> = emojiBatterySwitch.checked.stateIn(
        viewModelScope, SharingStarted.Eagerly, permissionManager.isGranted() && settingsRepository.settings.value.emojiBatteryEnabled,
    )

    private val _showCoachMark = MutableStateFlow(!preferenceHelper.isCoachMarkShown && !checked.value)
    val showCoachMark: StateFlow<Boolean> = _showCoachMark.asStateFlow()

    private val _isRated = MutableStateFlow(preferenceHelper.isRated)
    val isRated: StateFlow<Boolean> = _isRated.asStateFlow()

    private var ratingShown = false

    val languageCode: String get() = preferenceHelper.languageSelected

    /** Khoảng trên cùng cần chừa (dp): status bar thật, hoặc status bar giả khi nó đang đè lên. */
    fun topInsetDp(settings: EmojiBatterySettings, checked: Boolean): Int = metrics.realBarHeightDp(if (checked) settings.barHeightDp else 0)

    fun update(transform: (EmojiBatterySettings) -> EmojiBatterySettings) = settingsRepository.update(transform)

    /** Trả false khi chưa có quyền. */
    fun toggle(): Boolean = emojiBatterySwitch.toggle()

    fun onCoachMarkDone() {
        preferenceHelper.isCoachMarkShown = true
        _showCoachMark.value = false
    }

    fun onOpenAccessibilitySettings(opened: Boolean) {
        permissionManager.isReturnToAppPending = opened
    }

    /** Màn hướng dẫn chỉ mở khi chưa có quyền, nên có quyền nghĩa là user vừa cấp: bật luôn và trả true. */
    fun onGuideResumed(): Boolean {
        permissionManager.isReturnToAppPending = false
        permissionManager.refresh()
        if (!permissionManager.isGranted()) return false
        settingsRepository.update { it.copy(emojiBatteryEnabled = true) }
        return true
    }

    /** Khi thoát: hỏi đánh giá ở các phiên cấu hình trong remote, mỗi phiên một lần. */
    fun shouldAskRating(): Boolean =
        !preferenceHelper.isRated && !ratingShown && preferenceHelper.countSessionApp in remoteLogic.ratingConfig.exitAppRatingSession

    fun onRatingShown() {
        ratingShown = true
    }

    fun onRated() {
        preferenceHelper.isRated = true
        _isRated.value = true
    }

    /** Trả true khi ngôn ngữ thật sự đổi. */
    fun setLanguage(code: String): Boolean {
        if (code == preferenceHelper.languageSelected) return false
        preferenceHelper.languageSelected = code
        return true
    }
}
