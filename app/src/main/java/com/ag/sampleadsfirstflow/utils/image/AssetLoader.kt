package com.ag.sampleadsfirstflow.utils.image

import android.graphics.Bitmap
import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.StyleItem
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target

/**
 * Nạp ảnh remote vào view. Gọi lại với cùng [url] thì bỏ qua (overlay vẽ lại liên tục không bị nháy).
 * [url] null (chưa cấu hình server) hoặc tải lỗi thì hiện [fallback]. [trim] = cắt viền trong suốt quanh ảnh.
 */
fun ImageView.loadAsset(
    url: String?,
    trim: Boolean = false,
    @DrawableRes fallback: Int = 0,
    onReady: ((Bitmap) -> Unit)? = null,
) {
    val key = url ?: "res:$fallback"
    if (getTag(R.id.asset_url) == key) return
    setTag(R.id.asset_url, key)
    val glide = Glide.with(context.applicationContext)
    if (url == null) {
        glide.clear(this)
        if (fallback != 0) setImageResource(fallback) else setImageDrawable(null)
        return
    }
    val request = glide.asBitmap().load(url).error(fallback).listener(object : RequestListener<Bitmap> {
        override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<Bitmap>, isFirstResource: Boolean): Boolean {
            // Cho phép thử lại ở lần vẽ sau.
            if (getTag(R.id.asset_url) == key) setTag(R.id.asset_url, null)
            return false
        }

        override fun onResourceReady(resource: Bitmap, model: Any, target: Target<Bitmap>?, dataSource: DataSource, isFirstResource: Boolean): Boolean {
            onReady?.invoke(resource)
            return false
        }
    })
    // Cắt viền trên ảnh gốc: để Glide thu nhỏ trước theo view thì phần còn lại sẽ bị mờ.
    (if (trim) request.override(Target.SIZE_ORIGINAL).transform(TrimTransparent()) else request).into(this)
}

/** Hiện [item]: ảnh tĩnh trước, tải xong Lottie thì chạy lặp. Gọi lại với cùng item thì animation chạy tiếp, không nạp lại. */
fun LottieAnimationView.showStyle(item: StyleItem) {
    val key = "${item.url}|${item.lottieUrl}"
    if (tag == key) {
        if (composition != null && !isAnimating) resumeAnimation()
        return
    }
    tag = key
    cancelAnimation()
    setTag(R.id.asset_url, null)
    loadAsset(item.url)
    val lottieUrl = item.lottieUrl ?: return
    LottieCompositionFactory.fromUrl(context.applicationContext, lottieUrl)
        .addListener { composition ->
            if (tag != key) return@addListener
            Glide.with(context.applicationContext).clear(this)
            setComposition(composition)
            repeatCount = LottieDrawable.INFINITE
            playAnimation()
        }
        .addFailureListener { if (tag == key) tag = null }
}

/** Dừng Lottie và bỏ ảnh đang hiện. */
fun LottieAnimationView.clearStyle() {
    tag = null
    cancelAnimation()
    loadAsset(null)
}
