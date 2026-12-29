package com.ag.sampleadsfirstflow.data.model

/**
 * Toàn bộ cấu hình đã lưu của status bar giả. Bất biến: đổi qua `copy` rồi lưu ở repository.
 * Index màu là vị trí trong `R.array.icon_colors`; null = theo màu nội dung của theme.
 */
data class EmojiBatterySettings(
    val emojiBatteryEnabled: Boolean = true,
    val batteryId: Int = SettingLimits.DEFAULT_BATTERY_ID,
    val emojiId: Int = SettingLimits.DEFAULT_EMOJI_ID,
    val emojiBatterySizeDp: Int = SettingLimits.DEFAULT_EMOJI_BATTERY_SIZE,
    val percentSizeDp: Int = SettingLimits.DEFAULT_PERCENT_SIZE,
    val percentColorIndex: Int? = null,
    val themeId: Int = SettingLimits.NO_THEME,
    val barHeightDp: Int = SettingLimits.DEFAULT_BAR_HEIGHT,
    val marginLeftDp: Int = SettingLimits.DEFAULT_MARGIN,
    val marginRightDp: Int = SettingLimits.DEFAULT_MARGIN,
    val contentColorIndex: Int? = null,
    val customIcons: Map<CustomIconType, CustomIconSettings> = emptyMap(),
    val chargeIndex: Int = 0,
    val dataTypeIndex: Int = SettingLimits.DEFAULT_DATA_TYPE,
    val dateTemplateIndex: Int = 0,
    val emotionStyleId: Int = 1,
    /** "Show date" ở màn Date & Time (mặc định tắt). */
    val showDate: Boolean = false,
    /** "Show emotion" ở màn Emotion (mặc định bật). */
    val showEmotion: Boolean = true,
    /** Sticker đã Save ở màn Stickers (thứ tự = thứ tự thêm, tối đa [SettingLimits.MAX_STICKERS]). */
    val stickers: List<StickerPlacement> = emptyList(),
    /** Switch ở màn Animation. */
    val animationEnabled: Boolean = false,
    val animationSizeDp: Int = SettingLimits.DEFAULT_ANIMATION_SIZE,
    /** Style animation; null = chưa chọn. */
    val animationStyleId: Int? = null,
    /** Kiểu notch app vẽ; [SettingLimits.NO_NOTCH] = không notch. */
    val notchStyleId: Int = SettingLimits.NO_NOTCH,
    /** Switch ở màn Notch; tắt thì không vẽ notch dù đã chọn kiểu. */
    val notchVisible: Boolean = true,
    /** Switch "Troll mode". */
    val trollEnabled: Boolean = false,
    /** % pin giả đã Apply (0..[SettingLimits.MAX_TROLL_PERCENT]); null = chưa Apply lần nào → hiện % thật. */
    val trollPercent: Float? = null,
    /** Switch "Enable gestures" ở tab Gestures (mặc định bật). */
    val gesturesEnabled: Boolean = true,
    /** Switch "Haptic feedback" (mặc định bật). */
    val gestureHapticEnabled: Boolean = true,
    /** Action đã chọn từng cử chỉ; thiếu = [StatusBarGesture.defaultAction]. */
    val gestureActions: Map<StatusBarGesture, GestureAction> = emptyMap(),
) {
    fun customIcon(type: CustomIconType): CustomIconSettings = customIcons[type] ?: CustomIconSettings()

    fun gestureAction(gesture: StatusBarGesture): GestureAction = gestureActions[gesture] ?: gesture.defaultAction
}

/** Cỡ (dp) và màu (index trong bảng màu icon, null = theo màu nội dung của theme) của một icon tuỳ chỉnh. */
data class CustomIconSettings(
    val sizeDp: Int = SettingLimits.DEFAULT_ICON_SIZE,
    val colorIndex: Int? = null,
    /** Switch "Shown in status bar"; Emotion dùng [EmojiBatterySettings.showEmotion]. */
    val visible: Boolean = true,
)

/** Giới hạn / mặc định của các slider. Cỡ tối đa thật còn bị chặn bởi chiều cao bar (xem overlay). */
object SettingLimits {
    const val MIN_ITEM_SIZE = 16
    const val MAX_ITEM_SIZE = 64
    const val DEFAULT_EMOJI_BATTERY_SIZE = 40
    /** Trần slider Emoji battery size; máy thực tế còn co theo chiều cao bar thật / ô trên status bar giả. */
    const val MAX_EMOJI_BATTERY_SIZE = 64
    const val DEFAULT_PERCENT_SIZE = 20
    const val DEFAULT_ICON_SIZE = 20
    const val MIN_BAR_HEIGHT = 35
    const val MAX_BAR_HEIGHT = 65
    const val DEFAULT_BAR_HEIGHT = 44
    const val MIN_MARGIN = 0
    const val MAX_MARGIN = 20
    const val DEFAULT_MARGIN = 15
    const val MAX_ANIMATION_SIZE = 64
    const val DEFAULT_ANIMATION_SIZE = 36
    const val MAX_STICKERS = 5
    // Cạnh ảnh sticker (dp): mặc định theo Figma (ảnh 54 trong khung 64), min / max.
    const val DEFAULT_STICKER_SIZE = 54
    const val MIN_STICKER_SIZE = 16
    const val MAX_STICKER_SIZE = 120
    const val NO_NOTCH = 0
    // Emoji battery và nền mặc định theo Figma (Robot trên pin số 7, nền trắng); id khớp danh sách remote.
    const val DEFAULT_BATTERY_ID = 7
    const val DEFAULT_EMOJI_ID = 33
    const val NO_THEME = 0
    /** Ô "None" ở lưới pin / emoji: không vẽ lớp đó. */
    const val NO_ITEM = 0
    /** Vị trí "4G" trong danh sách loại mạng. */
    const val DEFAULT_DATA_TYPE = 2
    /** Số màu trong `R.array.icon_colors`. */
    const val ICON_COLOR_COUNT = 9
    const val MAX_TROLL_PERCENT = 150f
    const val DEFAULT_TROLL_PERCENT = 85f
    const val TROLL_STEP = 1f
}
