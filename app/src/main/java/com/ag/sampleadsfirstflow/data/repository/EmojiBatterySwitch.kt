package com.ag.sampleadsfirstflow.data.repository

import com.ag.sampleadsfirstflow.utils.permission.AccessibilityPermissionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Switch "Enable or disable the emoji battery" dùng chung nhiều màn: chưa cấp quyền Accessibility thì luôn hiện tắt. */
class EmojiBatterySwitch(
    private val settingsRepository: EmojiBatterySettingsRepository,
    private val permissionManager: AccessibilityPermissionManager,
) {
    val checked: Flow<Boolean> = combine(settingsRepository.settings, permissionManager.granted) { settings, granted ->
        granted && settings.emojiBatteryEnabled
    }

    /** Đổi trạng thái; trả false khi chưa có quyền (màn gọi phải xin quyền). */
    fun toggle(): Boolean {
        if (!permissionManager.isGranted()) return false
        settingsRepository.update { it.copy(emojiBatteryEnabled = !it.emojiBatteryEnabled) }
        return true
    }
}
