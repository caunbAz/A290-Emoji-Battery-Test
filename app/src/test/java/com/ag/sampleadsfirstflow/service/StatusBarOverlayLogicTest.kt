package com.ag.sampleadsfirstflow.service

import com.ag.sampleadsfirstflow.data.model.StatusBarGesture
import com.ag.sampleadsfirstflow.service.gesture.StatusBarGestureClassifier.classify
import com.ag.sampleadsfirstflow.service.overlay.StatusBarAnchor
import com.ag.sampleadsfirstflow.service.statusbar.SlotKey
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarSlot
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarSlotLimits
import com.ag.sampleadsfirstflow.service.statusbar.formatStatusBarTime
import com.ag.sampleadsfirstflow.service.statusbar.isDataTypeVisible
import com.ag.sampleadsfirstflow.service.statusbar.slotCapsPx
import com.ag.sampleadsfirstflow.service.statusbar.slotMaxHeightPx
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusBarOverlayLogicTest {

    @After
    fun tearDown() = StatusBarSlotLimits.publish(null)

    @Test
    fun `swipes are classified by their longest axis`() {
        assertEquals(StatusBarGesture.SWIPE_DOWN, classify(10f, 80f, 40f))
        assertEquals(StatusBarGesture.SWIPE_LEFT_TO_RIGHT, classify(80f, 10f, 40f))
        assertEquals(StatusBarGesture.SWIPE_RIGHT_TO_LEFT, classify(-80f, 10f, 40f))
        assertNull(classify(0f, -80f, 40f))
        assertNull(classify(20f, 20f, 40f))
    }

    @Test
    fun `slots share the row by weight`() {
        val caps = slotCapsPx(100, listOf(StatusBarSlot.RINGER, StatusBarSlot.HOTSPOT))
        assertEquals(50f, caps.getValue(StatusBarSlot.RINGER))
        assertEquals(100f, caps.values.sum())
        assertEquals(0f, slotCapsPx(-1, listOf(StatusBarSlot.RINGER)).getValue(StatusBarSlot.RINGER))
        assertTrue(slotCapsPx(100, emptyList()).isEmpty())
    }

    @Test
    fun `item height is limited by both the bar and the slot width`() {
        assertEquals(30f, slotMaxHeightPx(30f, 100f, 2f))
        assertEquals(20f, slotMaxHeightPx(30f, 40f, 2f))
        assertEquals(30f, slotMaxHeightPx(30f, 40f, 0f))
    }

    @Test
    fun `slider maximum follows the published limit when there is one`() {
        assertEquals(40, StatusBarSlotLimits.sliderMaxDp(SlotKey.WIFI, 40, 16, 64))
        StatusBarSlotLimits.publish(mapOf(SlotKey.WIFI to 25, SlotKey.PERCENT to 5))
        assertEquals(25, StatusBarSlotLimits.sliderMaxDp(SlotKey.WIFI, 40, 16, 64))
        assertEquals(16, StatusBarSlotLimits.sliderMaxDp(SlotKey.PERCENT, 40, 16, 64))
        assertEquals(40, StatusBarSlotLimits.sliderMaxDp(SlotKey.DATE, 40, 16, 64))
    }

    @Test
    fun `time follows the device clock format`() {
        assertEquals("09:05", formatStatusBarTime(9, 5, true))
        assertEquals("12:00", formatStatusBarTime(0, 0, false))
        assertEquals("1:30", formatStatusBarTime(13, 30, false))
    }

    @Test
    fun `data type is only shown on mobile data`() {
        assertTrue(isDataTypeVisible(airplane = false, cellular = true))
        assertFalse(isDataTypeVisible(airplane = true, cellular = true))
        assertFalse(isDataTypeVisible(airplane = false, cellular = false))
    }

    @Test
    fun `window position is corrected once and gives up after the attempt limit`() {
        assertEquals(StatusBarAnchor.CorrectionStep(-90, 0 + 90, true), StatusBarAnchor.correctionStep(0, 90, 0, 0, 1, 3))
        assertEquals(StatusBarAnchor.CorrectionStep(90, -90, false), StatusBarAnchor.correctionStep(0, 0, 90, 0, 0, 3))
        assertEquals(StatusBarAnchor.CorrectionStep(0, 0, true), StatusBarAnchor.correctionStep(0, -90, 90, 0, 3, 3))
    }
}
