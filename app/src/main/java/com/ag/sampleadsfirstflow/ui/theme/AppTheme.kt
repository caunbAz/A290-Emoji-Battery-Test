package com.ag.sampleadsfirstflow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.ag.sampleadsfirstflow.R

/** Màu lấy từ Figma. App chỉ có giao diện sáng. */
object AppColors {
    val Primary = Color(0xFF079759)
    val PrimaryStrong = Color(0xFF006F46)
    val PrimarySoft = Color(0xFFDDF8EE)
    val Selected = Color(0xFFCCF6DA)
    val Text = Color(0xFF142F30)
    val TextSecondary = Color(0xFF53696B)
    val Scrim = Text.copy(alpha = 0.52f)
    val Card = Color(0xFFF2F6F5)
    val Tile = Color(0xFFF5F7F7)
    val TileNone = Color(0xFFEFF8F3)
    val Border = Color(0xFFF1EEF5)
    val Divider = Color(0xFFE4ECEA)
    val SwitchOff = Color(0xFF94ABA7)
    val Disabled = Color(0xFFEAF1EE)
    val DisabledText = Color(0xFF71897E)
    val TrollCard = Color(0xFFFFF6DA)
    val Mint = Color(0xFFEEFBF4)
    val Pink = Color(0xFFFFF2F7)
    val PrivacyText = Color(0xFF1E9A62)
    val Danger = Color(0xFFFF383C)
    val StickerFrame = Color(0xFF19372E)

    /** Nền thẻ sticker / animation, xoay vòng theo vị trí. */
    val StickerTints = listOf(Color(0xFFFFF9E5), Color(0xFFF4F9FF), Color(0xFFF7F2FF), Mint, Selected)

    /** Nền thẻ ở Explore, xoay vòng theo vị trí. */
    val ExploreTints = listOf(
        Color(0xFFF2F5FF), Color(0xFFEAF9F3), Color(0xFFFFF5DF), Color(0xFFFCEFF4), Color(0xFFF4F0FF), Color(0xFFEFF7FC),
    )

    val PowerGradient = Brush.verticalGradient(listOf(Color(0xFFF3FFF9), Color(0xFFBDF6E3)))
    val PreviewGradient = Brush.verticalGradient(listOf(Color(0xFFF6F3FF), Color(0xFFE2D9FF)))
    val StatusBarGradient = Brush.verticalGradient(listOf(Color(0xFFF1FFF9), Color(0xFFD4F6E8)))
    val StickersGradient = Brush.verticalGradient(listOf(Color(0xFFFFF8EC), Color(0xFFFFEBC8)))
    val AnimationGradient = Brush.verticalGradient(listOf(Color(0xFFF1F9FF), Color(0xFFD9EFFF)))
    val ThemesGradient = Brush.verticalGradient(listOf(Color(0xFFF9F5FF), Color(0xFFEBE1FF)))
    val ScreenTop = Color(0xFFDEFAF0)
}

val Roboto = FontFamily(
    Font(R.font.roboto_400, FontWeight.Normal),
    Font(R.font.roboto_500, FontWeight.Medium),
    Font(R.font.roboto_600, FontWeight.SemiBold),
    Font(R.font.roboto_700, FontWeight.Bold),
)

/** Kiểu chữ theo cách ghi của Figma: cỡ / độ đậm / line height. */
fun appText(size: Int, weight: FontWeight, lineHeight: Int = 0, color: Color = AppColors.Text) = TextStyle(
    fontFamily = Roboto,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = (if (lineHeight == 0) size * 1.2f else lineHeight.toFloat()).sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    color = color,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = AppColors.Primary,
        onPrimary = Color.White,
        background = Color.White,
        onBackground = AppColors.Text,
        surface = Color.White,
        onSurface = AppColors.Text,
    ),
    content = content,
)
