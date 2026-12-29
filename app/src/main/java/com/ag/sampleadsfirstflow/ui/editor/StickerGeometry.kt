package com.ag.sampleadsfirstflow.ui.editor

import com.ag.sampleadsfirstflow.data.model.SettingLimits
import com.ag.sampleadsfirstflow.data.model.StickerPlacement
import com.ag.sampleadsfirstflow.data.model.StickerScreenRect
import kotlin.math.roundToInt

/**
 * Quy đổi vùng đặt sticker ([width] x [height] px) sang màn hình thật: mép trên và hai mép ngang trùng nhau,
 * thu nhỏ theo tỉ lệ bề rộng. `sizeDp` của sticker là cỡ trên màn hình thật.
 */
data class StickerGeometry(val width: Int, val height: Int, val screenWidth: Int, val screenHeight: Int, val density: Float) {

    private val scale = if (screenWidth > 0) width / screenWidth.toFloat() else 1f

    /** Cạnh ảnh (px) trong vùng chỉnh. */
    fun sidePx(placement: StickerPlacement): Float = placement.sizeDp * density * scale

    fun move(placement: StickerPlacement, dx: Float, dy: Float): StickerPlacement {
        val side = sidePx(placement)
        return placement.copy(
            x = (placement.x * width + dx).coerceIn(0f, (width - side).coerceAtLeast(0f)) / width,
            y = (placement.y * height + dy).coerceIn(0f, (height - side).coerceAtLeast(0f)) / height,
        )
    }

    /** Giữ góc trên-trái, không cho ảnh tràn khỏi vùng. */
    fun resize(placement: StickerPlacement, delta: Float): StickerPlacement {
        val room = minOf(width - placement.x * width, height - placement.y * height)
        val unit = density * scale
        val min = SettingLimits.MIN_STICKER_SIZE.toFloat()
        val max = maxOf(min, minOf(SettingLimits.MAX_STICKER_SIZE.toFloat(), room / unit))
        return placement.copy(sizeDp = (placement.sizeDp + delta / unit).coerceIn(min, max))
    }

    /** Sticker mới ở giữa vùng, lần lượt sang hai bên theo [index] để không chồng nút lên nhau. */
    fun create(id: Int, index: Int): StickerPlacement {
        val placement = StickerPlacement(id, 0f, 0f, SettingLimits.DEFAULT_STICKER_SIZE.toFloat())
        val side = sidePx(placement)
        // Xen kẽ hai bên tâm: 0, +1, -1, +2, -2.
        val step = (if (index % 2 == 0) -(index / 2) else index / 2 + 1) * STEP_DP * density * scale
        return move(placement, (width - side) / 2f + step, (height - side) / 2f)
    }

    fun toScreen(placement: StickerPlacement) = StickerScreenRect(
        left = (placement.x * width / scale).roundToInt(),
        top = (placement.y * height / scale).roundToInt(),
        size = (placement.sizeDp * density).roundToInt(),
        screenWidth = screenWidth,
        screenHeight = screenHeight,
    )

    private companion object {
        const val STEP_DP = 72f
    }
}
