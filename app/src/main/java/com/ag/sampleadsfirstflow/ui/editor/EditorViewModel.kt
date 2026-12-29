package com.ag.sampleadsfirstflow.ui.editor

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.model.CustomIconSettings
import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.model.SettingLimits
import com.ag.sampleadsfirstflow.data.model.StickerPlacement
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepository
import com.ag.sampleadsfirstflow.data.repository.StickerEditingState
import com.ag.sampleadsfirstflow.service.statusbar.SlotKey
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarMetrics
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarSlotLimits
import com.ag.sampleadsfirstflow.utils.permission.AccessibilityPermissionManager
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class EditorUiState(
    val target: EditorTarget,
    val draft: EmojiBatterySettings,
    val catalog: EmojiCatalog,
    /** Switch lớn đầu màn: phần này đang thật sự hiện trên status bar. */
    val checked: Boolean,
    val isDirty: Boolean,
) {
    val isDateShown: Boolean get() = checked && draft.showDate
}

sealed interface EditorEvent {
    data object RequestPermission : EditorEvent
    data class Applied(@param:StringRes val message: Int) : EditorEvent
}

/** [presetId], [themeId]: lựa chọn mang sẵn từ Explore / Themes, null = theo cấu hình đã lưu. */
data class EditorArgs(val target: EditorTarget, val presetId: Int? = null, val themeId: Int? = null)

/** Dùng chung cho mọi màn chỉnh: giữ nháp, chỉ ghi cấu hình thật khi Apply hoặc khi đổi switch. */
class EditorViewModel(
    args: EditorArgs,
    private val settingsRepository: EmojiBatterySettingsRepository,
    private val permissionManager: AccessibilityPermissionManager,
    private val stickerEditing: StickerEditingState,
    private val metrics: StatusBarMetrics,
    private val catalog: EmojiBatteryCatalog,
) : ViewModel() {

    private val draft = MutableStateFlow(EditorDraft(args.target, args.target.prepare(settingsRepository.settings.value, catalog.current)))
    private val events = Channel<EditorEvent>(Channel.BUFFERED)

    val eventFlow: Flow<EditorEvent> = events.receiveAsFlow()

    val uiState: StateFlow<EditorUiState> =
        combine(draft, settingsRepository.settings, permissionManager.granted, catalog.data, ::toState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toState(draft.value, settingsRepository.settings.value, permissionManager.isGranted(), catalog.current))

    init {
        catalog.current.presets.firstOrNull { it.id == args.presetId }?.let { preset ->
            edit { it.copy(batteryId = preset.battery?.id ?: it.batteryId, emojiId = preset.emoji?.id ?: it.emojiId) }
        }
        args.themeId?.let(::onTheme)
    }

    private fun toState(draft: EditorDraft, saved: EmojiBatterySettings, granted: Boolean, catalog: EmojiCatalog) = EditorUiState(
        target = draft.target,
        draft = draft.current,
        catalog = catalog,
        checked = granted && saved.emojiBatteryEnabled && draft.target.isVisible(saved),
        isDirty = draft.isDirty,
    )

    fun edit(transform: (EmojiBatterySettings) -> EmojiBatterySettings) = draft.update { it.edit(transform) }

    fun editIcon(type: CustomIconType, transform: (CustomIconSettings) -> CustomIconSettings) =
        edit { it.copy(customIcons = it.customIcons + (type to transform(it.customIcon(type)))) }

    /** Nền đổi sáng / tối thì màu chữ tự chọn trước đó có thể chìm vào nền, nên trở về màu theo nền. */
    fun onTheme(themeId: Int) = edit { if (it.themeId == themeId) it else it.copy(themeId = themeId, contentColorIndex = null) }

    /** Bật thì áp luôn cả cấu hình đang chọn; tắt chỉ ẩn phần này. Chưa có quyền thì xin quyền, không đổi gì. */
    fun onToggle() {
        val target = draft.value.target
        switch(!uiState.value.checked) { settings, on -> target.withVisible(settings, on) }
    }

    /** Ngày chỉ hiện khi cả phần Date & time đang hiện, nên bật ngày thì bật luôn cả phần. */
    fun onShowDateToggle() = switch(!uiState.value.isDateShown) { settings, on ->
        (if (on) EditorTarget.Part(CustomIconType.DATE_TIME).withVisible(settings, true) else settings).copy(showDate = on)
    }

    private fun switch(on: Boolean, transform: (EmojiBatterySettings, Boolean) -> EmojiBatterySettings) {
        if (!permissionManager.isGranted()) {
            events.trySend(EditorEvent.RequestPermission)
            return
        }
        val next = draft.value.editSaved { transform(it, on) }
        if (on) {
            settingsRepository.update(next::applyTo)
            draft.value = next.committed()
        } else {
            settingsRepository.update { transform(it, false) }
            draft.value = next
        }
    }

    fun onApply() {
        val applied = draft.value
        settingsRepository.update(applied::applyTo)
        draft.value = applied.committed()
        events.trySend(if (permissionManager.isGranted()) EditorEvent.Applied(appliedMessage(applied)) else EditorEvent.RequestPermission)
    }

    @StringRes
    private fun appliedMessage(applied: EditorDraft): Int = when {
        !applied.target.isVisible(applied.current) -> R.string.saved_but_hidden
        applied.target == EditorTarget.Stickers -> R.string.stickers_applied
        applied.target == EditorTarget.Animation -> R.string.animation_applied
        applied.target == EditorTarget.Troll -> R.string.troll_mode_is_on
        else -> R.string.applied_to_status_bar
    }

    /** Khoảng của slider cỡ: không quá chiều cao bar và chỗ còn lại của [key] trên status bar máy này ([key] null = chỉ theo chiều cao bar). */
    fun sizeRange(key: SlotKey?, barHeightDp: Int, max: Int): IntRange {
        val barMax = metrics.realBarHeightDp(barHeightDp)
        val upper = if (key == null) barMax.coerceIn(SettingLimits.MIN_ITEM_SIZE, max)
        else StatusBarSlotLimits.sliderMaxDp(key, barMax, SettingLimits.MIN_ITEM_SIZE, max)
        return SettingLimits.MIN_ITEM_SIZE..upper
    }

    /** Đang chọn thì bỏ; chưa thì thêm bằng [create]. Đủ số lượng thì trả false. */
    fun onStickerClick(id: Int, create: (index: Int) -> StickerPlacement): Boolean {
        val stickers = draft.value.current.stickers
        when {
            stickers.any { it.id == id } -> onStickerRemove(id)
            stickers.size >= SettingLimits.MAX_STICKERS -> return false
            else -> edit { it.copy(stickers = it.stickers + create(stickers.size)) }
        }
        return true
    }

    fun onStickerChange(placement: StickerPlacement) =
        edit { it.copy(stickers = it.stickers.map { item -> if (item.id == placement.id) placement else item }) }

    fun onStickerRemove(id: Int) = edit { it.copy(stickers = it.stickers.filterNot { item -> item.id == id }) }

    /** Màn Stickers đang mở thì ẩn sticker thật để không chồng lên vùng đang chỉnh. */
    fun setStickerEditing(active: Boolean) = stickerEditing.set(active)
}
