package com.ag.sampleadsfirstflow.ui.themes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.ThemeItem
import com.ag.sampleadsfirstflow.ui.component.EditorHeader
import com.ag.sampleadsfirstflow.ui.component.ScreenBackground
import com.ag.sampleadsfirstflow.ui.editor.ThemeList

/** Chọn nền rồi chỉnh tiếp ở màn Custom. */
@Composable
fun ThemesScreen(themes: List<ThemeItem>, selectedId: Int, onBack: () -> Unit, onSelect: (Int) -> Unit) = ScreenBackground {
    EditorHeader(stringResource(R.string.themes), onBack)
    ThemeList(themes, selectedId, onSelect, Modifier.weight(1f), showSample = true)
}
