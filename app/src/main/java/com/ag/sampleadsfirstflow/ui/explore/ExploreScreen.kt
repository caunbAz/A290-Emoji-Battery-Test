package com.ag.sampleadsfirstflow.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.model.EmojiCategory
import com.ag.sampleadsfirstflow.ui.component.BrandHeader
import com.ag.sampleadsfirstflow.ui.component.EmojiBattery
import com.ag.sampleadsfirstflow.ui.component.EmptyMessage
import com.ag.sampleadsfirstflow.ui.component.ScreenBackground
import com.ag.sampleadsfirstflow.ui.component.safeClick
import com.ag.sampleadsfirstflow.ui.theme.AppColors
import com.ag.sampleadsfirstflow.ui.theme.appText

@Composable
fun ExploreScreen(catalog: EmojiCatalog, onSettings: () -> Unit, onPreset: (Int) -> Unit) = ScreenBackground {
    var selected by rememberSaveable { mutableStateOf(EmojiCategory.TRENDING) }
    val categories = remember(catalog) { catalog.categories.filter { catalog.presetsOf(it.category).isNotEmpty() } }
    val presets = remember(catalog, selected) { catalog.presetsOf(selected) }
    val gridState = rememberLazyGridState()
    LaunchedEffect(selected) { gridState.scrollToItem(0) }

    BrandHeader(stringResource(R.string.tab_explore), onSettings)
    LazyRow(Modifier.padding(vertical = 8.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(categories, key = { it.category.key }) { item ->
            val isSelected = item.category == selected
            Box(
                Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (isSelected) AppColors.Text else AppColors.Card)
                    .clickable(role = Role.Tab) { selected = item.category }.semantics { this.selected = isSelected }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(item.name ?: stringResource(item.category.titleRes), style = appText(13, FontWeight.Bold, color = if (isSelected) Color.White else AppColors.Text), maxLines = 1)
            }
        }
    }
    if (presets.isEmpty()) EmptyMessage()
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.weight(1f), gridState, PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(presets, key = { _, item -> item.id }) { index, preset ->
            Box(
                Modifier.fillMaxWidth().height(114.dp).clip(RoundedCornerShape(18.dp)).background(AppColors.ExploreTints[index % AppColors.ExploreTints.size])
                    .safeClick { onPreset(preset.id) }.semantics { contentDescription = preset.name },
                contentAlignment = Alignment.Center,
            ) {
                EmojiBattery(preset.battery?.url, preset.emoji?.url, Modifier.size(112.dp))
            }
        }
    }
}
