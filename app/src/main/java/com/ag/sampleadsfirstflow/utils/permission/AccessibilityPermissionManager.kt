package com.ag.sampleadsfirstflow.utils.permission

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import com.ag.sampleadsfirstflow.service.EmojiBatteryAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Trạng thái quyền Accessibility của [EmojiBatteryAccessibilityService].
 * [isReturnToAppPending] = user vừa được đưa sang Settings: service connect lúc này thì tự mở lại app; xoá khi user quay về app.
 */
class AccessibilityPermissionManager(private val context: Context) {

    @Volatile
    var isReturnToAppPending = false

    private val _granted by lazy { MutableStateFlow(isGranted()) }

    /** Trạng thái quyền gần nhất; cập nhật ở [refresh] (MainActivity gọi mỗi lần resume vì user có thể đổi trong Settings). */
    val granted: StateFlow<Boolean> get() = _granted.asStateFlow()

    fun refresh() {
        _granted.value = isGranted()
    }

    fun isGranted(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        if (enabled.isNullOrEmpty()) return false
        val component = ComponentName(context, EmojiBatteryAccessibilityService::class.java)
        val candidates = listOf(component.flattenToString(), component.flattenToShortString())
        return enabled.split(':').any { entry -> candidates.any { it.equals(entry.trim(), ignoreCase = true) } }
    }
}

// Extra (không public) của app Settings AOSP: key của dòng cần cuộn tới và highlight.
private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
private const val EXTRA_SHOW_FRAGMENT_ARGUMENTS = ":settings:show_fragment_args"

/** Settings › Accessibility, kèm extra để Settings cuộn tới và highlight dòng service của app. */
fun accessibilitySettingsIntent(context: Context): Intent {
    val componentKey = ComponentName(context, EmojiBatteryAccessibilityService::class.java).flattenToString()
    return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        .putExtra(EXTRA_FRAGMENT_ARG_KEY, componentKey)
        .putExtra(EXTRA_SHOW_FRAGMENT_ARGUMENTS, Bundle().apply { putString(EXTRA_FRAGMENT_ARG_KEY, componentKey) })
}
