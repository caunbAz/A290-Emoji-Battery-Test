package com.ag.sampleadsfirstflow.ui

import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.EmojiCatalog
import com.ag.sampleadsfirstflow.data.model.SettingLimits
import com.ag.sampleadsfirstflow.data.model.StickerPlacement
import com.ag.sampleadsfirstflow.data.model.StyleItem
import com.ag.sampleadsfirstflow.ui.editor.EditorDraft
import com.ag.sampleadsfirstflow.ui.editor.EditorTarget
import com.ag.sampleadsfirstflow.ui.editor.StickerGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorDraftTest {

    private val saved = EmojiBatterySettings(emojiBatteryEnabled = false)
    private val targets = listOf(EditorTarget.Custom, EditorTarget.Notch, EditorTarget.Stickers, EditorTarget.Animation, EditorTarget.Troll) +
        CustomIconType.entries.map(EditorTarget::Part)
    private val catalog = EmojiCatalog(
        categories = emptyList(), batteries = emptyList(), emojis = emptyList(), presets = emptyList(), themes = emptyList(),
        emotions = emptyList(), stickers = emptyList(), animations = listOf(StyleItem(4, "u"), StyleItem(5, "u")),
    )

    /** Mọi field đều khác mặc định để lộ field bị chép nhầm. */
    private val changed = EmojiBatterySettings(
        batteryId = 1, emojiId = 2, emojiBatterySizeDp = 30, percentSizeDp = 30, themeId = 3, barHeightDp = 60, marginLeftDp = 1, marginRightDp = 2,
        contentColorIndex = 4, customIcons = CustomIconType.entries.associateWith { saved.customIcon(it).copy(sizeDp = 33) }, chargeIndex = 5,
        dataTypeIndex = 6, dateTemplateIndex = 3, emotionStyleId = 9, showDate = true, showEmotion = false,
        stickers = listOf(StickerPlacement(1, 0f, 0f, 20f)), animationEnabled = true, animationSizeDp = 20, animationStyleId = 5,
        notchStyleId = 4, notchVisible = false, trollEnabled = true, trollPercent = 120f,
    )

    @Test
    fun `route keys are unique and round trip`() {
        assertEquals(targets.size, targets.map { it.key }.toSet().size)
        targets.forEach { assertEquals(it, EditorTarget.fromKey(it.key)) }
    }

    @Test
    fun `each screen only writes the fields it owns`() {
        val notch = EditorTarget.Notch.merge(saved, changed)
        assertEquals(saved.copy(notchStyleId = 4, notchVisible = false), notch)
        val wifi = EditorTarget.Part(CustomIconType.WIFI).merge(saved, changed)
        assertEquals(saved.copy(customIcons = mapOf(CustomIconType.WIFI to changed.customIcon(CustomIconType.WIFI))), wifi)
        val custom = EditorTarget.Custom.merge(saved, changed)
        assertEquals(saved.animationSizeDp, custom.animationSizeDp)
        assertEquals(changed.themeId, custom.themeId)
    }

    @Test
    fun `all screens together cover every editable field`() {
        val merged = targets.fold(saved) { acc, target -> target.merge(acc, changed) }
        assertEquals(changed.copy(emojiBatteryEnabled = false), merged)
    }

    @Test
    fun `draft is dirty until changes are committed or reverted`() {
        val draft = EditorDraft(EditorTarget.Custom, saved)
        assertFalse(draft.isDirty)
        val edited = draft.edit { it.copy(batteryId = 1) }
        assertTrue(edited.isDirty)
        assertFalse(edited.edit { it.copy(batteryId = saved.batteryId) }.isDirty)
        assertFalse(edited.committed().isDirty)
    }

    @Test
    fun `applying turns the emoji battery on and keeps settings changed elsewhere`() {
        val draft = EditorDraft(EditorTarget.Custom, saved).edit { it.copy(batteryId = 1) }
        val result = draft.applyTo(saved.copy(gestureHapticEnabled = false))
        assertTrue(result.emojiBatteryEnabled)
        assertEquals(1, result.batteryId)
        assertFalse(result.gestureHapticEnabled)
    }

    @Test
    fun `hiding a part does not discard or commit pending edits`() {
        val target = EditorTarget.Part(CustomIconType.EMOTION)
        val draft = EditorDraft(target, saved).edit { it.copy(emotionStyleId = 9) }
        val hidden = draft.editSaved { target.withVisible(it, false) }
        assertFalse(target.isVisible(hidden.current))
        assertTrue(hidden.isDirty)
        assertFalse(EditorDraft(target, saved).editSaved { target.withVisible(it, false) }.isDirty)
    }

    @Test
    fun `visibility switch round trips for every part that has one`() {
        (targets - EditorTarget.Custom - EditorTarget.Stickers).forEach { target ->
            assertTrue(target.key, target.isVisible(target.withVisible(saved, true)))
            assertFalse(target.key, target.isVisible(target.withVisible(saved, false)))
        }
    }

    @Test
    fun `animation and troll start with something to show`() {
        assertEquals(4, EditorTarget.Animation.prepare(saved, catalog).animationStyleId)
        assertEquals(5, EditorTarget.Animation.prepare(saved.copy(animationStyleId = 5), catalog).animationStyleId)
        assertEquals(SettingLimits.DEFAULT_TROLL_PERCENT, EditorTarget.Troll.prepare(saved, catalog).trollPercent)
        assertEquals(10f, EditorTarget.Troll.prepare(saved.copy(trollPercent = 10f), catalog).trollPercent)
    }

    // Vùng chỉnh bằng nửa màn hình, mật độ 2.
    private val geometry = StickerGeometry(500, 300, 1000, 2000, 2f)

    @Test
    fun `sticker maps from the canvas to the top of the real screen`() {
        val rect = geometry.toScreen(StickerPlacement(1, 0.5f, 0.5f, 50f))
        assertEquals(500, rect.left)
        assertEquals(300, rect.top)
        assertEquals(100, rect.size)
    }

    @Test
    fun `sticker stays inside the canvas while moved and resized`() {
        val sticker = StickerPlacement(1, 0.5f, 0.5f, 50f)
        val side = geometry.sidePx(sticker)
        assertEquals(50f, side)
        val moved = geometry.move(sticker, 10_000f, 10_000f)
        assertEquals(450f, moved.x * geometry.width, 0.01f)
        assertEquals(250f, moved.y * geometry.height, 0.01f)
        assertEquals(0f, geometry.move(sticker, -10_000f, -10_000f).x)
        val grown = geometry.resize(sticker, 10_000f)
        assertTrue(grown.y * geometry.height + geometry.sidePx(grown) <= geometry.height + 0.01f)
        assertEquals(SettingLimits.MIN_STICKER_SIZE.toFloat(), geometry.resize(sticker, -10_000f).sizeDp)
    }
}
