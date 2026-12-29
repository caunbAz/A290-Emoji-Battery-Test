package com.ag.sampleadsfirstflow.remoteconfig.model.emoji

import com.google.gson.annotations.SerializedName

/**
 * JSON của key remote `emoji_assets_config`: [baseUrl] + danh sách ảnh theo từng nhóm.
 * `path` là đường dẫn tương đối so với [baseUrl]; cũng nhận URL đầy đủ (http/https).
 * Mọi danh sách trong [default] phải có mặt trong JSON (rỗng thì để `[]`, màn tương ứng hiện empty state); thiếu key nào thì cả config
 * về [default], giống các config khác. Riêng `category` được phép bỏ: app dùng tên trong strings.xml.
 */
data class EmojiAssetConfig(
    @SerializedName("base_url") val baseUrl: String? = "",
    @SerializedName("category") val categories: List<CategoryAsset>? = null,
    @SerializedName("battery") val batteries: List<ImageAsset>? = emptyList(),
    @SerializedName("emoji") val emojis: List<ImageAsset>? = emptyList(),
    @SerializedName("preset") val presets: List<PresetAsset>? = emptyList(),
    @SerializedName("theme") val themes: List<ThemeAsset>? = emptyList(),
    @SerializedName("emotion") val emotions: List<ImageAsset>? = emptyList(),
    @SerializedName("sticker") val stickers: List<ImageAsset>? = emptyList(),
    @SerializedName("animation") val animations: List<ImageAsset>? = emptyList(),
) {
    /** URL đầy đủ của [path]; null khi chưa có đường dẫn hoặc chưa cấu hình [baseUrl]. */
    fun resolve(path: String?): String? = when {
        path.isNullOrBlank() -> null
        path.startsWith("http://") || path.startsWith("https://") -> path
        baseUrl.isNullOrBlank() -> null
        else -> "${baseUrl.trimEnd('/')}/${path.trimStart('/')}"
    }

    companion object {
        fun default(): EmojiAssetConfig = EmojiAssetConfig()
    }
}

/** Tên hiển thị của một nhóm; [key] là giá trị field `category` của emoji / preset. Thiếu [name] thì dùng chữ trong strings.xml. */
data class CategoryAsset(
    @SerializedName("key") val key: String? = "",
    @SerializedName("name") val name: String? = "",
)

data class ImageAsset(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("category") val category: String? = "",
    @SerializedName("path") val path: String? = "",
    @SerializedName("lottie_path") val lottiePath: String? = "",
)

data class PresetAsset(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = "",
    @SerializedName("category") val category: String? = "",
    @SerializedName("emoji_id") val emojiId: Int = 0,
    @SerializedName("battery_id") val batteryId: Int = 0,
    /** Thứ tự trong tab Trending (từ 1); 0 = không nằm trong Trending. */
    @SerializedName("trending") val trending: Int = 0,
)

data class ThemeAsset(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = "",
    @SerializedName("path") val path: String? = "",
    @SerializedName("preview_path") val previewPath: String? = "",
    /** true = giờ / icon màu trắng trên nền tối. */
    @SerializedName("light_content") val lightContent: Boolean = false,
)
