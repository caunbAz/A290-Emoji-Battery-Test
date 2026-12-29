package com.ag.sampleadsfirstflow.data.model

import kotlin.math.roundToInt

/** Làm tròn về bước [SettingLimits.TROLL_STEP] và kẹp trong 0..[SettingLimits.MAX_TROLL_PERCENT]. */
fun snapTrollPercent(value: Float): Float =
    ((value / SettingLimits.TROLL_STEP).roundToInt() * SettingLimits.TROLL_STEP).coerceIn(0f, SettingLimits.MAX_TROLL_PERCENT)

/** Phần số của "%": luôn là số nguyên vì bước chỉnh là 1. */
fun percentText(value: Float): String = value.roundToInt().toString()

/** Số % hiện trên status bar giả: Troll bật và đã Apply thì số giả, ngược lại % thật (null = chưa đọc được pin). */
fun displayedBatteryPercent(realPercent: Int?, trollEnabled: Boolean, trollPercent: Float?): String? =
    if (trollEnabled && trollPercent != null) percentText(snapTrollPercent(trollPercent)) else realPercent?.toString()
