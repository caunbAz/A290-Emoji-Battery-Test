package com.ag.sampleadsfirstflow.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.model.StickerPlacement
import com.ag.sampleadsfirstflow.ui.component.AnimatedStyle
import com.ag.sampleadsfirstflow.ui.component.StatusBarPreview
import com.ag.sampleadsfirstflow.ui.component.safeClick
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText

/**
 * Vùng đặt sticker: tương ứng dải trên cùng của màn hình thật, thu nhỏ theo bề rộng.
 * [StickerGeometry] quy đổi giữa hai bên và giữ sticker nằm trong vùng.
 */
@Composable
fun StickerCanvas(
    settings: EmojiBatterySettings,
    catalog: EmojiCatalog,
    screen: IntSize,
    onGeometry: (StickerGeometry) -> Unit,
    onChange: (StickerPlacement) -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).border(1.dp, AppColors.Divider, RoundedCornerShape(24.dp)),
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        val geometry = StickerGeometry(constraints.maxWidth, constraints.maxHeight, screen.width, screen.height, density.density)
        SideEffect { onGeometry(geometry) }
        StatusBarPreview(settings, catalog, shape = RoundedCornerShape(0.dp))
        if (settings.stickers.isEmpty()) {
            Text(
                stringResource(R.string.sticker_hint),
                Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                style = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary),
                textAlign = TextAlign.Center,
            )
        }
        settings.stickers.forEach { placement ->
            key(placement.id) { StickerItem(placement, catalog, geometry, onChange, onRemove) }
        }
    }
}

private val FRAME_PADDING = 8.dp
private val HANDLE = 24.dp

@Composable
private fun StickerItem(
    placement: StickerPlacement,
    catalog: EmojiCatalog,
    geometry: StickerGeometry,
    onChange: (StickerPlacement) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val item = catalog.sticker(placement.id) ?: return
    val density = LocalDensity.current
    val current by rememberUpdatedState(placement)
    val currentOnChange by rememberUpdatedState(onChange)
    val side = with(density) { geometry.sidePx(placement).toDp() }
    // Khung và hai nút nằm quanh ảnh; toạ độ lưu là của ảnh.
    val inset = FRAME_PADDING + HANDLE / 2
    Box(
        Modifier
            .absoluteOffset(
                x = with(density) { (placement.x * geometry.width).toDp() } - inset,
                y = with(density) { (placement.y * geometry.height).toDp() } - inset,
            )
            .size(side + inset * 2)
            .pointerInput(geometry) {
                detectDragGestures { change, drag ->
                    change.consume()
                    currentOnChange(geometry.move(current, drag.x, drag.y))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize().padding(HANDLE / 2)) {
            drawRoundRect(
                AppColors.StickerFrame,
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
            )
        }
        AnimatedStyle(item, Modifier.fillMaxSize().padding(inset))
        Handle(
            R.drawable.ic_eb_sticker_delete,
            stringResource(R.string.delete_sticker),
            Modifier.align(AbsoluteAlignment.TopRight).safeClick { onRemove(placement.id) },
            AppColors.Danger,
        )
        Handle(
            R.drawable.ic_eb_refresh,
            stringResource(R.string.resize_sticker),
            Modifier.align(AbsoluteAlignment.BottomRight).pointerInput(geometry) {
                detectDragGestures { change, drag ->
                    change.consume()
                    currentOnChange(geometry.resize(current, (drag.x + drag.y) / 2f))
                }
            },
            AppColors.StickerFrame,
        )
    }
}

@Composable
private fun Handle(icon: Int, description: String, modifier: Modifier, color: Color) {
    Box(modifier.size(HANDLE).background(color, CircleShape).border(1.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), description, Modifier.size(16.dp), tint = Color.Unspecified)
    }
}
