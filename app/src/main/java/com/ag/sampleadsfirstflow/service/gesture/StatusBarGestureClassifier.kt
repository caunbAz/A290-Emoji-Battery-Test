package com.ag.sampleadsfirstflow.service.gesture

import com.ag.sampleadsfirstflow.data.model.StatusBarGesture
import kotlin.math.abs

/** Phân loại cú vuốt trên status bar thành cử chỉ. Thuần Kotlin, không phụ thuộc Android. */
object StatusBarGestureClassifier {

    /**
     * [dx], [dy]: độ dời (px) từ điểm chạm xuống tới điểm nhả (dy dương = xuống). Trục dài hơn thắng;
     * dưới [minDistance] hoặc vuốt lên → null.
     */
    fun classify(dx: Float, dy: Float, minDistance: Float): StatusBarGesture? {
        val absX = abs(dx)
        val absY = abs(dy)
        if (maxOf(absX, absY) < minDistance) return null
        return if (absY > absX) {
            if (dy > 0f) StatusBarGesture.SWIPE_DOWN else null
        } else {
            if (dx > 0f) StatusBarGesture.SWIPE_LEFT_TO_RIGHT else StatusBarGesture.SWIPE_RIGHT_TO_LEFT
        }
    }
}
