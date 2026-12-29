package com.ag.sampleadsfirstflow.data.repository

import android.content.SharedPreferences
import androidx.core.content.edit
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.model.CustomIconSettings
import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.DateTemplate
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.GestureAction
import com.ag.sampleadsfirstflow.data.model.StatusBarGesture
import com.ag.sampleadsfirstflow.data.model.snapTrollPercent
import com.ag.sampleadsfirstflow.data.model.SettingLimits
import com.ag.sampleadsfirstflow.data.model.StickerPlacement
import com.ag.sampleadsfirstflow.data.model.StickerScreenRect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Lưu [EmojiBatterySettings] vào SharedPreferences riêng; cùng process với AccessibilityService nên StateFlow đủ để
 * UI và overlay đồng bộ. Ghi bằng apply() (đọc lại từ bộ nhớ ngay, đĩa ghi nền).
 */
class EmojiBatterySettingsRepositoryImpl(private val prefs: SharedPreferences) : EmojiBatterySettingsRepository {

    private val state = MutableStateFlow(read())
    override val settings: StateFlow<EmojiBatterySettings> = state.asStateFlow()

    override fun update(transform: (EmojiBatterySettings) -> EmojiBatterySettings) {
        state.update { current -> transform(current).coerced() }
        write(state.value)
    }

    private fun read(): EmojiBatterySettings {
        return EmojiBatterySettings(
            emojiBatteryEnabled = prefs.getBoolean(KEY_ENABLED, true),
            batteryId = prefs.getInt(KEY_BATTERY_ID, SettingLimits.DEFAULT_BATTERY_ID),
            emojiId = prefs.getInt(KEY_EMOJI_ID, SettingLimits.DEFAULT_EMOJI_ID),
            emojiBatterySizeDp = prefs.getInt(KEY_EMOJI_BATTERY_SIZE, SettingLimits.DEFAULT_EMOJI_BATTERY_SIZE),
            percentSizeDp = prefs.getInt(KEY_PERCENT_SIZE, SettingLimits.DEFAULT_PERCENT_SIZE),
            percentColorIndex = prefs.optInt(KEY_PERCENT_COLOR),
            themeId = prefs.getInt(KEY_THEME_ID, SettingLimits.NO_THEME),
            barHeightDp = prefs.getInt(KEY_BAR_HEIGHT, SettingLimits.DEFAULT_BAR_HEIGHT),
            marginLeftDp = prefs.getInt(KEY_MARGIN_LEFT, SettingLimits.DEFAULT_MARGIN),
            marginRightDp = prefs.getInt(KEY_MARGIN_RIGHT, SettingLimits.DEFAULT_MARGIN),
            contentColorIndex = prefs.optInt(KEY_CONTENT_COLOR),
            customIcons = CustomIconType.entries.associateWith { type ->
                CustomIconSettings(
                    sizeDp = prefs.getInt(iconKey(type, SUFFIX_SIZE), SettingLimits.DEFAULT_ICON_SIZE),
                    colorIndex = prefs.optInt(iconKey(type, SUFFIX_COLOR)),
                    visible = prefs.getBoolean(iconKey(type, SUFFIX_VISIBLE), true),
                )
            },
            chargeIndex = prefs.getInt(KEY_CHARGE, 0),
            dataTypeIndex = prefs.getInt(KEY_DATA_TYPE, SettingLimits.DEFAULT_DATA_TYPE),
            dateTemplateIndex = prefs.getInt(KEY_DATE_TEMPLATE, 0),
            emotionStyleId = prefs.getInt(KEY_EMOTION_STYLE, 1),
            showDate = prefs.getBoolean(KEY_SHOW_DATE, false),
            showEmotion = prefs.getBoolean(KEY_SHOW_EMOTION, true),
            stickers = decodeStickers(prefs.getString(KEY_STICKERS, null)),
            animationEnabled = prefs.getBoolean(KEY_ANIMATION_ENABLED, false),
            animationSizeDp = prefs.getInt(KEY_ANIMATION_SIZE, SettingLimits.DEFAULT_ANIMATION_SIZE),
            animationStyleId = prefs.optInt(KEY_ANIMATION_STYLE),
            notchStyleId = prefs.getInt(KEY_NOTCH_STYLE, SettingLimits.NO_NOTCH),
            notchVisible = prefs.getBoolean(KEY_NOTCH_VISIBLE, true),
            trollEnabled = prefs.getBoolean(KEY_TROLL_ENABLED, false),
            trollPercent = if (prefs.contains(KEY_TROLL_PERCENT)) prefs.getFloat(KEY_TROLL_PERCENT, 0f) else null,
            gesturesEnabled = prefs.getBoolean(KEY_GESTURES_ENABLED, true),
            gestureHapticEnabled = prefs.getBoolean(KEY_GESTURE_HAPTIC, true),
            gestureActions = StatusBarGesture.entries.mapNotNull { gesture ->
                GestureAction.fromKey(prefs.getString(KEY_GESTURE_ACTION_PREFIX + gesture.key, null))?.let { gesture to it }
            }.toMap(),
        ).coerced()
    }

    private fun write(value: EmojiBatterySettings) {
        prefs.edit {
            putBoolean(KEY_ENABLED, value.emojiBatteryEnabled)
            putInt(KEY_BATTERY_ID, value.batteryId)
            putInt(KEY_EMOJI_ID, value.emojiId)
            putInt(KEY_EMOJI_BATTERY_SIZE, value.emojiBatterySizeDp)
            putInt(KEY_PERCENT_SIZE, value.percentSizeDp)
            putOptInt(KEY_PERCENT_COLOR, value.percentColorIndex)
            putInt(KEY_THEME_ID, value.themeId)
            putInt(KEY_BAR_HEIGHT, value.barHeightDp)
            putInt(KEY_MARGIN_LEFT, value.marginLeftDp)
            putInt(KEY_MARGIN_RIGHT, value.marginRightDp)
            putOptInt(KEY_CONTENT_COLOR, value.contentColorIndex)
            value.customIcons.forEach { (type, icon) ->
                putInt(iconKey(type, SUFFIX_SIZE), icon.sizeDp)
                putOptInt(iconKey(type, SUFFIX_COLOR), icon.colorIndex)
                putBoolean(iconKey(type, SUFFIX_VISIBLE), icon.visible)
            }
            putInt(KEY_CHARGE, value.chargeIndex)
            putInt(KEY_DATA_TYPE, value.dataTypeIndex)
            putInt(KEY_DATE_TEMPLATE, value.dateTemplateIndex)
            putInt(KEY_EMOTION_STYLE, value.emotionStyleId)
            putBoolean(KEY_SHOW_DATE, value.showDate)
            putBoolean(KEY_SHOW_EMOTION, value.showEmotion)
            putString(KEY_STICKERS, encodeStickers(value.stickers))
            putBoolean(KEY_ANIMATION_ENABLED, value.animationEnabled)
            putInt(KEY_ANIMATION_SIZE, value.animationSizeDp)
            putOptInt(KEY_ANIMATION_STYLE, value.animationStyleId)
            putInt(KEY_NOTCH_STYLE, value.notchStyleId)
            putBoolean(KEY_NOTCH_VISIBLE, value.notchVisible)
            putBoolean(KEY_TROLL_ENABLED, value.trollEnabled)
            value.trollPercent?.let { putFloat(KEY_TROLL_PERCENT, it) } ?: remove(KEY_TROLL_PERCENT)
            putBoolean(KEY_GESTURES_ENABLED, value.gesturesEnabled)
            putBoolean(KEY_GESTURE_HAPTIC, value.gestureHapticEnabled)
            value.gestureActions.forEach { (gesture, action) -> putString(KEY_GESTURE_ACTION_PREFIX + gesture.key, action.key) }
        }
    }

    private fun EmojiBatterySettings.coerced(): EmojiBatterySettings {
        val colorRange = 0 until SettingLimits.ICON_COLOR_COUNT
        return copy(
            emojiBatterySizeDp = emojiBatterySizeDp.coerceIn(SettingLimits.MIN_ITEM_SIZE, SettingLimits.MAX_EMOJI_BATTERY_SIZE),
            percentSizeDp = percentSizeDp.coerceIn(SettingLimits.MIN_ITEM_SIZE, SettingLimits.MAX_ITEM_SIZE),
            percentColorIndex = percentColorIndex?.takeIf { it in colorRange },
            barHeightDp = barHeightDp.coerceIn(SettingLimits.MIN_BAR_HEIGHT, SettingLimits.MAX_BAR_HEIGHT),
            marginLeftDp = marginLeftDp.coerceIn(SettingLimits.MIN_MARGIN, SettingLimits.MAX_MARGIN),
            marginRightDp = marginRightDp.coerceIn(SettingLimits.MIN_MARGIN, SettingLimits.MAX_MARGIN),
            contentColorIndex = contentColorIndex?.takeIf { it in colorRange },
            customIcons = customIcons.mapValues { (_, icon) ->
                icon.copy(
                    sizeDp = icon.sizeDp.coerceIn(SettingLimits.MIN_ITEM_SIZE, SettingLimits.MAX_ITEM_SIZE),
                    colorIndex = icon.colorIndex?.takeIf { it in colorRange },
                )
            },
            dataTypeIndex = dataTypeIndex.takeIf { it in EmojiBatteryCatalog.dataTypes.indices } ?: SettingLimits.DEFAULT_DATA_TYPE,
            chargeIndex = chargeIndex.takeIf { it in EmojiBatteryCatalog.charges.indices } ?: 0,
            stickers = stickers
                .distinctBy { it.id }
                .take(SettingLimits.MAX_STICKERS)
                .map {
                    it.copy(
                        x = it.x.coerceIn(0f, 1f),
                        y = it.y.coerceIn(0f, 1f),
                        sizeDp = it.sizeDp.coerceIn(SettingLimits.MIN_STICKER_SIZE.toFloat(), SettingLimits.MAX_STICKER_SIZE.toFloat()),
                    )
                },
            animationSizeDp = animationSizeDp.coerceIn(SettingLimits.MIN_ITEM_SIZE, SettingLimits.MAX_ANIMATION_SIZE),
            dateTemplateIndex = dateTemplateIndex.takeIf { it in DateTemplate.entries.indices } ?: 0,
            notchStyleId = notchStyleId.takeIf { EmojiBatteryCatalog.notch(it) != null } ?: SettingLimits.NO_NOTCH,
            trollPercent = trollPercent?.let(::snapTrollPercent),
        )
    }

    /** Danh sách sticker ⇄ JSON `[{"id":1,"x":0.5,"y":0.5,"size":64,"screen":{"left":0,"top":0,"size":128,"sw":720,"sh":1600}}]`. */
    private fun encodeStickers(stickers: List<StickerPlacement>): String = JSONArray().apply {
        stickers.forEach { s ->
            val item = JSONObject().put(J_ID, s.id).put(J_X, s.x.toDouble()).put(J_Y, s.y.toDouble()).put(J_SIZE, s.sizeDp.toDouble())
            s.screen?.let {
                item.put(J_SCREEN, JSONObject().put(J_LEFT, it.left).put(J_TOP, it.top).put(J_SIZE, it.size).put(J_SW, it.screenWidth).put(J_SH, it.screenHeight))
            }
            put(item)
        }
    }.toString()

    /** Chuỗi rỗng / hỏng → rỗng; phần tử thiếu field bị bỏ; `screen` sai → null (giới hạn kẹp ở [coerced]). */
    private fun decodeStickers(json: String?): List<StickerPlacement> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val x = item.optDouble(J_X)
                val y = item.optDouble(J_Y)
                val size = item.optDouble(J_SIZE)
                if (x.isNaN() || y.isNaN() || size.isNaN()) return@mapNotNull null
                val screen = item.optJSONObject(J_SCREEN)?.let {
                    StickerScreenRect(it.optInt(J_LEFT), it.optInt(J_TOP), it.optInt(J_SIZE), it.optInt(J_SW), it.optInt(J_SH))
                }?.takeIf { it.size > 0 && it.screenWidth > 0 && it.screenHeight > 0 }
                StickerPlacement(item.optInt(J_ID, -1), x.toFloat(), y.toFloat(), size.toFloat(), screen)
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    private fun SharedPreferences.optInt(key: String): Int? = getInt(key, -1).takeIf { it >= 0 }

    private fun SharedPreferences.Editor.putOptInt(key: String, value: Int?) {
        if (value == null) remove(key) else putInt(key, value)
    }

    private fun iconKey(type: CustomIconType, suffix: String) = "custom_icon_${type.key}_$suffix"

    companion object {
        const val PREFS_NAME = "emoji_battery_settings"
        private const val KEY_ENABLED = "emoji_battery_enabled"
        private const val KEY_BATTERY_ID = "battery_id"
        private const val KEY_EMOJI_ID = "emoji_id"
        private const val KEY_EMOJI_BATTERY_SIZE = "emoji_battery_size_dp"
        private const val KEY_PERCENT_SIZE = "percent_size_dp"
        private const val KEY_PERCENT_COLOR = "percent_color_index"
        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_BAR_HEIGHT = "bar_height_dp"
        private const val KEY_MARGIN_LEFT = "margin_left_dp"
        private const val KEY_MARGIN_RIGHT = "margin_right_dp"
        private const val KEY_CONTENT_COLOR = "content_color_index"
        private const val KEY_CHARGE = "charge_index"
        private const val KEY_DATA_TYPE = "data_type_index"
        private const val KEY_DATE_TEMPLATE = "date_template_index"
        private const val KEY_EMOTION_STYLE = "emotion_style_id"
        private const val KEY_SHOW_DATE = "show_date"
        private const val KEY_SHOW_EMOTION = "show_emotion"
        private const val KEY_STICKERS = "stickers"
        private const val KEY_ANIMATION_ENABLED = "animation_enabled"
        private const val KEY_ANIMATION_SIZE = "animation_size_dp"
        private const val KEY_ANIMATION_STYLE = "animation_style_id"
        private const val KEY_NOTCH_STYLE = "notch_style_id"
        private const val KEY_NOTCH_VISIBLE = "notch_visible"
        private const val KEY_TROLL_ENABLED = "troll_mode_enabled"
        private const val KEY_TROLL_PERCENT = "troll_percent"
        private const val KEY_GESTURES_ENABLED = "gestures_enabled"
        private const val KEY_GESTURE_HAPTIC = "gesture_haptic_enabled"
        private const val KEY_GESTURE_ACTION_PREFIX = "gesture_action_"
        private const val J_ID = "id"
        private const val J_X = "x"
        private const val J_Y = "y"
        private const val J_SIZE = "size"
        private const val J_SCREEN = "screen"
        private const val J_LEFT = "left"
        private const val J_TOP = "top"
        private const val J_SW = "sw"
        private const val J_SH = "sh"
        private const val SUFFIX_SIZE = "size"
        private const val SUFFIX_COLOR = "color"
        private const val SUFFIX_VISIBLE = "visible"
    }
}
