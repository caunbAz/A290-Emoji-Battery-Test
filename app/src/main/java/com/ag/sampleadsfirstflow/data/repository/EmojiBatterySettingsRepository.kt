package com.ag.sampleadsfirstflow.data.repository

import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import kotlinx.coroutines.flow.StateFlow

/** Nguồn cấu hình status bar giả dùng chung cho UI và AccessibilityService. */
interface EmojiBatterySettingsRepository {
    val settings: StateFlow<EmojiBatterySettings>

    /** Đổi và lưu ngay; giá trị ngoài giới hạn được chặn lại. */
    fun update(transform: (EmojiBatterySettings) -> EmojiBatterySettings)
}
