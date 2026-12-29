package com.ag.sampleadsfirstflow.data

import com.ag.sampleadsfirstflow.data.model.DateTemplate
import com.ag.sampleadsfirstflow.data.model.SettingLimits
import com.ag.sampleadsfirstflow.data.model.displayedBatteryPercent
import com.ag.sampleadsfirstflow.data.model.snapTrollPercent
import com.ag.sampleadsfirstflow.remoteconfig.model.emoji.EmojiAssetConfig
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.Locale

class StatusBarModelsTest {

    private val date = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15) }.time

    @Test
    fun `date templates render the six supported styles`() {
        assertEquals(
            listOf("Tue, Dec 15", "Dec 15", "Tue 15", "15/12", "Tuesday", "15 Dec"),
            DateTemplate.entries.map { it.format(date, Locale.US) },
        )
    }

    @Test
    fun `unknown date template falls back to the first one`() {
        assertEquals(DateTemplate.entries.first(), DateTemplate.of(-1))
        assertEquals(DateTemplate.entries.first(), DateTemplate.of(99))
    }

    @Test
    fun `fake percent replaces the real one only when troll mode is on and a value was applied`() {
        assertEquals("42", displayedBatteryPercent(42, trollEnabled = false, trollPercent = 120f))
        assertEquals("42", displayedBatteryPercent(42, trollEnabled = true, trollPercent = null))
        assertEquals("120", displayedBatteryPercent(42, trollEnabled = true, trollPercent = 120f))
        assertNull(displayedBatteryPercent(null, trollEnabled = false, trollPercent = 120f))
    }

    @Test
    fun `fake percent is rounded and kept inside its limits`() {
        assertEquals(85f, snapTrollPercent(84.6f))
        assertEquals(0f, snapTrollPercent(-5f))
        assertEquals(SettingLimits.MAX_TROLL_PERCENT, snapTrollPercent(999f))
    }

    @Test
    fun `asset paths resolve against the base url`() {
        val config = EmojiAssetConfig(baseUrl = "https://host/app/")
        assertEquals("https://host/app/a/b.png", config.resolve("/a/b.png"))
        assertEquals("https://cdn/x.png", config.resolve("https://cdn/x.png"))
        assertNull(config.resolve(""))
        assertNull(EmojiAssetConfig(baseUrl = "").resolve("a.png"))
    }

    @Test
    fun `bundled catalog is complete and covers the default battery and emoji`() {
        val config = Gson().fromJson(File("src/main/res/raw/emoji_assets_default.json").readText(), EmojiAssetConfig::class.java)
        val batteries = config.batteries.orEmpty().map { it.id }
        val emojis = config.emojis.orEmpty().map { it.id }
        assertTrue(SettingLimits.DEFAULT_BATTERY_ID in batteries)
        assertTrue(SettingLimits.DEFAULT_EMOJI_ID in emojis)
        assertTrue(config.presets.orEmpty().all { it.batteryId in batteries && it.emojiId in emojis })
        assertTrue(listOf(config.themes, config.emotions, config.stickers, config.animations).none { it.isNullOrEmpty() })
        listOf(batteries, emojis, config.presets.orEmpty().map { it.id }).forEach { ids -> assertEquals(ids.size, ids.toSet().size) }
        // Id 0 dành cho ô "None".
        assertTrue(SettingLimits.NO_ITEM !in batteries && SettingLimits.NO_ITEM !in emojis)
    }
}
