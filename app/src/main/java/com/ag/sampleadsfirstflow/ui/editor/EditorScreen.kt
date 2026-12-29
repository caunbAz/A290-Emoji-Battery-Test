package com.ag.sampleadsfirstflow.ui.editor

import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.DateTemplate
import com.ag.sampleadsfirstflow.data.model.ImageItem
import com.ag.sampleadsfirstflow.data.model.SettingLimits
import com.ag.sampleadsfirstflow.data.model.StyleItem
import com.ag.sampleadsfirstflow.data.model.ThemeItem
import com.ag.sampleadsfirstflow.service.overlay.common.screenSizePx
import com.ag.sampleadsfirstflow.service.statusbar.SlotKey
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarSlotLimits
import com.ag.sampleadsfirstflow.ui.component.ColorPicker
import com.ag.sampleadsfirstflow.ui.component.EditorHeader
import com.ag.sampleadsfirstflow.ui.component.EmojiBattery
import com.ag.sampleadsfirstflow.ui.component.EmptyMessage
import com.ag.sampleadsfirstflow.ui.component.FieldLabel
import com.ag.sampleadsfirstflow.ui.component.LeaveDialog
import com.ag.sampleadsfirstflow.ui.component.PREVIEW_PERCENT
import com.ag.sampleadsfirstflow.ui.component.PREVIEW_TIME
import com.ag.sampleadsfirstflow.ui.component.PowerCard
import com.ag.sampleadsfirstflow.ui.component.RemoteImage
import com.ag.sampleadsfirstflow.ui.component.ScreenBackground
import com.ag.sampleadsfirstflow.ui.component.SelectTile
import com.ag.sampleadsfirstflow.ui.component.SliderRow
import com.ag.sampleadsfirstflow.ui.component.StatusBarPreview
import com.ag.sampleadsfirstflow.ui.component.SwitchRow
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText
import java.util.Date
import kotlin.math.roundToInt

/** Tab của màn Custom; [key] dùng trong route. */
enum class CustomTab(val key: String, @param:StringRes val title: Int) {
    BATTERY("battery", R.string.part_battery),
    EMOJI("emoji", R.string.part_emoji),
    THEME("theme", R.string.tab_theme),
    SETTINGS("settings", R.string.settings),
    ;

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: BATTERY
    }
}

@StringRes
fun CustomIconType.titleRes(): Int = when (this) {
    CustomIconType.AIRPLANE -> R.string.part_airplane
    CustomIconType.RINGER -> R.string.part_ringer
    CustomIconType.DATE_TIME -> R.string.part_date_time
    CustomIconType.HOTSPOT -> R.string.part_hotspot
    CustomIconType.EMOTION -> R.string.part_emotion
    CustomIconType.WIFI -> R.string.part_wifi
    CustomIconType.SIGNAL -> R.string.part_signal
    CustomIconType.DATA -> R.string.part_data
    CustomIconType.CHARGE -> R.string.part_charge
}

@StringRes
private fun EditorTarget.titleRes(): Int = when (this) {
    EditorTarget.Custom -> R.string.custom
    EditorTarget.Notch -> R.string.part_notch
    EditorTarget.Stickers -> R.string.stickers
    EditorTarget.Animation -> R.string.animation
    EditorTarget.Troll -> R.string.troll_battery
    is EditorTarget.Part -> type.titleRes()
}

@DrawableRes
private fun CustomIconType.imageRes(): Int = when (this) {
    CustomIconType.AIRPLANE -> R.drawable.img_part_airplane
    CustomIconType.RINGER -> R.drawable.img_part_ringer
    CustomIconType.DATE_TIME -> R.drawable.img_part_date_time
    CustomIconType.HOTSPOT -> R.drawable.img_part_hotspot
    CustomIconType.EMOTION -> R.drawable.img_part_emotion
    CustomIconType.WIFI -> R.drawable.img_part_wifi
    CustomIconType.SIGNAL -> R.drawable.img_part_signal
    CustomIconType.DATA -> R.drawable.img_part_data
    CustomIconType.CHARGE -> R.drawable.img_part_charge
}

/** Hình ở thẻ bật / tắt đầu màn. */
@DrawableRes
private fun EditorTarget.imageRes(): Int = when (this) {
    EditorTarget.Notch -> R.drawable.img_part_notch
    EditorTarget.Animation -> R.drawable.img_shortcut_animation
    EditorTarget.Troll -> R.drawable.img_troll
    is EditorTarget.Part -> type.imageRes()
    EditorTarget.Custom, EditorTarget.Stickers -> R.drawable.img_pip
}

@Composable
fun EditorScreen(viewModel: EditorViewModel, initialTab: CustomTab, onClose: () -> Unit, onRequestPermission: () -> Unit, onMessage: (Int) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showLeave by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                EditorEvent.RequestPermission -> onRequestPermission()
                is EditorEvent.Applied -> {
                    onMessage(event.message)
                    onClose()
                }
            }
        }
    }
    val back = { if (state.isDirty) showLeave = true else onClose() }
    BackHandler(onBack = back)

    ScreenBackground {
        EditorHeader(stringResource(state.target.titleRes()), back, viewModel::onApply)
        when (val target = state.target) {
            EditorTarget.Custom -> CustomEditor(state, viewModel, initialTab)
            EditorTarget.Stickers -> StickersEditor(state, viewModel)
            else -> PartEditor(state, viewModel, target)
        }
    }
    if (showLeave) {
        LeaveDialog(
            onApply = {
                showLeave = false
                viewModel.onApply()
            },
            onLeave = {
                showLeave = false
                onClose()
            },
            onDismiss = { showLeave = false },
        )
    }
}

// region Custom

@Composable
private fun ColumnScope.CustomEditor(state: EditorUiState, viewModel: EditorViewModel, initialTab: CustomTab) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp).fillMaxWidth().height(172.dp).clip(RoundedCornerShape(24.dp)).background(AppColors.PreviewGradient)) {
        val draft = state.draft
        EmojiBattery(
            state.catalog.battery(draft.batteryId)?.url,
            state.catalog.emoji(draft.emojiId)?.url,
            Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(100.dp),
        )
        Icon(painterResource(R.drawable.ic_eb_glint), null, Modifier.offset(76.dp, 42.dp).size(21.dp), tint = Color.Unspecified)
        Icon(painterResource(R.drawable.ic_eb_glint), null, Modifier.offset(243.dp, 67.dp).size(13.dp), tint = Color.Unspecified)
        StatusBarPreview(draft, state.catalog, Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp, vertical = 8.dp))
    }
    Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color.White).padding(top = 16.dp)) {
        TabDock(tab) { tab = it }
        when (tab) {
            CustomTab.BATTERY -> ImageGrid(
                items = state.catalog.batteries,
                selectedId = state.draft.batteryId,
                label = R.string.battery_style,
                onSelect = { id -> viewModel.edit { it.copy(batteryId = id) } },
            ) {
                SizeSlider(viewModel, state.draft.barHeightDp, R.string.percentage_size, SlotKey.PERCENT, state.draft.percentSizeDp) { value -> viewModel.edit { it.copy(percentSizeDp = value) } }
            }

            CustomTab.EMOJI -> ImageGrid(
                items = state.catalog.emojis,
                selectedId = state.draft.emojiId,
                label = R.string.emoji_style,
                onSelect = { id -> viewModel.edit { it.copy(emojiId = id) } },
            ) {
                SizeSlider(viewModel, state.draft.barHeightDp, R.string.emoji_size, SlotKey.EMOJI_BATTERY, state.draft.emojiBatterySizeDp) { value ->
                    viewModel.edit { it.copy(emojiBatterySizeDp = value) }
                }
            }

            CustomTab.THEME -> ThemeList(state.catalog.themes, state.draft.themeId, viewModel::onTheme)
            CustomTab.SETTINGS -> BarSettings(state, viewModel)
        }
    }
}

@Composable
private fun TabDock(selected: CustomTab, onSelect: (CustomTab) -> Unit) {
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(AppColors.Card)
            .border(1.dp, AppColors.Border, RoundedCornerShape(14.dp)).padding(4.dp),
    ) {
        CustomTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(11.dp)).background(if (isSelected) Color.White else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(tab) }.semantics { this.selected = isSelected },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(tab.title),
                    style = appText(13, FontWeight.Bold, 20, if (isSelected) AppColors.Primary else AppColors.Text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val LIST_PADDING = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)

private fun LazyGridScope.fullRow(key: String, content: @Composable () -> Unit) = item(key, span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun ImageGrid(items: List<ImageItem>, selectedId: Int, @StringRes label: Int, onSelect: (Int) -> Unit, header: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = LIST_PADDING,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        fullRow("size") { header() }
        fullRow("label") { FieldLabel(stringResource(label), Modifier.padding(top = 8.dp, bottom = 4.dp)) }
        if (items.isEmpty()) fullRow("empty") { EmptyMessage() }
        item("none") {
            SelectTile(selectedId == SettingLimits.NO_ITEM, { onSelect(SettingLimits.NO_ITEM) }, Modifier.aspectRatio(1f), shape, AppColors.TileNone, AppColors.PrimarySoft, Color.Transparent) {
                Text(stringResource(R.string.none), style = appText(13, FontWeight.Medium, 20, AppColors.TextSecondary), maxLines = 1)
            }
        }
        items(items, key = { it.id }) { item ->
            SelectTile(item.id == selectedId, { onSelect(item.id) }, Modifier.aspectRatio(1f), shape, AppColors.Tile, AppColors.PrimarySoft, Color.Transparent) {
                RemoteImage(item.url, Modifier.fillMaxSize().padding(10.dp))
            }
        }
    }
}

/** Danh sách nền; ô đầu là nền trắng mặc định. Màn Themes bật [showSample] để vẽ thêm giờ và icon mẫu lên nền. */
@Composable
fun ThemeList(themes: List<ThemeItem>, selectedId: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, showSample: Boolean = false) {
    val shape = RoundedCornerShape(24.dp)
    LazyVerticalGrid(GridCells.Fixed(1), modifier, contentPadding = LIST_PADDING, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item("default") {
            SelectTile(selectedId == SettingLimits.NO_THEME, { onSelect(SettingLimits.NO_THEME) }, Modifier.fillMaxWidth().height(44.dp), shape, border = AppColors.Divider) {
                Text(stringResource(R.string.default_theme), style = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary))
            }
        }
        if (themes.isEmpty()) item("empty") { EmptyMessage() }
        items(themes, key = { it.id }) { theme ->
            SelectTile(theme.id == selectedId, { onSelect(theme.id) }, Modifier.fillMaxWidth().height(44.dp), shape, AppColors.Tile, border = Color.Transparent) {
                RemoteImage(theme.url, Modifier.fillMaxSize(), ContentScale.Crop)
                if (showSample) SampleStatusBar(if (theme.isLightContent) Color.White else AppColors.Text)
            }
        }
    }
}

/** Giờ và icon mẫu cố định, chỉ để thấy nền trông ra sao khi có nội dung. */
@Composable
private fun SampleStatusBar(color: Color) = Row(
    Modifier.fillMaxSize().padding(horizontal = 20.dp).clearAndSetSemantics { },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    @Composable
    fun Glyph(@DrawableRes res: Int) = Icon(painterResource(res), null, Modifier.size(16.dp), tint = color)
    val style = appText(12, FontWeight.Bold, 16, color)
    Text(PREVIEW_TIME, style = style)
    Glyph(R.drawable.ic_status_ringer)
    Glyph(R.drawable.ic_status_smile)
    Spacer(Modifier.weight(1f))
    Glyph(R.drawable.ic_status_airplane)
    Glyph(R.drawable.ic_status_signal)
    Glyph(R.drawable.ic_status_wifi)
    Text(stringResource(R.string.percent_format, PREVIEW_PERCENT.toString()), style = style)
    Image(painterResource(R.drawable.ic_status_battery_sample), null, Modifier.size(20.dp))
}

@Composable
private fun BarSettings(state: EditorUiState, viewModel: EditorViewModel) {
    val draft = state.draft
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val padding = Modifier.padding(horizontal = 16.dp)
        SliderRow(stringResource(R.string.status_bar_height), draft.barHeightDp, stringResource(R.string.size_dp_format, draft.barHeightDp), SettingLimits.MIN_BAR_HEIGHT..SettingLimits.MAX_BAR_HEIGHT, { value -> viewModel.edit { it.copy(barHeightDp = value) } }, padding)
        SliderRow(stringResource(R.string.left_margin), draft.marginLeftDp, stringResource(R.string.size_dp_format, draft.marginLeftDp), SettingLimits.MIN_MARGIN..SettingLimits.MAX_MARGIN, { value -> viewModel.edit { it.copy(marginLeftDp = value) } }, padding)
        SliderRow(stringResource(R.string.right_margin), draft.marginRightDp, stringResource(R.string.size_dp_format, draft.marginRightDp), SettingLimits.MIN_MARGIN..SettingLimits.MAX_MARGIN, { value -> viewModel.edit { it.copy(marginRightDp = value) } }, padding)
        ColorPicker(
            stringResource(R.string.color_ratio),
            draft.contentColorIndex ?: state.catalog.defaultColorIndex(draft.themeId),
            { index -> viewModel.edit { it.copy(contentColorIndex = index) } },
            swatch = 32.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            titleStyle = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary),
        )
    }
}

// endregion

@Composable
private fun SizeSlider(viewModel: EditorViewModel, barHeightDp: Int, @StringRes label: Int, key: SlotKey?, value: Int, max: Int = SettingLimits.MAX_ITEM_SIZE, onChange: (Int) -> Unit) {
    // Đọc state để tính lại khoảng khi overlay công bố giới hạn mới.
    val limits by StatusBarSlotLimits.maxSizeDp.collectAsStateWithLifecycle()
    val range = remember(limits, barHeightDp, key, max) { viewModel.sizeRange(key, barHeightDp, max) }
    val shown = value.coerceIn(range.first, range.last)
    SliderRow(stringResource(label), shown, stringResource(R.string.size_dp_format, shown), range, onChange)
}

// region Các phần của status bar

@Composable
private fun ColumnScope.PartEditor(state: EditorUiState, viewModel: EditorViewModel, target: EditorTarget) {
    PowerCard(
        stringResource(target.titleRes()),
        stringResource(if (state.checked) R.string.shown_in_status_bar else R.string.hidden_in_status_bar),
        state.checked,
        viewModel::onToggle,
        Modifier.padding(16.dp),
        image = target.imageRes(),
    )
    // Đang chỉnh thì bản mẫu luôn hiện phần đó, kể cả khi switch tắt.
    val preview = if (target is EditorTarget.Part && target.type == CustomIconType.DATE_TIME) state.draft else target.withVisible(state.draft, true)
    StatusBarPreview(preview, state.catalog, Modifier.padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 32.dp), focus = (target as? EditorTarget.Part)?.type)
    LazyVerticalGrid(
        columns = GridCells.Fixed(12),
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        when (target) {
            is EditorTarget.Part -> partOptions(state, viewModel, target.type)
            EditorTarget.Notch -> notchOptions(state, viewModel)
            EditorTarget.Animation -> animationOptions(state, viewModel)
            EditorTarget.Troll -> trollOptions(state, viewModel)
            else -> Unit
        }
    }
}

/** Lưới 12 phần: mỗi hàng [columns] ô, cách nhau [gap] cả hai chiều. */
private fun <T> LazyGridScope.tiles(items: List<T>, columns: Int, gap: Int, keyPrefix: String, tile: @Composable (Int, T, Modifier) -> Unit) =
    itemsIndexed(items, key = { index, _ -> "$keyPrefix$index" }, span = { _, _ -> GridItemSpan(12 / columns) }) { index, item ->
        // Chia khoảng cách ngang để các ô rộng bằng nhau.
        val column = index % columns
        val start = (gap * column / columns.toFloat()).dp
        val end = (gap - gap * (column + 1) / columns.toFloat()).dp
        tile(index, item, Modifier.padding(start = start, end = end, bottom = gap.dp))
    }

private fun LazyGridScope.label(@StringRes text: Int) = fullRow("label$text") { FieldLabel(stringResource(text), Modifier.padding(bottom = 12.dp)) }

private fun LazyGridScope.partOptions(state: EditorUiState, viewModel: EditorViewModel, type: CustomIconType) {
    val draft = state.draft
    val icon = draft.customIcon(type)
    if (type == CustomIconType.DATE_TIME) fullRow("switch") {
        SwitchRow(stringResource(R.string.show_date), stringResource(R.string.show_date_message), state.isDateShown, viewModel::onShowDateToggle, Modifier.padding(bottom = 16.dp))
    }
    if (type == CustomIconType.EMOTION) fullRow("switch") {
        SwitchRow(stringResource(R.string.show_emotion), stringResource(R.string.show_emotion_message), state.checked, viewModel::onToggle, Modifier.padding(bottom = 16.dp))
    }
    fullRow("size") {
        Box(Modifier.padding(bottom = 16.dp)) {
            SizeSlider(viewModel, state.draft.barHeightDp, R.string.icon_size, type.slotKey(), icon.sizeDp) { value -> viewModel.editIcon(type) { it.copy(sizeDp = value) } }
        }
    }
    // Emotion là ảnh nhiều màu nên không đổi màu được.
    if (type != CustomIconType.EMOTION) fullRow("color") {
        ColorPicker(
            stringResource(R.string.icon_color),
            icon.colorIndex ?: draft.contentColorIndex ?: state.catalog.defaultColorIndex(draft.themeId),
            { index -> viewModel.editIcon(type) { it.copy(colorIndex = index) } },
            Modifier.padding(bottom = 16.dp),
        )
    }
    when (type) {
        CustomIconType.DATE_TIME -> {
            label(R.string.date_template)
            tiles(DateTemplate.entries, 2, 16, "date") { index, template, modifier ->
                SelectTile(index == draft.dateTemplateIndex, { viewModel.edit { it.copy(dateTemplateIndex = index) } }, modifier.fillMaxWidth().height(56.dp)) {
                    Text(template.format(remember { Date() }), style = appText(14, FontWeight.Medium, 20), maxLines = 1)
                }
            }
        }

        CustomIconType.DATA -> {
            label(R.string.data_type)
            tiles(EmojiBatteryCatalog.dataTypes, 4, 8, "data") { index, text, modifier ->
                SelectTile(index == draft.dataTypeIndex, { viewModel.edit { it.copy(dataTypeIndex = index) } }, modifier.aspectRatio(1f)) {
                    Text(text, style = appText(14, FontWeight.Medium, 20))
                }
            }
        }

        CustomIconType.CHARGE -> {
            label(R.string.charge_style)
            tiles(EmojiBatteryCatalog.charges, 4, 8, "charge") { index, res, modifier ->
                SelectTile(index == draft.chargeIndex, { viewModel.edit { it.copy(chargeIndex = index) } }, modifier.aspectRatio(1f)) {
                    Icon(painterResource(res), null, Modifier.size(32.dp), tint = AppColors.Text)
                }
            }
        }

        CustomIconType.EMOTION -> {
            label(R.string.emotion_style)
            if (state.catalog.emotions.isEmpty()) fullRow("empty") { EmptyMessage() }
            tiles(state.catalog.emotions, 4, 8, "emotion") { _, item, modifier ->
                SelectTile(item.id == draft.emotionStyleId, { viewModel.edit { it.copy(emotionStyleId = item.id) } }, modifier.aspectRatio(1f)) {
                    RemoteImage(item.url, Modifier.size(32.dp), trim = true)
                }
            }
        }

        else -> Unit
    }
}

/** null: cỡ dùng chung cho cả giờ và ngày; ngày dài thì tự thu nhỏ, không được chặn cỡ của giờ. */
private fun CustomIconType.slotKey(): SlotKey? = when (this) {
    CustomIconType.AIRPLANE -> SlotKey.AIRPLANE
    CustomIconType.RINGER -> SlotKey.RINGER
    CustomIconType.DATE_TIME -> null
    CustomIconType.HOTSPOT -> SlotKey.HOTSPOT
    CustomIconType.EMOTION -> SlotKey.EMOTION
    CustomIconType.WIFI -> SlotKey.WIFI
    CustomIconType.SIGNAL -> SlotKey.SIGNAL
    CustomIconType.DATA -> SlotKey.DATA
    CustomIconType.CHARGE -> SlotKey.CHARGE
}

private fun LazyGridScope.notchOptions(state: EditorUiState, viewModel: EditorViewModel) {
    fullRow("label") { Text(stringResource(R.string.notch_style), Modifier.padding(bottom = 12.dp), style = appText(16, FontWeight.Bold, 24)) }
    tiles(listOf<Int?>(null) + EmojiBatteryCatalog.notches, 2, 8, "notch") { id, res, modifier ->
        SelectTile(
            id == state.draft.notchStyleId,
            { viewModel.edit { it.copy(notchStyleId = id) } },
            modifier.fillMaxWidth().height(80.dp),
            RoundedCornerShape(28.dp),
            selectedBackground = AppColors.Selected,
        ) {
            if (res == null) Text(stringResource(R.string.none), style = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary))
            else Image(painterResource(res), null, Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(240f / 42f))
        }
    }
}

private fun LazyGridScope.animationOptions(state: EditorUiState, viewModel: EditorViewModel) {
    fullRow("switch") {
        SwitchRow(stringResource(R.string.enable_animation), stringResource(R.string.enable_animation_message), state.checked, viewModel::onToggle, Modifier.padding(bottom = 16.dp))
    }
    fullRow("size") {
        Box(Modifier.padding(bottom = 16.dp)) {
            SizeSlider(viewModel, state.draft.barHeightDp, R.string.animation_size, SlotKey.ANIMATION, state.draft.animationSizeDp, SettingLimits.MAX_ANIMATION_SIZE) { value ->
                viewModel.edit { it.copy(animationSizeDp = value) }
            }
        }
    }
    label(R.string.animation_style)
    if (state.catalog.animations.isEmpty()) fullRow("empty") { EmptyMessage() }
    tiles(state.catalog.animations, 2, 16, "animation") { index, item, modifier ->
        StyleCard(index, item, item.id == state.draft.animationStyleId, modifier) { viewModel.edit { it.copy(animationStyleId = item.id) } }
    }
}

private fun LazyGridScope.trollOptions(state: EditorUiState, viewModel: EditorViewModel) {
    fullRow("switch") {
        SwitchRow(stringResource(R.string.troll_mode), stringResource(R.string.troll_mode_message), state.checked, viewModel::onToggle, Modifier.padding(bottom = 16.dp))
    }
    fullRow("description") { FieldLabel(stringResource(R.string.troll_description), Modifier.fillMaxWidth().padding(bottom = 16.dp), TextAlign.Center) }
    fullRow("percent") {
        val percent = (state.draft.trollPercent ?: SettingLimits.DEFAULT_TROLL_PERCENT).roundToInt()
        SliderRow(
            stringResource(R.string.fake_percent), percent, stringResource(R.string.percent_format, percent.toString()), 0..SettingLimits.MAX_TROLL_PERCENT.toInt(),
            { value -> viewModel.edit { it.copy(trollPercent = value.toFloat()) } },
        )
    }
}

/** Thẻ sticker / animation nền pastel xoay vòng. Lưới dùng ảnh tĩnh cho nhẹ. */
@Composable
private fun StyleCard(index: Int, item: StyleItem, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint = AppColors.StickerTints[index % AppColors.StickerTints.size]
    SelectTile(selected, onClick, modifier.fillMaxWidth().height(104.dp), RoundedCornerShape(28.dp), tint, border = Color.Transparent) {
        RemoteImage(item.url, Modifier.size(80.dp))
    }
}

// endregion

@Composable
private fun ColumnScope.StickersEditor(state: EditorUiState, viewModel: EditorViewModel) {
    val context = LocalContext.current
    val screen = remember { context.getSystemService(WindowManager::class.java).screenSizePx() }
    var geometry by remember { mutableStateOf<StickerGeometry?>(null) }
    LifecycleStartEffect(viewModel) {
        viewModel.setStickerEditing(true)
        onStopOrDispose { viewModel.setStickerEditing(false) }
    }
    StickerCanvas(
        state.draft, state.catalog, IntSize(screen.width, screen.height),
        onGeometry = { if (geometry != it) geometry = it },
        onChange = { placement -> viewModel.onStickerChange(placement.copy(screen = geometry?.toScreen(placement))) },
        onRemove = viewModel::onStickerRemove,
        modifier = Modifier.padding(16.dp),
    )
    val stickers = state.draft.stickers
    val isFull = stickers.size >= SettingLimits.MAX_STICKERS
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.add_stickers), Modifier.weight(1f), style = appText(16, FontWeight.Bold, 24))
        Text(stringResource(R.string.sticker_count_format, stickers.size, SettingLimits.MAX_STICKERS), style = appText(14, FontWeight.Medium, 20, if (stickers.isEmpty()) AppColors.TextSecondary else AppColors.Primary))
    }
    val limitMessage = stringResource(R.string.sticker_limit_message, SettingLimits.MAX_STICKERS)
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.weight(1f), rememberLazyGridState(), PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.catalog.stickers.isEmpty()) fullRow("empty") { EmptyMessage() }
        itemsIndexed(state.catalog.stickers, key = { _, item -> item.id }) { index, item ->
            val selected = stickers.any { it.id == item.id }
            StyleCard(index, item, selected, Modifier.alpha(if (isFull && !selected) 0.4f else 1f)) {
                val current = geometry ?: return@StyleCard
                val added = viewModel.onStickerClick(item.id) { position ->
                    current.create(item.id, position).let { it.copy(screen = current.toScreen(it)) }
                }
                if (!added) Toast.makeText(context, limitMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
