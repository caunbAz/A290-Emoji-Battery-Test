package com.ag.sampleadsfirstflow.service.overlay.common

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.util.Size
import android.view.WindowManager

private const val FALLBACK_STATUS_BAR_DP = 24

/** Đọc dimen hệ thống (android:dimen/[name]) theo px; null nếu ROM không có. */
fun systemDimenPx(context: Context, name: String): Int? {
    val id = context.resources.getIdentifier(name, "dimen", "android")
    return if (id > 0) context.resources.getDimensionPixelSize(id) else null
}

/** Chiều cao status bar (px); không đọc được thì dùng 24dp. */
fun statusBarHeightPx(context: Context): Int =
    systemDimenPx(context, "status_bar_height") ?: context.dpToPx(FALLBACK_STATUS_BAR_DP)

fun Context.dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

/** Kích thước tối đa của màn hình (px): cùng nguồn cho màn Stickers lúc Save và overlay sticker, khác nhau = màn đã đổi → ẩn sticker. */
fun WindowManager.screenSizePx(): Size {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return maximumWindowMetrics.bounds.let { Size(it.width(), it.height()) }
    val metrics = DisplayMetrics()
    @Suppress("DEPRECATION")
    defaultDisplay.getRealMetrics(metrics)
    return Size(metrics.widthPixels, metrics.heightPixels)
}

/** Bề rộng thật của màn hình (px, gồm cả vùng tai thỏ / thanh điều hướng). */
fun WindowManager.screenWidthPx(): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return currentWindowMetrics.bounds.width()
    val metrics = DisplayMetrics()
    @Suppress("DEPRECATION")
    defaultDisplay.getRealMetrics(metrics)
    return metrics.widthPixels
}
