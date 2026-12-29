package com.ag.sampleadsfirstflow.service.overlay

/** Logic thuần (không phụ thuộc Android) chia chỗ quanh tai thỏ / đục lỗ thật trên status bar giả. */
object NotchPlacement {

    /** Bề rộng tối đa (px) của nhóm nội dung bên trái / phải vật lý của status bar giả. */
    data class SideWidths(val left: Int, val right: Int)

    /** Chia chỗ cho hai nhóm nội dung, mỗi nhóm tới giữa màn; [paddingLeftPx] / [paddingRightPx] là lề ngang của hàng nội dung. Không âm. */
    fun sideWidths(screenWidthPx: Int, paddingLeftPx: Int, paddingRightPx: Int): SideWidths {
        val center = screenWidthPx / 2
        return SideWidths(
            left = maxOf(0, center - paddingLeftPx),
            right = maxOf(0, screenWidthPx - center - paddingRightPx),
        )
    }
}
