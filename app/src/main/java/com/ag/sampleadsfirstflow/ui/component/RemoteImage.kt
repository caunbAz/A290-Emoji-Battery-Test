package com.ag.sampleadsfirstflow.ui.component

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.ag.sampleadsfirstflow.data.model.StyleItem
import com.ag.sampleadsfirstflow.utils.image.TrimTransparent
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition

/** Ảnh từ server, nạp bằng Glide. Chưa có ảnh ([url] null, đang tải, lỗi) thì để trống. [trim] = cắt viền trong suốt. */
@Composable
fun RemoteImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    trim: Boolean = false,
) {
    val context = LocalContext.current.applicationContext
    var bitmap by remember(url, trim) { mutableStateOf<ImageBitmap?>(null) }
    DisposableEffect(url, trim) {
        if (url == null) return@DisposableEffect onDispose { }
        val glide = Glide.with(context)
        val target = object : CustomTarget<Bitmap>(Target.SIZE_ORIGINAL, Target.SIZE_ORIGINAL) {
            override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                bitmap = resource.asImageBitmap()
            }

            // Glide có thể tái dùng bitmap sau khi clear nên phải thôi vẽ ngay.
            override fun onLoadCleared(placeholder: Drawable?) {
                bitmap = null
            }
        }
        val request = glide.asBitmap().load(url)
        (if (trim) request.transform(TrimTransparent()) else request).into(target)
        onDispose { glide.clear(target) }
    }
    Box(modifier) {
        bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = contentScale) }
    }
}

/** Ảnh tĩnh của [item], tải xong Lottie thì chạy lặp. */
@Composable
fun AnimatedStyle(item: StyleItem, modifier: Modifier = Modifier) {
    val lottieUrl = item.lottieUrl
    if (lottieUrl == null) {
        RemoteImage(item.url, modifier)
        return
    }
    val composition by rememberLottieComposition(LottieCompositionSpec.Url(lottieUrl))
    if (composition == null) RemoteImage(item.url, modifier)
    else LottieAnimation(composition, modifier, iterations = LottieConstants.IterateForever)
}
