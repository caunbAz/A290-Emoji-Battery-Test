package com.ag.sampleadsfirstflow.ui.guide

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ui.component.EditorHeader
import com.ag.sampleadsfirstflow.ui.component.PrimaryButton
import com.ag.sampleadsfirstflow.ui.component.ScreenBackground
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText

/** Hướng dẫn bật Accessibility: mở Settings mà vẫn giữ màn; [onResumed] kiểm tra quyền mỗi lần quay lại. */
@Composable
fun GuideScreen(onBack: () -> Unit, onOpenSettings: () -> Unit, onResumed: () -> Unit) {
    LifecycleResumeEffect(Unit) {
        onResumed()
        onPauseOrDispose { }
    }
    ScreenBackground {
        EditorHeader(stringResource(R.string.guide_title), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Step(1, R.string.guide_step_1_title, R.string.guide_step_1_message, R.drawable.img_guide_1)
            Step(2, R.string.guide_step_2_title, R.string.guide_step_2_message, R.drawable.img_guide_2)
            Step(3, R.string.guide_step_3_title, R.string.guide_step_3_message, R.drawable.img_guide_3)
            Row(
                Modifier.padding(vertical = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppColors.Mint).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_eb_lock), null, Modifier.size(24.dp), tint = Color.Unspecified)
                Text(stringResource(R.string.guide_privacy_note), Modifier.padding(start = 8.dp), style = appText(14, FontWeight.Medium, 20, AppColors.PrivacyText))
            }
        }
        PrimaryButton(stringResource(R.string.open_settings), onOpenSettings, Modifier.fillMaxWidth().padding(16.dp))
    }
}

@Composable
private fun Step(number: Int, @StringRes title: Int, @StringRes message: Int, @DrawableRes image: Int) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.size(32.dp).background(AppColors.Primary, CircleShape), contentAlignment = Alignment.Center) {
                Text(number.toString(), style = appText(14, FontWeight.Bold, 20, Color.White))
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(stringResource(title), style = appText(16, FontWeight.Bold, 24))
                Text(stringResource(message), Modifier.padding(top = 4.dp), style = appText(14, FontWeight.Medium, 20, AppColors.TextSecondary))
            }
        }
        Image(painterResource(image), null, Modifier.padding(top = 12.dp).size(232.dp, 188.dp))
    }
}
