package com.ag.sampleadsfirstflow.data.model

/**
 * Vị trí một sticker trong vùng preview của màn Stickers, độc lập độ phân giải.
 * [x], [y]: góc trên-trái ảnh sticker, tỉ lệ 0..1 theo chiều rộng / cao vùng preview. [sizeDp]: cạnh ảnh (vuông).
 * [screen]: hình vuông của ảnh trên màn hình thật lúc Save (overlay vẽ đúng chỗ này); null = chưa Save.
 */
data class StickerPlacement(
    val id: Int,
    val x: Float,
    val y: Float,
    val sizeDp: Float,
    val screen: StickerScreenRect? = null,
)

/** Toạ độ px tuyệt đối trên màn hình + kích thước màn hình lúc Save (màn đổi kích thước / xoay thì overlay ẩn sticker). */
data class StickerScreenRect(val left: Int, val top: Int, val size: Int, val screenWidth: Int, val screenHeight: Int)
