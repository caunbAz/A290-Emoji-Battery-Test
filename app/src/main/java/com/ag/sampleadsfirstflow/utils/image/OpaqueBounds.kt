package com.ag.sampleadsfirstflow.utils.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation
import java.security.MessageDigest

private const val OPAQUE_ALPHA_THRESHOLD = 16

/** Hình chữ nhật nhỏ nhất chứa phần nhìn thấy của ảnh; ảnh trong suốt hoàn toàn thì trả cả khung. */
fun Bitmap.opaqueBounds(): Rect {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    var left = width
    var top = height
    var right = 0
    var bottom = 0
    for (y in 0 until height) {
        for (x in 0 until width) {
            if (Color.alpha(pixels[y * width + x]) <= OPAQUE_ALPHA_THRESHOLD) continue
            if (x < left) left = x
            if (x + 1 > right) right = x + 1
            if (y < top) top = y
            if (y + 1 > bottom) bottom = y + 1
        }
    }
    return if (right == 0) Rect(0, 0, width, height) else Rect(left, top, right, bottom)
}

/** Cắt bỏ viền trong suốt quanh ảnh. */
class TrimTransparent : BitmapTransformation() {
    override fun transform(pool: BitmapPool, toTransform: Bitmap, outWidth: Int, outHeight: Int): Bitmap {
        val bounds = toTransform.opaqueBounds()
        if (bounds.width() == toTransform.width && bounds.height() == toTransform.height) return toTransform
        return Bitmap.createBitmap(toTransform, bounds.left, bounds.top, bounds.width(), bounds.height())
    }

    override fun updateDiskCacheKey(messageDigest: MessageDigest) = messageDigest.update(ID.toByteArray(CHARSET))

    override fun equals(other: Any?): Boolean = other is TrimTransparent

    override fun hashCode(): Int = ID.hashCode()

    private companion object {
        const val ID = "com.ag.sampleadsfirstflow.utils.image.TrimTransparent"
    }
}

/** Vector đã cắt viền trong suốt (vẽ một lần ra bitmap), dùng cho icon nhỏ trên status bar giả. */
class TrimmedIcons(private val context: Context) {

    private val cache = HashMap<Int, BitmapDrawable>()

    fun get(@DrawableRes res: Int): BitmapDrawable? = cache[res] ?: load(res)?.also { cache[res] = it }

    /** Tỉ lệ rộng / cao của phần nhìn thấy. */
    fun aspect(@DrawableRes res: Int): Float = get(res)?.bitmap?.let { it.width.toFloat() / it.height } ?: 1f

    private fun load(@DrawableRes res: Int): BitmapDrawable? {
        val drawable = AppCompatResources.getDrawable(context, res) ?: return null
        val bitmap = createBitmap(drawable.intrinsicWidth.coerceAtLeast(1), drawable.intrinsicHeight.coerceAtLeast(1))
        drawable.setBounds(0, 0, bitmap.width, bitmap.height)
        drawable.draw(android.graphics.Canvas(bitmap))
        val bounds = bitmap.opaqueBounds()
        return Bitmap.createBitmap(bitmap, bounds.left, bounds.top, bounds.width(), bounds.height()).toDrawable(context.resources)
    }
}
