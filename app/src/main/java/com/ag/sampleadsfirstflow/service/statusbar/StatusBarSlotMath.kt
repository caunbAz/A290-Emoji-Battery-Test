package com.ag.sampleadsfirstflow.service.statusbar

/**
 * Ô bề rộng của hàng nội dung status bar giả. [weightDp] = bề rộng mặc định (dp) của phần tử trong ô, dùng làm trọng số chia để cỡ mặc định
 * vừa trên máy thường. Các phần tử không bao giờ hiện cùng lúc dùng chung một ô: airplane / cellular ([NETWORK]), wifi / chữ loại mạng ([WIFI_DATA]).
 */
enum class StatusBarSlot(val weightDp: Float) {
    DATE(76f),
    RINGER(20f),
    EMOTION(20f),
    ANIMATION(36f),
    HOTSPOT(20f),
    NETWORK(20f),
    WIFI_DATA(24f),
    PERCENT(41f),
    EMOJI_BATTERY(40f),
    CHARGE(20f),
    ;

    companion object {
        /** Các ô của nhóm đầu dòng (sau giờ), theo thứ tự hiển thị. */
        val START = listOf(DATE, RINGER, EMOTION, ANIMATION)

        /** Các ô của nhóm cuối dòng, theo thứ tự hiển thị. */
        val END = listOf(HOTSPOT, NETWORK, WIFI_DATA, PERCENT, EMOJI_BATTERY, CHARGE)
    }
}

/**
 * Chia [budgetPx] (bề rộng còn lại cho các ô) theo [StatusBarSlot.weightDp]: mỗi ô nhận bề rộng tối đa của riêng nó.
 * [slots] chỉ gồm các ô đang dùng để ô trống không chiếm chỗ. Budget <= 0 hoặc danh sách rỗng thì mọi ô nhận 0.
 */
fun slotCapsPx(budgetPx: Int, slots: List<StatusBarSlot>): Map<StatusBarSlot, Float> {
    val total = slots.sumOf { it.weightDp.toDouble() }.toFloat()
    if (budgetPx <= 0 || total <= 0f) return slots.associateWith { 0f }
    return slots.associateWith { budgetPx * it.weightDp / total }
}

/**
 * Chiều cao tối đa (px) của phần tử có hộp tỉ lệ [aspect] = rộng / cao: không vượt [barLimitPx] lẫn hộp bề rộng [capWidthPx] của ô.
 * Không bao giờ âm; [aspect] <= 0 coi như không bị chặn bởi bề rộng.
 */
fun slotMaxHeightPx(barLimitPx: Float, capWidthPx: Float, aspect: Float): Float {
    val byWidth = if (aspect > 0f) capWidthPx / aspect else barLimitPx
    return minOf(barLimitPx, byWidth).coerceAtLeast(0f)
}

/** Cỡ hiệu lực (px) = cỡ slider [valuePx] nhưng không vượt [maxHeightPx]; không âm. */
fun slotSizePx(valuePx: Float, maxHeightPx: Float): Float = minOf(valuePx, maxHeightPx).coerceAtLeast(0f)
