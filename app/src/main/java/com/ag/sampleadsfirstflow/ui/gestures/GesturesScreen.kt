package com.ag.sampleadsfirstflow.ui.gestures

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.GestureAction
import com.ag.sampleadsfirstflow.data.model.StatusBarGesture
import com.ag.sampleadsfirstflow.ui.component.AppDialogWindow
import com.ag.sampleadsfirstflow.ui.component.BrandHeader
import com.ag.sampleadsfirstflow.ui.component.IconButton
import com.ag.sampleadsfirstflow.ui.component.PrimaryButton
import com.ag.sampleadsfirstflow.ui.component.ScreenBackground
import com.ag.sampleadsfirstflow.ui.component.SwitchRow
import com.ag.sampleadsfirstflow.ui.component.safeClick
import com.ag.sampleadsfirstflow.ui.home.MainPowerCard
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText

@StringRes
private fun StatusBarGesture.titleRes(): Int = when (this) {
    StatusBarGesture.SINGLE_TAP -> R.string.gesture_single_tap
    StatusBarGesture.SWIPE_DOWN -> R.string.gesture_swipe_down
    StatusBarGesture.SWIPE_RIGHT_TO_LEFT -> R.string.gesture_swipe_right_to_left
    StatusBarGesture.SWIPE_LEFT_TO_RIGHT -> R.string.gesture_swipe_left_to_right
    StatusBarGesture.TAP_AND_HOLD -> R.string.gesture_tap_and_hold
}

@DrawableRes
private fun StatusBarGesture.iconRes(): Int = when (this) {
    StatusBarGesture.SINGLE_TAP -> R.drawable.ic_eb_nav_gestures
    StatusBarGesture.SWIPE_DOWN -> R.drawable.ic_eb_swipe_down
    StatusBarGesture.SWIPE_RIGHT_TO_LEFT -> R.drawable.ic_eb_swipe_rtl
    StatusBarGesture.SWIPE_LEFT_TO_RIGHT -> R.drawable.ic_eb_swipe_ltr
    StatusBarGesture.TAP_AND_HOLD -> R.drawable.ic_eb_hold
}

@StringRes
private fun GestureAction.titleRes(): Int = when (this) {
    GestureAction.NONE -> R.string.none
    GestureAction.OPEN_APP -> R.string.action_open_app
    GestureAction.BACK -> R.string.action_back
    GestureAction.HOME -> R.string.action_home
    GestureAction.RECENT_APPS -> R.string.action_recent_apps
    GestureAction.NOTIFICATIONS -> R.string.action_notifications
    GestureAction.CONTROL_CENTER -> R.string.action_control_center
    GestureAction.POWER_MENU -> R.string.action_power_menu
    GestureAction.LOCK_SCREEN -> R.string.action_lock_screen
    GestureAction.SCREENSHOT -> R.string.action_screenshot
}

/** Mọi thay đổi ghi thẳng cấu hình qua [onUpdate]; overlay cử chỉ ở service tự bật / tắt theo đó. */
@Composable
fun GesturesScreen(
    settings: EmojiBatterySettings,
    checked: Boolean,
    onToggle: () -> Unit,
    onUpdate: ((EmojiBatterySettings) -> EmojiBatterySettings) -> Unit,
    onSettings: () -> Unit,
) = ScreenBackground {
    var editing by rememberSaveable { mutableStateOf<StatusBarGesture?>(null) }
    BrandHeader(stringResource(R.string.home_title), onSettings)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MainPowerCard(checked, onToggle)
        Divider()
        SwitchRow(
            stringResource(R.string.enable_gestures), stringResource(R.string.enable_gestures_message), settings.gesturesEnabled,
            { onUpdate { it.copy(gesturesEnabled = !it.gesturesEnabled) } }, height = 72.dp,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusBarGesture.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { gesture ->
                        GestureTile(gesture, settings.gestureAction(gesture), settings.gesturesEnabled, Modifier.weight(1f)) { editing = gesture }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Divider()
        SwitchRow(
            stringResource(R.string.haptic_feedback), stringResource(R.string.haptic_feedback_message), settings.gestureHapticEnabled,
            { onUpdate { it.copy(gestureHapticEnabled = !it.gestureHapticEnabled) } }, height = 72.dp,
        )
    }
    editing?.let { gesture ->
        ActionSheet(
            gesture, settings.gestureAction(gesture),
            onApply = { action ->
                onUpdate { it.copy(gestureActions = it.gestureActions + (gesture to action)) }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.Divider))

@Composable
private fun GestureTile(gesture: StatusBarGesture, action: GestureAction, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val isHorizontal = gesture == StatusBarGesture.SWIPE_LEFT_TO_RIGHT || gesture == StatusBarGesture.SWIPE_RIGHT_TO_LEFT
    Column(
        modifier.height(116.dp).alpha(if (enabled) 1f else 0.3f).clip(RoundedCornerShape(24.dp)).background(AppColors.Card)
            .safeClick(enabled, onClick = onClick).padding(12.dp),
    ) {
        Icon(painterResource(gesture.iconRes()), null, Modifier.size(40.dp).padding(4.dp), tint = Color.Unspecified)
        Text(
            stringResource(gesture.titleRes()), Modifier.padding(top = 8.dp), style = appText(if (isHorizontal) 13 else 16, FontWeight.Bold, 24),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(action.titleRes()),
            style = appText(14, FontWeight.Medium, 20, if (action == GestureAction.NONE) AppColors.TextSecondary else AppColors.PrimaryStrong),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionSheet(gesture: StatusBarGesture, current: GestureAction, onApply: (GestureAction) -> Unit, onDismiss: () -> Unit) {
    var selected by rememberSaveable(gesture) { mutableStateOf(current) }
    AppDialogWindow(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.85f).dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color.White).padding(horizontal = 16.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).size(40.dp, 4.dp).background(AppColors.Divider, CircleShape))
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(gesture.titleRes()), Modifier.weight(1f), style = appText(18, FontWeight.Bold, 28))
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.size(32.dp).background(AppColors.Card, CircleShape))
                    IconButton(R.drawable.ic_eb_close, stringResource(R.string.close), onDismiss)
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GestureAction.entries.forEach { action ->
                    val isSelected = action == selected
                    val shape = RoundedCornerShape(28.dp)
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).clip(shape).background(if (isSelected) AppColors.Selected else Color.White)
                            .border(1.dp, if (isSelected) Color.Transparent else AppColors.Border, shape)
                            .clickable(role = Role.RadioButton) { selected = action }.semantics { this.selected = isSelected }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(action.titleRes()), Modifier.weight(1f), style = appText(16, FontWeight.Bold, 24, if (isSelected) AppColors.Primary else AppColors.Text))
                        if (isSelected) Icon(painterResource(R.drawable.ic_eb_check), null, Modifier.size(24.dp), tint = AppColors.Primary)
                    }
                }
            }
            PrimaryButton(stringResource(R.string.apply), { onApply(selected) }, Modifier.fillMaxWidth().padding(vertical = 16.dp))
        }
    }
}
