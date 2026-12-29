package com.ag.sampleadsfirstflow.ui.component

import android.os.Build
import android.view.WindowManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText

/** Cửa sổ dialog phủ cả màn, tự ẩn thanh điều hướng như Main. Chạm ra ngoài [content] thì [onDismiss]. */
@Composable
fun AppDialogWindow(onDismiss: () -> Unit, alignment: Alignment = Alignment.Center, content: @Composable () -> Unit) = Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window ?: return@SideEffect
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        // Lớp phủ tự vẽ bằng màu của app, thay cho màu đen mặc định và dải đen sau status bar.
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        // Phủ cả vùng tai thỏ / đục lỗ, nếu không phần đó thành một dải đen.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }
    Box(Modifier.fillMaxSize().background(AppColors.Scrim).clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss), contentAlignment = alignment) {
        // Chặn chạm xuyên qua phần nội dung.
        Box(Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { }) { content() }
    }
}

@Composable
private fun DialogCard(onDismiss: () -> Unit, radius: Dp = 28.dp, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) = AppDialogWindow(onDismiss) {
    Column(
        Modifier.padding(24.dp).widthIn(max = 360.dp).fillMaxWidth().clip(RoundedCornerShape(radius)).background(Color.White)
            .verticalScroll(rememberScrollState()).padding(horizontal = padding, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
private fun DialogTitle(text: String) = Text(text, Modifier.fillMaxWidth(), style = appText(18, FontWeight.Bold, 28), textAlign = TextAlign.Center)

@Composable
private fun DialogMessage(text: String, align: TextAlign = TextAlign.Center) =
    Text(text, Modifier.fillMaxWidth().padding(top = 8.dp), style = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary), textAlign = align)

@Composable
fun LeaveDialog(onApply: () -> Unit, onLeave: () -> Unit, onDismiss: () -> Unit) = DialogCard(onDismiss, radius = 36.dp, padding = 24.dp) {
    DialogTitle(stringResource(R.string.leave_title))
    DialogMessage(stringResource(R.string.leave_message))
    PrimaryButton(stringResource(R.string.apply), onApply, Modifier.padding(top = 20.dp).fillMaxWidth())
    SecondaryButton(stringResource(R.string.leave), onLeave, Modifier.padding(top = 12.dp).fillMaxWidth())
}

/** Giải thích quyền Accessibility; phải tick điều khoản mới đi tiếp được. */
@Composable
fun PermissionDialog(onAgree: () -> Unit, onDismiss: () -> Unit) = DialogCard(onDismiss, radius = 36.dp, padding = 24.dp) {
    var accepted by rememberSaveable { mutableStateOf(false) }
    DialogTitle(stringResource(R.string.permission_title))
    DialogMessage(stringResource(R.string.permission_message), TextAlign.Start)
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp).toggleable(accepted, role = Role.Checkbox) { accepted = it },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shape = RoundedCornerShape(8.dp)
        Box(
            Modifier.size(24.dp).clip(shape).background(if (accepted) AppColors.Primary else Color.White)
                .border(1.dp, if (accepted) AppColors.Primary else Color(0xFF68847A), shape),
            contentAlignment = Alignment.Center,
        ) {
            if (accepted) Icon(painterResource(R.drawable.ic_eb_check), null, Modifier.size(16.dp), tint = Color.White)
        }
        Text(stringResource(R.string.permission_terms), Modifier.padding(start = 8.dp), style = appText(12, FontWeight.Medium, 16))
    }
    PrimaryButton(stringResource(if (accepted) R.string.apply else R.string.agree), onAgree, Modifier.padding(top = 8.dp).fillMaxWidth(), enabled = accepted)
    SecondaryButton(stringResource(R.string.leave), onDismiss, Modifier.padding(top = 12.dp).fillMaxWidth())
}

@Composable
fun ExitDialog(onExit: () -> Unit, onDismiss: () -> Unit) = DialogCard(onDismiss) {
    Text(stringResource(R.string.exit_message), style = appText(16, FontWeight.Bold, 22, Color.Black), textAlign = TextAlign.Center)
    PrimaryButton(stringResource(R.string.exit), onExit, Modifier.padding(top = 16.dp).fillMaxWidth(), height = 48.dp)
    SecondaryButton(stringResource(R.string.cancel), onDismiss, Modifier.padding(top = 16.dp).fillMaxWidth(), height = 40.dp)
}

@Composable
private fun ColumnScope.CloseRow(onClose: () -> Unit) =
    IconButton(R.drawable.ic_eb_close, stringResource(R.string.close), onClose, Modifier.align(Alignment.End).size(40.dp))

@Composable
fun NotificationDialog(onAccept: () -> Unit, onDismiss: () -> Unit) = DialogCard(onDismiss) {
    CloseRow(onDismiss)
    Image(painterResource(R.drawable.img_notification), null, Modifier.size(64.dp))
    Text(stringResource(R.string.notification_permission), Modifier.padding(top = 4.dp), style = appText(16, FontWeight.Bold, 24), textAlign = TextAlign.Center)
    DialogMessage(stringResource(R.string.notification_message, stringResource(R.string.home_title)))
    PrimaryButton(stringResource(R.string.accept), onAccept, Modifier.padding(top = 16.dp).fillMaxWidth(), height = 48.dp)
}

/** Nội dung theo số sao đang chọn; 2 sao dùng chung với 1 sao. */
private enum class RatingContent(@param:DrawableRes val face: Int, val title: Int, val message: Int) {
    NONE(R.drawable.img_rate_0, R.string.rate_title_0, R.string.rate_message_0),
    LOW(R.drawable.img_rate_1, R.string.rate_title_1, R.string.rate_message_1),
    MEDIUM(R.drawable.img_rate_3, R.string.rate_title_3, R.string.rate_message_3),
    GOOD(R.drawable.img_rate_4, R.string.rate_title_4, R.string.rate_message_4),
    BEST(R.drawable.img_rate_5, R.string.rate_title_5, R.string.rate_message_5),
    ;

    companion object {
        fun of(stars: Int) = when (stars) {
            0 -> NONE
            1, 2 -> LOW
            3 -> MEDIUM
            4 -> GOOD
            else -> BEST
        }
    }
}

private const val MAX_STARS = 5
private const val STORE_RATING = 4

/** [onSubmit] nhận true khi đủ sao để mời đánh giá trên Google Play, false thì xin góp ý. */
@Composable
fun RatingDialog(onSubmit: (toStore: Boolean) -> Unit, onDismiss: () -> Unit) = DialogCard(onDismiss) {
    var stars by rememberSaveable { mutableIntStateOf(0) }
    val content = RatingContent.of(stars)
    val toStore = stars >= STORE_RATING
    CloseRow(onDismiss)
    Image(painterResource(content.face), null, Modifier.size(72.dp))
    Text(stringResource(content.title), Modifier.padding(top = 24.dp), style = appText(16, FontWeight.SemiBold, 24), textAlign = TextAlign.Center)
    Text(stringResource(content.message), Modifier.padding(top = 4.dp), style = appText(14, FontWeight.Normal, 20, AppColors.TextSecondary), textAlign = TextAlign.Center)
    Row(Modifier.padding(top = 12.dp)) {
        (1..MAX_STARS).forEach { index ->
            val icon = when {
                index <= stars -> R.drawable.ic_eb_rate_on
                index == MAX_STARS -> R.drawable.ic_eb_rate_last
                else -> R.drawable.ic_eb_rate_off
            }
            Box(Modifier.size(48.dp).clickable(role = Role.RadioButton) { stars = index }, contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), stringResource(R.string.rate_star_format, index), Modifier.size(32.dp), tint = Color.Unspecified)
            }
        }
    }
    if (!toStore) {
        Row(Modifier.fillMaxWidth().padding(end = 24.dp), horizontalArrangement = Arrangement.End) {
            Text(stringResource(R.string.rate_best), Modifier.padding(top = 16.dp, end = 8.dp), style = appText(14, FontWeight.Normal, 20, AppColors.Primary))
            Image(painterResource(R.drawable.ic_eb_rate_arrow), null, Modifier.size(40.dp))
        }
    }
    Spacer(Modifier.height(16.dp))
    PrimaryButton(
        stringResource(if (toStore) R.string.rate_on_google_play else R.string.rate_us),
        { onSubmit(toStore) },
        Modifier.widthIn(min = 180.dp),
        height = 48.dp,
        enabled = stars > 0,
    )
}
