package com.ag.sampleadsfirstflow.ui.component

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.integerArrayResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText
import kotlin.math.roundToInt

private const val CLICK_THROTTLE_MS = 400L

/** Bấm có chặn nhấn đúp: mở màn hai lần khi bấm nhanh là lỗi hay gặp nhất của điều hướng. */
fun Modifier.safeClick(enabled: Boolean = true, role: Role = Role.Button, onClick: () -> Unit): Modifier = composed {
    var lastClick by remember { mutableLongStateOf(0L) }
    val current by rememberUpdatedState(onClick)
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = ripple(), enabled = enabled, role = role) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastClick >= CLICK_THROTTLE_MS) {
            lastClick = now
            current()
        }
    }
}

/** Nền chung: xanh mint nhạt ở trên tan dần sang trắng. */
@Composable
fun ScreenBackground(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(260.dp).background(Brush.verticalGradient(listOf(AppColors.ScreenTop, Color.White))))
        Column(Modifier.fillMaxSize().padding(top = LocalTopInset.current), content = content)
    }
}

@Composable
fun BrandHeader(title: String, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = appText(26, FontWeight.ExtraBold, 30), maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton(R.drawable.ic_eb_settings, stringResource(R.string.settings), onSettings)
    }
}

/** Header màn con; [onApply] null thì là màn chỉ xem: không có nút Apply, tiêu đề nhỏ hơn. */
@Composable
fun EditorHeader(title: String, onBack: () -> Unit, onApply: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(start = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(R.drawable.ic_eb_back, stringResource(R.string.back), onBack)
        Text(
            title,
            Modifier.weight(1f),
            style = if (onApply != null) appText(20, FontWeight.ExtraBold, 28) else appText(18, FontWeight.Bold, 28),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onApply != null) {
            PrimaryButton(stringResource(R.string.apply), onApply, Modifier.width(96.dp), height = 40.dp)
        }
    }
}

@Composable
fun IconButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp).clip(CircleShape).safeClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), description, Modifier.size(24.dp), tint = Color.Unspecified)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 52.dp, enabled: Boolean = true) = AppButton(
    text = text,
    onClick = onClick,
    modifier = modifier,
    height = height,
    background = if (enabled) AppColors.Primary else AppColors.Disabled,
    color = if (enabled) Color.White else AppColors.DisabledText,
    enabled = enabled,
)

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 52.dp) =
    AppButton(text, onClick, modifier, height, AppColors.PrimarySoft, AppColors.Primary, enabled = true)

@Composable
private fun AppButton(text: String, onClick: () -> Unit, modifier: Modifier, height: Dp, background: Color, color: Color, enabled: Boolean) {
    Box(
        modifier.height(height).clip(RoundedCornerShape(28.dp)).background(background).safeClick(enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, Modifier.padding(horizontal = 8.dp), style = appText(16, FontWeight.Bold, color = color), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Switch của thẻ bật / tắt lớn. */
@Composable
fun PowerSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val color by animateColorAsState(if (checked) AppColors.Primary else AppColors.SwitchOff, label = "track")
    val offset by animateDpAsState(if (checked) 30.dp else 4.dp, label = "thumb")
    Box(modifier.size(60.dp, 34.dp).clip(CircleShape).background(color), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.offset(x = offset).size(26.dp).background(Color.White, CircleShape))
    }
}

/** Switch trong dòng danh sách. */
@Composable
private fun RowSwitch(checked: Boolean) {
    val track by animateColorAsState(if (checked) AppColors.Primary else Color.White, label = "track")
    val thumbSize by animateDpAsState(if (checked) 24.dp else 16.dp, label = "thumbSize")
    val offset by animateDpAsState(if (checked) 24.dp else 8.dp, label = "thumb")
    Box(
        Modifier
            .size(52.dp, 32.dp)
            .clip(CircleShape)
            .background(track)
            .border(if (checked) 0.dp else 2.dp, if (checked) Color.Transparent else AppColors.TextSecondary, CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.offset(x = offset).size(thumbSize).background(if (checked) Color.White else AppColors.TextSecondary, CircleShape))
    }
}

/** Thẻ bật / tắt ở đầu màn; bấm chỗ nào trên thẻ cũng đổi. */
@Composable
fun PowerCard(
    title: String,
    message: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    switchModifier: Modifier = Modifier,
    @DrawableRes image: Int = R.drawable.img_pip,
    background: Brush = AppColors.PowerGradient,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(shape)
            .background(background)
            .toggleable(checked, role = Role.Switch) { onToggle() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(image), null, Modifier.size(80.dp))
        Column(Modifier.weight(1f).padding(start = 8.dp, end = 8.dp)) {
            Text(title, style = appText(16, FontWeight.ExtraBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(message, style = appText(12, FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        PowerSwitch(checked, switchModifier)
    }
}

@Composable
fun SwitchRow(
    title: String,
    message: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    height: Dp = 64.dp,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Card)
            .toggleable(checked, role = Role.Switch) { onToggle() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Image(painterResource(icon), null, Modifier.padding(end = 12.dp).size(40.dp))
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = appText(16, FontWeight.Bold, 24), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(message, style = appText(12, FontWeight.Medium, 16, AppColors.TextSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RowSwitch(checked)
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(R.drawable.ic_eb_star), null, Modifier.size(16.dp), tint = Color.Unspecified)
        Text(text, style = appText(18, FontWeight.Bold, 28))
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(text, modifier, style = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary), textAlign = align)

/** Slider bước 1; [range] rỗng hoặc một giá trị thì thumb đứng yên. */
@Composable
fun SliderRow(label: String, value: Int, valueText: String, range: IntRange, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val span = (range.last - range.first).coerceAtLeast(0)
    val shown = value.coerceIn(range.first, range.last.coerceAtLeast(range.first))
    val fraction = if (span == 0) 0f else (shown - range.first) / span.toFloat()
    val currentOnChange by rememberUpdatedState(onChange)
    val currentValue by rememberUpdatedState(shown)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(modifier.fillMaxWidth()) {
        Row {
            FieldLabel(label, Modifier.weight(1f))
            Text(valueText, style = appText(14, FontWeight.Bold, 20, AppColors.Primary))
        }
        BoxWithConstraints(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(36.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(shown.toFloat(), range.first.toFloat()..range.last.coerceAtLeast(range.first).toFloat())
                    setProgress { target ->
                        currentOnChange(target.roundToInt().coerceIn(range.first, range.first + span))
                        true
                    }
                }
                .pointerInput(range, isRtl) {
                    detectTapGestures { currentOnChange(valueAt(it.x, size.width, THUMB.toPx(), range.first, span, isRtl)) }
                }
                .pointerInput(range, isRtl) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val next = valueAt(change.position.x, size.width, THUMB.toPx(), range.first, span, isRtl)
                        if (next != currentValue) currentOnChange(next)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val thumbStart = (maxWidth - THUMB) * fraction
            Box(Modifier.fillMaxWidth().height(8.dp).background(AppColors.Border, CircleShape))
            Box(Modifier.width(thumbStart + THUMB / 2).height(8.dp).background(AppColors.Primary, CircleShape))
            Box(Modifier.offset(x = thumbStart).size(THUMB).background(Color.White, CircleShape).border(2.dp, AppColors.Primary, CircleShape))
        }
    }
}

private val THUMB = 24.dp

private fun valueAt(x: Float, width: Int, thumbPx: Float, first: Int, span: Int, isRtl: Boolean): Int {
    val track = (width - thumbPx).coerceAtLeast(1f)
    val fraction = ((x - thumbPx / 2) / track).coerceIn(0f, 1f)
    return first + ((if (isRtl) 1f - fraction else fraction) * span).roundToInt()
}

/** Bảng màu icon; [selected] là index trong `R.array.icon_colors`. */
@Composable
fun ColorPicker(title: String, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, swatch: Dp = 48.dp, contentPadding: PaddingValues = PaddingValues(), titleStyle: TextStyle = appText(14, FontWeight.Bold, 20)) {
    val colors = integerArrayResource(R.array.icon_colors)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.padding(contentPadding), style = titleStyle)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = contentPadding) {
            itemsIndexed(colors.toList()) { index, color ->
                val isSelected = index == selected
                Box(
                    Modifier
                        .size(swatch)
                        .clip(CircleShape)
                        .border(if (isSelected) 2.dp else 0.dp, if (isSelected) AppColors.Primary else Color.Transparent, CircleShape)
                        .clickable(role = Role.RadioButton) { onSelect(index) }
                        .semantics {
                            contentDescription = "$title ${index + 1}"
                            this.selected = isSelected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(if (isSelected) swatch * 0.75f else swatch * 0.67f).background(Color(color), CircleShape).border(1.dp, AppColors.Border, CircleShape))
                }
            }
        }
    }
}

/** Ô chọn một trong nhiều: viền xanh khi [selected]. */
@Composable
fun SelectTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    background: Color = Color.White,
    selectedBackground: Color = background,
    border: Color = AppColors.Border,
    content: @Composable BoxScope.() -> Unit,
) = Box(
    modifier
        .clip(shape)
        .background(if (selected) selectedBackground else background)
        .border(if (selected) 2.dp else 1.dp, if (selected) AppColors.Primary else border, shape)
        .clickable(role = Role.RadioButton, onClick = onClick)
        .semantics { this.selected = selected },
    contentAlignment = Alignment.Center,
    content = content,
)

@Composable
fun EmptyMessage(modifier: Modifier = Modifier) = Text(
    stringResource(R.string.empty_list),
    modifier.fillMaxWidth().padding(24.dp),
    style = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary),
    textAlign = TextAlign.Center,
)
