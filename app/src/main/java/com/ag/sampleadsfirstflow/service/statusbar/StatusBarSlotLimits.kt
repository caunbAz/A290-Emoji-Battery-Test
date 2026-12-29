package com.ag.sampleadsfirstflow.service.statusbar

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Phần tử có slider cỡ ở các màn cài đặt, kèm [slot] chứa nó trên status bar giả. */
enum class SlotKey(val slot: StatusBarSlot) {
    HOTSPOT(StatusBarSlot.HOTSPOT),
    AIRPLANE(StatusBarSlot.NETWORK),
    SIGNAL(StatusBarSlot.NETWORK),
    WIFI(StatusBarSlot.WIFI_DATA),
    DATA(StatusBarSlot.WIFI_DATA),
    PERCENT(StatusBarSlot.PERCENT),
    EMOJI_BATTERY(StatusBarSlot.EMOJI_BATTERY),
    CHARGE(StatusBarSlot.CHARGE),
    DATE(StatusBarSlot.DATE),
    RINGER(StatusBarSlot.RINGER),
    EMOTION(StatusBarSlot.EMOTION),
    ANIMATION(StatusBarSlot.ANIMATION),
}

/**
 * Cỡ tối đa (dp) mỗi phần tử có thể hiển thị trên máy này, do [StatusBarOverlayController] tính theo bề rộng màn, lề, chiều cao bar và công bố
 * để slider ở các màn cài đặt không cho chọn quá cỡ đó. Chữ: dp = line height; ngày: dp = chiều cao khối ngày.
 * Phần tử không hiện trên bar thì không có trong map.
 * null = status bar giả đang ẩn / không chạy (slider dùng giới hạn theo chiều cao bar). Chỉ dùng trên main thread.
 */
object StatusBarSlotLimits {

    private val _maxSizeDp = MutableStateFlow<Map<SlotKey, Int>?>(null)
    val maxSizeDp: StateFlow<Map<SlotKey, Int>?> = _maxSizeDp

    /** Chỉ phát khi giá trị đổi (MutableStateFlow tự lọc trùng). */
    fun publish(limits: Map<SlotKey, Int>?) {
        _maxSizeDp.value = limits
    }

    /** Max (dp) cho slider của [key]: nhỏ hơn giữa [barMaxDp] và cỡ đã công bố (chưa có thì chỉ theo [barMaxDp]), kẹp trong [minDp]..[maxDp]. */
    fun sliderMaxDp(key: SlotKey, barMaxDp: Int, minDp: Int, maxDp: Int): Int =
        minOf(barMaxDp, _maxSizeDp.value?.get(key) ?: barMaxDp).coerceIn(minDp, maxDp)
}
