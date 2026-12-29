package com.ag.sampleadsfirstflow.service.statusbar

import android.content.Context
import com.ag.sampleadsfirstflow.service.overlay.common.statusBarHeightPx

/** Số đo status bar của máy cho các màn cài đặt. */
class StatusBarMetrics(private val context: Context) {

    /**
     * Chiều cao thật (dp, làm tròn xuống để không vượt bar) của status bar giả = max(status bar thật, [savedHeightDp]),
     * giống cách overlay tính chiều cao cửa sổ. Đây là cỡ lớn nhất một mục trên bar còn hiển thị đủ.
     */
    fun realBarHeightDp(savedHeightDp: Int): Int =
        maxOf((statusBarHeightPx(context) / context.resources.displayMetrics.density).toInt(), savedHeightDp)
}
