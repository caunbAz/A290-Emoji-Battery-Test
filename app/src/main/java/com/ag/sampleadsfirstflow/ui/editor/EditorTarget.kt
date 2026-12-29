package com.ag.sampleadsfirstflow.ui.editor

import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.model.SettingLimits

/** Màn chỉnh đang mở. Mỗi màn chỉ sở hữu vài field của [EmojiBatterySettings]. */
sealed interface EditorTarget {

    /** Khoá dùng trong route điều hướng. */
    val key: String

    /** Chép các field màn này sở hữu từ [draft] sang [saved]. */
    fun merge(saved: EmojiBatterySettings, draft: EmojiBatterySettings): EmojiBatterySettings

    /** Phần này đang được chọn hiện trên status bar. */
    fun isVisible(settings: EmojiBatterySettings): Boolean = true

    fun withVisible(settings: EmojiBatterySettings, visible: Boolean): EmojiBatterySettings = settings

    /** Điền lựa chọn ban đầu cho mục chưa từng chọn, để bật switch là có thứ hiện ngay. */
    fun prepare(settings: EmojiBatterySettings, catalog: EmojiCatalog): EmojiBatterySettings = settings

    data object Custom : EditorTarget {
        override val key = "custom"
        override fun merge(saved: EmojiBatterySettings, draft: EmojiBatterySettings) = saved.copy(
            batteryId = draft.batteryId,
            emojiId = draft.emojiId,
            emojiBatterySizeDp = draft.emojiBatterySizeDp,
            percentSizeDp = draft.percentSizeDp,
            percentColorIndex = draft.percentColorIndex,
            themeId = draft.themeId,
            barHeightDp = draft.barHeightDp,
            marginLeftDp = draft.marginLeftDp,
            marginRightDp = draft.marginRightDp,
            contentColorIndex = draft.contentColorIndex,
        )
    }

    data class Part(val type: CustomIconType) : EditorTarget {
        override val key = type.key

        override fun merge(saved: EmojiBatterySettings, draft: EmojiBatterySettings): EmojiBatterySettings {
            val merged = saved.copy(customIcons = saved.customIcons + (type to draft.customIcon(type)))
            return when (type) {
                CustomIconType.DATE_TIME -> merged.copy(showDate = draft.showDate, dateTemplateIndex = draft.dateTemplateIndex)
                CustomIconType.EMOTION -> merged.copy(showEmotion = draft.showEmotion, emotionStyleId = draft.emotionStyleId)
                CustomIconType.DATA -> merged.copy(dataTypeIndex = draft.dataTypeIndex)
                CustomIconType.CHARGE -> merged.copy(chargeIndex = draft.chargeIndex)
                else -> merged
            }
        }

        override fun isVisible(settings: EmojiBatterySettings) =
            if (type == CustomIconType.EMOTION) settings.showEmotion else settings.customIcon(type).visible

        override fun withVisible(settings: EmojiBatterySettings, visible: Boolean) =
            if (type == CustomIconType.EMOTION) settings.copy(showEmotion = visible)
            else settings.copy(customIcons = settings.customIcons + (type to settings.customIcon(type).copy(visible = visible)))
    }

    data object Notch : EditorTarget {
        override val key = "notch"
        override fun merge(saved: EmojiBatterySettings, draft: EmojiBatterySettings) =
            saved.copy(notchStyleId = draft.notchStyleId, notchVisible = draft.notchVisible)

        override fun isVisible(settings: EmojiBatterySettings) = settings.notchVisible
        override fun withVisible(settings: EmojiBatterySettings, visible: Boolean) = settings.copy(notchVisible = visible)
    }

    data object Stickers : EditorTarget {
        override val key = "stickers"
        override fun merge(saved: EmojiBatterySettings, draft: EmojiBatterySettings) = saved.copy(stickers = draft.stickers)
    }

    data object Animation : EditorTarget {
        override val key = "animation"
        override fun merge(saved: EmojiBatterySettings, draft: EmojiBatterySettings) = saved.copy(
            animationEnabled = draft.animationEnabled,
            animationSizeDp = draft.animationSizeDp,
            animationStyleId = draft.animationStyleId,
        )

        override fun isVisible(settings: EmojiBatterySettings) = settings.animationEnabled
        override fun withVisible(settings: EmojiBatterySettings, visible: Boolean) = settings.copy(animationEnabled = visible)
        override fun prepare(settings: EmojiBatterySettings, catalog: EmojiCatalog) =
            if (catalog.animation(settings.animationStyleId) != null) settings
            else settings.copy(animationStyleId = catalog.animations.firstOrNull()?.id ?: settings.animationStyleId)
    }

    data object Troll : EditorTarget {
        override val key = "troll"
        override fun merge(saved: EmojiBatterySettings, draft: EmojiBatterySettings) =
            saved.copy(trollEnabled = draft.trollEnabled, trollPercent = draft.trollPercent)

        override fun isVisible(settings: EmojiBatterySettings) = settings.trollEnabled
        override fun withVisible(settings: EmojiBatterySettings, visible: Boolean) = settings.copy(trollEnabled = visible)
        override fun prepare(settings: EmojiBatterySettings, catalog: EmojiCatalog) =
            settings.copy(trollPercent = settings.trollPercent ?: SettingLimits.DEFAULT_TROLL_PERCENT)
    }

    companion object {
        fun fromKey(key: String?): EditorTarget? =
            listOf(Custom, Notch, Stickers, Animation, Troll).firstOrNull { it.key == key }
                ?: CustomIconType.entries.firstOrNull { it.key == key }?.let(::Part)
    }
}

/** Bản nháp của một màn chỉnh; [baseline] là mốc của lần mở màn / lưu gần nhất. */
data class EditorDraft(
    val target: EditorTarget,
    val baseline: EmojiBatterySettings,
    val current: EmojiBatterySettings = baseline,
) {
    val isDirty: Boolean get() = target.merge(baseline, current) != target.merge(baseline, baseline)

    fun edit(transform: (EmojiBatterySettings) -> EmojiBatterySettings) = copy(current = transform(current))

    /** Cấu hình cần lưu khi Apply: áp nháp lên [saved] và bật status bar giả. */
    fun applyTo(saved: EmojiBatterySettings) = target.merge(saved, current).copy(emojiBatteryEnabled = true)

    /** Nháp sau khi đã lưu: không còn thay đổi nào. */
    fun committed() = copy(baseline = current)

    /** Đổi một giá trị được ghi ngay vào cấu hình thật nên không tính là thay đổi chưa lưu. */
    fun editSaved(transform: (EmojiBatterySettings) -> EmojiBatterySettings) = copy(baseline = transform(baseline), current = transform(current))
}
