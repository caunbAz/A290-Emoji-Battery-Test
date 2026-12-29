package com.ag.sampleadsfirstflow.data.model

import androidx.annotation.StringRes
import com.ag.sampleadsfirstflow.R

/** Nhóm emoji / preset; [key] khớp field `category` trong JSON remote. */
enum class EmojiCategory(val key: String, @param:StringRes val titleRes: Int) {
    TRENDING("trending", R.string.category_trending),
    ANIMAL("animal", R.string.category_animal),
    FUNNY("fun", R.string.category_funny),
    LOVE("love", R.string.category_love),
    COOL("cool", R.string.category_cool),
    CHARACTERS("characters", R.string.category_characters),
    HOLIDAYS("holidays", R.string.category_holidays),
    CARTOON("cartoon", R.string.category_cartoon),
    FLOWER("flower", R.string.category_flower),
    CHRISTMAS("christmas", R.string.category_christmas),
    ;

    companion object {
        fun fromKey(key: String?): EmojiCategory? = entries.firstOrNull { it.key == key }
    }
}

/** Nhóm kèm tên lấy từ remote; [name] null = dùng [EmojiCategory.titleRes]. */
data class CategoryItem(val category: EmojiCategory, val name: String?)

/** Ảnh pin / emoji (khung 68x68, chồng hai ảnh lên nhau là ra emoji battery). [url] null = chưa có trên server. */
data class ImageItem(val id: Int, val url: String?, val category: EmojiCategory? = null)

/** Cặp pin + emoji dựng sẵn ở Explore. */
data class PresetItem(val id: Int, val name: String, val category: CategoryItem?, val battery: ImageItem?, val emoji: ImageItem?, val trending: Int)

/** Nền status bar; [isLightContent] = giờ / icon / % pin màu trắng. */
data class ThemeItem(val id: Int, val name: String, val url: String?, val previewUrl: String?, val isLightContent: Boolean)

/** Emotion / sticker / animation: ảnh tĩnh [url], [lottieUrl] null = chỉ có ảnh tĩnh. */
data class StyleItem(val id: Int, val url: String?, val lottieUrl: String? = null)

data class EmojiCatalog(
    val categories: List<CategoryItem>,
    val batteries: List<ImageItem>,
    val emojis: List<ImageItem>,
    val presets: List<PresetItem>,
    val themes: List<ThemeItem>,
    val emotions: List<StyleItem>,
    val stickers: List<StyleItem>,
    val animations: List<StyleItem>,
) {
    fun battery(id: Int): ImageItem? = batteries.firstOrNull { it.id == id }
    fun emoji(id: Int): ImageItem? = emojis.firstOrNull { it.id == id }
    fun theme(id: Int): ThemeItem? = themes.firstOrNull { it.id == id }
    fun emotion(id: Int): StyleItem? = emotions.firstOrNull { it.id == id }
    fun sticker(id: Int): StyleItem? = stickers.firstOrNull { it.id == id }
    fun animation(id: Int?): StyleItem? = animations.firstOrNull { it.id == id }

    fun presetsOf(category: EmojiCategory): List<PresetItem> =
        if (category == EmojiCategory.TRENDING) presets.filter { it.trending > 0 }.sortedBy { it.trending }
        else presets.filter { it.category?.category == category }

    /** Index trong bảng màu icon của màu nội dung mặc định theo theme: nền tối = trắng, còn lại = đen. */
    fun defaultColorIndex(themeId: Int): Int = if (theme(themeId)?.isLightContent == true) WHITE_COLOR_INDEX else BLACK_COLOR_INDEX

    private companion object {
        const val BLACK_COLOR_INDEX = 0
        const val WHITE_COLOR_INDEX = 1
    }
}
