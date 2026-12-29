package com.ag.sampleadsfirstflow.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.integerArrayResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.DateTemplate
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.model.displayedBatteryPercent
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarMetrics
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarSlot
import com.ag.sampleadsfirstflow.service.statusbar.slotCapsPx
import com.ag.sampleadsfirstflow.service.statusbar.slotMaxHeightPx
import com.ag.sampleadsfirstflow.service.statusbar.slotSizePx
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.Roboto
import com.ag.sampleadsfirstflow.utils.image.TrimmedIcons
import org.koin.compose.koinInject
import java.util.Date

internal const val PREVIEW_TIME = "09:41"
internal const val PREVIEW_PERCENT = 85
private const val MEASURE_SP = 100
private val GAP = 4.dp

/**
 * Status bar mẫu vẽ từ [settings], cùng cách chia chỗ với overlay thật và thu nhỏ theo bề rộng khung.
 * Phần chỉ hiện theo trạng thái máy (hotspot, loại mạng, sạc) chỉ được vẽ khi đang chỉnh nó ([focus]).
 */
@Composable
fun StatusBarPreview(settings: EmojiBatterySettings, catalog: EmojiCatalog, modifier: Modifier = Modifier, focus: CustomIconType? = null, shape: Shape = CircleShape) {
    val metrics = koinInject<StatusBarMetrics>()
    val palette = integerArrayResource(R.array.icon_colors)
    val density = LocalDensity.current
    val screenWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val context = LocalContext.current
    val icons = remember(context) { TrimmedIcons(context) }
    val measurer = rememberTextMeasurer()

    fun palette(index: Int?): Color? = index?.let(palette::getOrNull)?.let(::Color)
    val contentColor = palette(settings.contentColorIndex ?: catalog.defaultColorIndex(settings.themeId)) ?: AppColors.Text
    fun color(type: CustomIconType) = palette(settings.customIcon(type).colorIndex) ?: contentColor
    fun visible(type: CustomIconType) = settings.customIcon(type).visible || focus == type

    val textStyle = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Bold, fontSize = MEASURE_SP.sp)
    /** Tỉ lệ rộng / cao và cỡ chữ (sp) trên mỗi px chiều cao dòng. */
    fun measure(text: String): Pair<Float, Float> {
        val size = measurer.measure(text, textStyle, maxLines = 1).size
        return size.width / size.height.toFloat() to MEASURE_SP / size.height.toFloat()
    }

    BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        val scale = if (screenWidth > 0.dp) maxWidth / screenWidth else 1f
        val barHeight = metrics.realBarHeightDp(settings.barHeightDp).dp * scale
        fun px(dp: Dp) = with(density) { dp.toPx() }
        fun dp(px: Float) = with(density) { px.toDp() }

        val showTime = visible(CustomIconType.DATE_TIME)
        val showDate = showTime && settings.showDate
        val dateText = DateTemplate.of(settings.dateTemplateIndex).format(remember { Date() })
        val percentText = stringResource(R.string.percent_format, displayedBatteryPercent(PREVIEW_PERCENT, settings.trollEnabled, settings.trollPercent).orEmpty())
        val dataText = EmojiBatteryCatalog.dataTypes.getOrElse(settings.dataTypeIndex) { EmojiBatteryCatalog.dataTypes.first() }
        val chargeIcon = EmojiBatteryCatalog.charges.getOrElse(settings.chargeIndex) { EmojiBatteryCatalog.charges.first() }

        val barPx = px(barHeight)
        val timeLimit = slotMaxHeightPx(barPx, px(maxWidth) / 4, measure(PREVIEW_TIME).first)
        val timePx = slotSizePx(px(settings.customIcon(CustomIconType.DATE_TIME).sizeDp.dp * scale), timeLimit)
        val timeWidth = if (showTime) timePx * measure(PREVIEW_TIME).first else 0f

        // Khung bo tròn hai đầu nên thêm một chút lề để nội dung không chạm góc.
        val left = settings.marginLeftDp.dp * scale + 4.dp
        val right = settings.marginRightDp.dp * scale + 4.dp
        val slots = StatusBarSlot.entries.filter {
            when (it) {
                StatusBarSlot.DATE -> showDate
                StatusBarSlot.HOTSPOT -> focus == CustomIconType.HOTSPOT
                else -> true
            }
        } + StatusBarSlot.NETWORK // sóng và máy bay cùng hiện ở bản mẫu
        val caps = slotCapsPx((px(maxWidth - left - right) - timeWidth - px(GAP) * slots.size).toInt(), slots)
        fun sizePx(slot: StatusBarSlot, valueDp: Int, aspect: Float = 1f) =
            slotSizePx(px(valueDp.dp * scale), slotMaxHeightPx(barPx, caps[slot] ?: 0f, aspect))

        @Composable
        fun Label(text: String, heightPx: Float, color: Color) = Text(
            text,
            style = textStyle.copy(fontSize = (measure(text).second * heightPx).sp, color = color),
            maxLines = 1,
            softWrap = false,
        )

        @Composable
        fun Glyph(@DrawableRes res: Int, type: CustomIconType, slot: StatusBarSlot) = Image(
            painterResource(res), null,
            Modifier.size(dp(sizePx(slot, settings.customIcon(type).sizeDp))),
            colorFilter = ColorFilter.tint(color(type)),
        )

        Box(Modifier.fillMaxWidth().height(barHeight).clip(shape).background(Color.White).border(1.dp, AppColors.Divider, shape)) {
            RemoteImage(catalog.theme(settings.themeId)?.url, Modifier.fillMaxSize(), ContentScale.Crop)
            val notch = EmojiBatteryCatalog.notch(settings.notchStyleId)?.takeIf { settings.notchVisible }
            if (notch != null) {
                val notchHeight = minOf(42.dp * scale, barHeight)
                Image(painterResource(notch), null, Modifier.align(Alignment.TopCenter).size(notchHeight * (240f / 42f), notchHeight))
            }
            // Lề trái / phải trong cấu hình là lề vật lý, không đảo theo RTL.
            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Row(
                Modifier.fillMaxSize().padding(start = if (isRtl) right else left, end = if (isRtl) left else right),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showTime) Label(PREVIEW_TIME, timePx, color(CustomIconType.DATE_TIME))
                if (showDate) {
                    Spacer(Modifier.width(GAP))
                    val size = settings.customIcon(CustomIconType.DATE_TIME).sizeDp
                    Label(dateText, sizePx(StatusBarSlot.DATE, size, measure(dateText).first), color(CustomIconType.DATE_TIME))
                }
                if (visible(CustomIconType.RINGER)) {
                    Spacer(Modifier.width(GAP))
                    Glyph(R.drawable.ic_status_ringer, CustomIconType.RINGER, StatusBarSlot.RINGER)
                }
                val emotion = catalog.emotion(settings.emotionStyleId).takeIf { settings.showEmotion || focus == CustomIconType.EMOTION }
                if (emotion != null) {
                    Spacer(Modifier.width(GAP))
                    RemoteImage(emotion.url, Modifier.size(dp(sizePx(StatusBarSlot.EMOTION, settings.customIcon(CustomIconType.EMOTION).sizeDp))), trim = true)
                }
                val animation = catalog.animation(settings.animationStyleId).takeIf { settings.animationEnabled }
                if (animation != null) {
                    Spacer(Modifier.width(GAP))
                    AnimatedStyle(animation, Modifier.size(dp(sizePx(StatusBarSlot.ANIMATION, settings.animationSizeDp))))
                }
                Spacer(Modifier.weight(1f))
                if (focus == CustomIconType.HOTSPOT) {
                    Glyph(R.drawable.ic_status_hotspot, CustomIconType.HOTSPOT, StatusBarSlot.HOTSPOT)
                    Spacer(Modifier.width(GAP))
                }
                if (visible(CustomIconType.AIRPLANE)) {
                    Glyph(R.drawable.ic_status_airplane, CustomIconType.AIRPLANE, StatusBarSlot.NETWORK)
                    Spacer(Modifier.width(GAP))
                }
                if (visible(CustomIconType.SIGNAL)) {
                    Glyph(R.drawable.ic_status_signal, CustomIconType.SIGNAL, StatusBarSlot.NETWORK)
                    Spacer(Modifier.width(GAP))
                }
                if (focus == CustomIconType.DATA) {
                    val size = settings.customIcon(CustomIconType.DATA).sizeDp
                    Label(dataText, sizePx(StatusBarSlot.WIFI_DATA, size, measure(dataText).first), color(CustomIconType.DATA))
                    Spacer(Modifier.width(GAP))
                } else if (visible(CustomIconType.WIFI)) {
                    Glyph(R.drawable.ic_status_wifi, CustomIconType.WIFI, StatusBarSlot.WIFI_DATA)
                    Spacer(Modifier.width(GAP))
                }
                Label(
                    percentText,
                    sizePx(StatusBarSlot.PERCENT, settings.percentSizeDp, measure(percentText).first),
                    palette(settings.percentColorIndex) ?: contentColor,
                )
                Spacer(Modifier.width(GAP))
                EmojiBattery(
                    catalog.battery(settings.batteryId)?.url,
                    catalog.emoji(settings.emojiId)?.url,
                    Modifier.size(dp(sizePx(StatusBarSlot.EMOJI_BATTERY, settings.emojiBatterySizeDp))),
                )
                if (focus == CustomIconType.CHARGE) {
                    Spacer(Modifier.width(GAP))
                    val aspect = remember(chargeIcon) { icons.aspect(chargeIcon) }
                    val height = dp(sizePx(StatusBarSlot.CHARGE, settings.customIcon(CustomIconType.CHARGE).sizeDp, aspect))
                    TrimmedIcon(icons, chargeIcon, color(CustomIconType.CHARGE), Modifier.size(height * aspect, height))
                }
            }
        }
    }
}

@Composable
private fun TrimmedIcon(icons: TrimmedIcons, @DrawableRes res: Int, color: Color, modifier: Modifier) {
    val bitmap = remember(res) { icons.get(res)?.bitmap?.asImageBitmap() } ?: return
    Image(bitmap, null, modifier, colorFilter = ColorFilter.tint(color))
}

/** Pin và emoji cùng khung vuông nên chỉ cần chồng khít. */
@Composable
fun EmojiBattery(batteryUrl: String?, emojiUrl: String?, modifier: Modifier = Modifier) {
    Box(modifier) {
        RemoteImage(batteryUrl, Modifier.fillMaxSize())
        RemoteImage(emojiUrl, Modifier.fillMaxSize())
    }
}
