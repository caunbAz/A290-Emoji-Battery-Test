package com.ag.sampleadsfirstflow.service.overlay.common

import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.View
import android.view.WindowManager

/**
 * Tạo LayoutParams cho cửa sổ `TYPE_ACCESSIBILITY_OVERLAY` (không focus, tràn màn hình, tràn vào vùng tai thỏ).
 * [touchable] = false thêm FLAG_NOT_TOUCHABLE để cử chỉ xuyên qua overlay.
 */
fun accessibilityOverlayParams(width: Int, height: Int, gravity: Int, touchable: Boolean): WindowManager.LayoutParams {
    var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    if (!touchable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
    return WindowManager.LayoutParams(
        width,
        height,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        flags,
        PixelFormat.TRANSLUCENT,
    ).apply {
        this.gravity = gravity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }
}

/** Thêm [view] vào cửa sổ; trả về false (và log kèm [what]) nếu hệ thống từ chối (IllegalState / IllegalArgument / BadToken). */
fun WindowManager.addViewSafely(view: View, params: WindowManager.LayoutParams, tag: String, what: String): Boolean =
    try {
        addView(view, params)
        true
    } catch (e: RuntimeException) {
        Log.e(tag, "Không thêm được overlay $what", e)
        false
    }

/** Cập nhật layout của [view]; trả về false (và log kèm [what]) nếu hệ thống từ chối. */
fun WindowManager.updateViewLayoutSafely(view: View, params: WindowManager.LayoutParams, tag: String, what: String): Boolean =
    try {
        updateViewLayout(view, params)
        true
    } catch (e: RuntimeException) {
        Log.e(tag, "Không cập nhật được overlay $what", e)
        false
    }

/** Gỡ [view] ngay lập tức; log (kèm [what]) nếu view đã bị gỡ hoặc hệ thống từ chối. */
fun WindowManager.removeViewSafely(view: View, tag: String, what: String) {
    try {
        removeViewImmediate(view)
    } catch (e: RuntimeException) {
        Log.e(tag, "Không gỡ được overlay $what", e)
    }
}
