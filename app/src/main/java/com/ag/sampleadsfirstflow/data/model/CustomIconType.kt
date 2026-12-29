package com.ag.sampleadsfirstflow.data.model

/** Phần của status bar có màn chỉnh riêng; [key] dùng làm khoá lưu trữ. */
enum class CustomIconType(val key: String) {
    AIRPLANE("airplane"),
    RINGER("ringer"),
    DATE_TIME("date_time"),
    HOTSPOT("hotspot"),
    EMOTION("emotion"),
    WIFI("wifi"),
    SIGNAL("signal"),
    DATA("data"),
    CHARGE("charge"),
}
