package com.ag.sampleadsfirstflow.ui.setting

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ui.component.IconButton
import com.ag.sampleadsfirstflow.ui.component.ScreenBackground
import com.ag.sampleadsfirstflow.ui.component.safeClick
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText
import com.ag.sampleadsfirstflow.utils.Language
import com.ag.sampleadsfirstflow.utils.extensions.openUrl
import com.ag.sampleadsfirstflow.utils.extensions.shareApp

@Composable
private fun AppBar(title: String, onBack: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(R.drawable.ic_eb_back, stringResource(R.string.back), onBack)
        Text(title, Modifier.weight(1f), style = appText(18, FontWeight.Bold, 28), maxLines = 1, overflow = TextOverflow.Ellipsis)
        action()
    }
}

@Composable
fun SettingsScreen(languageCode: String, showRate: Boolean, onBack: () -> Unit, onLanguage: () -> Unit, onRate: () -> Unit) = ScreenBackground {
    val context = LocalContext.current
    AppBar(stringResource(R.string.settings), onBack)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingRow(R.drawable.ic_eb_setting_language, R.string.language, onLanguage, Language.listLanguage.firstOrNull { it.code == languageCode }?.name)
        if (showRate) SettingRow(R.drawable.ic_eb_setting_rate, R.string.rate_app, onRate)
        SettingRow(R.drawable.ic_eb_setting_share, R.string.share_app, context::shareApp)
        SettingRow(R.drawable.ic_eb_setting_privacy, R.string.privacy_policy, { context.openUrl(R.string.url_privacy_policy) })
        SettingRow(R.drawable.ic_eb_setting_terms, R.string.terms_of_service, { context.openUrl(R.string.url_term_of_service) })
    }
}

@Composable
private fun SettingRow(@DrawableRes icon: Int, @StringRes title: Int, onClick: () -> Unit, value: String? = null) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Card).safeClick(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), tint = Color.Unspecified)
        Text(stringResource(title), Modifier.weight(1f), style = appText(16, FontWeight.Bold, 24), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (value != null) Text(value, style = appText(14, FontWeight.Medium, 20, AppColors.Primary), maxLines = 1)
        else Icon(painterResource(R.drawable.ic_eb_arrow), null, Modifier.size(20.dp), tint = Color.Unspecified)
    }
}

@Composable
fun LanguageScreen(currentCode: String, onBack: () -> Unit, onDone: (String) -> Unit) = ScreenBackground {
    var selected by rememberSaveable { mutableStateOf(currentCode) }
    val languages = Language.listLanguage
    AppBar(stringResource(R.string.language), onBack) {
        IconButton(R.drawable.ic_eb_check, stringResource(R.string.apply), { onDone(selected) })
    }
    LazyColumn(
        Modifier.weight(1f), rememberLazyListState(languages.indexOfFirst { it.code == currentCode }.coerceAtLeast(0)),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(languages, key = { it.code }) { item ->
            val isSelected = item.code == selected
            Row(
                Modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(AppColors.Card)
                    .border(1.dp, if (isSelected) AppColors.Primary else Color.Transparent, CircleShape)
                    .clickable(role = Role.RadioButton) { selected = item.code }.semantics { this.selected = isSelected }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(item.flagId), null, Modifier.size(24.dp).clip(CircleShape))
                Text(item.name, Modifier.weight(1f).padding(horizontal = 16.dp), style = appText(14, FontWeight.Medium, 20), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.size(24.dp).padding(2.dp).border(1.5.dp, if (isSelected) AppColors.Primary else AppColors.SwitchOff, CircleShape), contentAlignment = Alignment.Center) {
                    if (isSelected) Box(Modifier.size(10.dp).background(AppColors.Primary, CircleShape))
                }
            }
        }
    }
}
