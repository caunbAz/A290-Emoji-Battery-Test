package com.ag.sampleadsfirstflow.data.model

/** Action gán cho một cử chỉ trên status bar; [key] là khoá lưu trữ. */
enum class GestureAction(val key: String) {
    NONE("none"),
    OPEN_APP("open_app"),
    BACK("back"),
    HOME("home"),
    RECENT_APPS("recent_apps"),
    NOTIFICATIONS("notifications"),
    CONTROL_CENTER("control_center"),
    POWER_MENU("power_menu"),
    LOCK_SCREEN("lock_screen"),
    SCREENSHOT("screenshot"),
    ;

    companion object {
        fun fromKey(key: String?): GestureAction? = entries.firstOrNull { it.key == key }
    }
}

/** Cử chỉ trên status bar kèm action mặc định khi user chưa chọn. */
enum class StatusBarGesture(val key: String, val defaultAction: GestureAction) {
    SINGLE_TAP("single_tap", GestureAction.NONE),
    SWIPE_DOWN("swipe_down", GestureAction.NOTIFICATIONS),
    SWIPE_RIGHT_TO_LEFT("swipe_right_to_left", GestureAction.NONE),
    SWIPE_LEFT_TO_RIGHT("swipe_left_to_right", GestureAction.CONTROL_CENTER),
    TAP_AND_HOLD("tap_and_hold", GestureAction.NONE),
}
