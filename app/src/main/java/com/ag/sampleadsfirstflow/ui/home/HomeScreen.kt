package com.ag.sampleadsfirstflow.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.ui.component.BrandHeader
import com.ag.sampleadsfirstflow.ui.component.PowerCard
import com.ag.sampleadsfirstflow.ui.component.ScreenBackground
import com.ag.sampleadsfirstflow.ui.component.SectionTitle
import com.ag.sampleadsfirstflow.ui.component.StatusBarPreview
import com.ag.sampleadsfirstflow.ui.component.safeClick
import com.ag.sampleadsfirstflow.ui.editor.CustomTab
import com.ag.sampleadsfirstflow.ui.editor.EditorTarget
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText

private class Shortcut(@param:StringRes val title: Int, @param:DrawableRes val image: Int, val background: Brush, val route: String)

private val SHORTCUTS = listOf(
    Shortcut(R.string.shortcut_status_bar, R.drawable.img_shortcut_status_bar, AppColors.StatusBarGradient, Routes.custom()),
    Shortcut(R.string.stickers, R.drawable.img_shortcut_stickers, AppColors.StickersGradient, Routes.editor(EditorTarget.Stickers)),
    Shortcut(R.string.animation, R.drawable.img_shortcut_animation, AppColors.AnimationGradient, Routes.editor(EditorTarget.Animation)),
    Shortcut(R.string.themes, R.drawable.img_shortcut_themes, AppColors.ThemesGradient, Routes.THEMES),
)

private class PartTile(@param:StringRes val title: Int, @param:DrawableRes val image: Int, val route: String)

private fun part(@StringRes title: Int, @DrawableRes image: Int, type: CustomIconType) = PartTile(title, image, Routes.editor(EditorTarget.Part(type)))

private val PARTS = listOf(
    PartTile(R.string.part_notch, R.drawable.img_part_notch, Routes.editor(EditorTarget.Notch)),
    PartTile(R.string.part_battery, R.drawable.img_part_battery, Routes.custom(CustomTab.BATTERY)),
    PartTile(R.string.part_emoji, R.drawable.img_part_emoji, Routes.custom(CustomTab.EMOJI)),
    part(R.string.part_airplane, R.drawable.img_part_airplane, CustomIconType.AIRPLANE),
    part(R.string.part_ringer, R.drawable.img_part_ringer, CustomIconType.RINGER),
    part(R.string.part_date_time, R.drawable.img_part_date_time, CustomIconType.DATE_TIME),
    part(R.string.part_hotspot, R.drawable.img_part_hotspot, CustomIconType.HOTSPOT),
    part(R.string.part_wifi, R.drawable.img_part_wifi, CustomIconType.WIFI),
    part(R.string.part_signal, R.drawable.img_part_signal, CustomIconType.SIGNAL),
    part(R.string.part_data, R.drawable.img_part_data, CustomIconType.DATA),
    part(R.string.part_charge, R.drawable.img_part_charge, CustomIconType.CHARGE),
    part(R.string.part_emotion, R.drawable.img_part_emotion, CustomIconType.EMOTION),
)

private const val PART_COLUMNS = 3

/** Thẻ bật / tắt status bar giả ở đầu các tab. */
@Composable
fun MainPowerCard(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    switchModifier: Modifier = Modifier,
    background: Brush = AppColors.PowerGradient,
) = PowerCard(
    stringResource(if (checked) R.string.power_title_on else R.string.power_title_off),
    stringResource(if (checked) R.string.power_message_on else R.string.power_message_off),
    checked, onToggle, modifier, switchModifier, background = background,
)

/** [onSwitchPlaced] báo vị trí switch để vẽ coach mark. */
@Composable
fun HomeScreen(settings: EmojiBatterySettings, catalog: EmojiCatalog, checked: Boolean, onToggle: () -> Unit, onNavigate: (String) -> Unit, onSwitchPlaced: (Rect) -> Unit) = ScreenBackground {
    BrandHeader(stringResource(R.string.home_title)) { onNavigate(Routes.SETTINGS) }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        val switchModifier = Modifier.onGloballyPositioned { onSwitchPlaced(it.boundsInRoot()) }
        if (checked) MainPowerCard(true, onToggle, switchModifier = switchModifier)
        else OffCard(settings, catalog) { MainPowerCard(false, onToggle, switchModifier = switchModifier, background = SolidColor(Color.Transparent)) }
        Section(R.string.section_quick_customize) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SHORTCUTS.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { ShortcutCard(it, Modifier.weight(1f)) { onNavigate(it.route) } }
                    }
                }
            }
        }
        Section(R.string.section_just_for_fun) { TrollCard { onNavigate(Routes.editor(EditorTarget.Troll)) } }
        Section(R.string.section_status_bar_parts) {
            PARTS.chunked(PART_COLUMNS).forEach { row ->
                Row(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { PartItem(it, Modifier.weight(1f)) { onNavigate(it.route) } }
                }
            }
        }
    }
}

/** Đang tắt thì cho xem trước status bar sẽ hiện ra. */
@Composable
private fun OffCard(settings: EmojiBatterySettings, catalog: EmojiCatalog, card: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().heightIn(min = 172.dp).clip(RoundedCornerShape(24.dp)).background(AppColors.PowerGradient).padding(top = 14.dp, bottom = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    card()
    StatusBarPreview(settings, catalog, Modifier.padding(horizontal = 14.dp))
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable () -> Unit) = Column {
    SectionTitle(stringResource(title))
    Box(Modifier.height(12.dp))
    content()
}

@Composable
private fun ShortcutCard(item: Shortcut, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(113.dp).clip(RoundedCornerShape(20.dp)).background(item.background).safeClick(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(painterResource(item.image), null, Modifier.size(80.dp))
        Text(stringResource(item.title), Modifier.padding(horizontal = 8.dp), style = appText(15, FontWeight.ExtraBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TrollCard(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(20.dp)).background(AppColors.TrollCard).safeClick(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.img_troll), null, Modifier.size(52.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(stringResource(R.string.shortcut_troll_title), style = appText(16, FontWeight.Bold, 24), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.shortcut_troll_message), style = appText(12, FontWeight.Medium, 16, AppColors.TextSecondary), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PartItem(item: PartTile, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.height(92.dp).clip(RoundedCornerShape(20.dp)).safeClick(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
            Image(painterResource(item.image), null, Modifier.fillMaxSize().padding(8.dp))
        }
        Text(stringResource(item.title), Modifier.padding(top = 8.dp), style = appText(14, FontWeight.Medium, 20), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
