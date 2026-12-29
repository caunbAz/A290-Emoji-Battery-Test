package com.ag.sampleadsfirstflow.data.catalog

import android.content.Context
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.CategoryItem
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.model.EmojiCategory
import com.ag.sampleadsfirstflow.data.model.ImageItem
import com.ag.sampleadsfirstflow.data.model.PresetItem
import com.ag.sampleadsfirstflow.data.model.StyleItem
import com.ag.sampleadsfirstflow.data.model.ThemeItem
import com.ag.sampleadsfirstflow.remoteconfig.RemoteInitializer
import com.ag.sampleadsfirstflow.remoteconfig.model.emoji.EmojiAssetConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.emoji.ImageAsset
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Danh mục ảnh của Emoji Battery. Ảnh nặng (pin, emoji, theme, emotion, sticker, animation) lấy URL từ
 * `RemoteLogicConfiguration.emojiAssetConfig`; icon một màu (sạc, notch) là vector trong app vì phải đổi màu theo user.
 */
class EmojiBatteryCatalog(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Đọc lại config sau mỗi lần remote config sync xong. */
    val data: StateFlow<EmojiCatalog> by lazy {
        RemoteInitializer.syncVersion.map { build(config()) }
            .stateIn(scope, SharingStarted.Eagerly, build(config()))
    }

    /** Danh mục đóng gói sẵn, dùng khi remote config chưa khai báo ảnh. */
    private val bundled: EmojiAssetConfig by lazy {
        context.resources.openRawResource(R.raw.emoji_assets_default).reader().use { Gson().fromJson(it, EmojiAssetConfig::class.java) }
    }

    private fun config(): EmojiAssetConfig = remoteLogic.emojiAssetConfig.takeUnless { it.batteries.isNullOrEmpty() } ?: bundled

    val current: EmojiCatalog get() = data.value

    /** Chỉ nhận item có URL ảnh; remote chưa có dữ liệu (hoặc chưa có `base_url`) thì danh sách rỗng và màn hình hiện empty state. */
    private fun build(config: EmojiAssetConfig): EmojiCatalog {
        fun List<ImageAsset>?.toImages() = orEmpty().mapNotNull { asset ->
            config.resolve(asset.path)?.let { ImageItem(asset.id, it, EmojiCategory.fromKey(asset.category)) }
        }
        fun List<ImageAsset>?.toStyles() = orEmpty().mapNotNull { asset ->
            config.resolve(asset.path)?.let { StyleItem(asset.id, it, config.resolve(asset.lottiePath)) }
        }

        val categoryNames = config.categories.orEmpty().associate { it.key to it.name }
        val categories = EmojiCategory.entries.map { CategoryItem(it, categoryNames[it.key]?.takeIf(String::isNotBlank)) }
        val batteries = config.batteries.toImages()
        val emojis = config.emojis.toImages()
        val batteryById = batteries.associateBy { it.id }
        val emojiById = emojis.associateBy { it.id }
        return EmojiCatalog(
            categories = categories,
            batteries = batteries,
            emojis = interleaveByCategory(emojis),
            presets = config.presets.orEmpty().mapNotNull {
                PresetItem(
                    id = it.id,
                    name = it.name.orEmpty(),
                    category = categories.firstOrNull { item -> item.category.key == it.category },
                    battery = batteryById[it.batteryId] ?: return@mapNotNull null,
                    emoji = emojiById[it.emojiId] ?: return@mapNotNull null,
                    trending = it.trending,
                )
            },
            themes = config.themes.orEmpty().mapNotNull { theme ->
                config.resolve(theme.path)?.let { ThemeItem(theme.id, theme.name.orEmpty(), it, config.resolve(theme.previewPath), theme.lightContent) }
            },
            emotions = config.emotions.toStyles(),
            stickers = config.stickers.toStyles(),
            animations = config.animations.toStyles(),
        )
    }

    /** Lưới Emoji: xen kẽ các nhóm để vài hàng đầu đã có đủ thể loại. */
    private fun interleaveByCategory(items: List<ImageItem>): List<ImageItem> {
        val groups = items.groupBy { it.category }
        val rest = groups.filterKeys { it !in FIRST_ROW_CATEGORIES }.values.toList()
        return interleave(FIRST_ROW_CATEGORIES.mapNotNull { groups[it] }) + interleave(rest)
    }

    private fun interleave(groups: List<List<ImageItem>>): List<ImageItem> =
        (0 until (groups.maxOfOrNull { it.size } ?: 0)).flatMap { index -> groups.mapNotNull { it.getOrNull(index) } }

    companion object {
        private val FIRST_ROW_CATEGORIES = listOf(
            EmojiCategory.ANIMAL, EmojiCategory.FUNNY, EmojiCategory.LOVE, EmojiCategory.COOL, EmojiCategory.HOLIDAYS,
        )

        /** Chữ loại mạng; index = vị trí trong danh sách. */
        val dataTypes = listOf("2G", "3G", "4G", "5G", "LTE", "E", "H", "H+")

        /** Icon sạc; index = vị trí trong danh sách. */
        val charges = listOf(
            R.drawable.ic_charge_1, R.drawable.ic_charge_2, R.drawable.ic_charge_3, R.drawable.ic_charge_4,
            R.drawable.ic_charge_5, R.drawable.ic_charge_6, R.drawable.ic_charge_7, R.drawable.ic_charge_8,
        )

        /** Hình notch theo id 1..7 (id 0 = None); hình vẽ trong khung 240x42dp, dính cạnh trên. */
        val notches = listOf(
            R.drawable.ic_notch_1, R.drawable.ic_notch_2, R.drawable.ic_notch_3, R.drawable.ic_notch_4,
            R.drawable.ic_notch_5, R.drawable.ic_notch_6, R.drawable.ic_notch_7,
        )

        fun notch(id: Int): Int? = notches.getOrNull(id - 1)
    }
}
