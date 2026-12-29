package com.ag.sampleadsfirstflow.service.statusbar

import java.util.Locale

/** 24h → "HH:mm"; 12h → "h:mm" (không AM/PM). [hourOfDay] 0..23. */
fun formatStatusBarTime(hourOfDay: Int, minute: Int, is24Hour: Boolean): String {
    if (is24Hour) return String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
    val hour12 = if (hourOfDay % 12 == 0) 12 else hourOfDay % 12
    return String.format(Locale.US, "%d:%02d", hour12, minute)
}
