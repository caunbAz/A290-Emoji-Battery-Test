package com.ag.sampleadsfirstflow.notification

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

sealed class NotificationType: Parcelable {
    @Parcelize
    class Reminder : NotificationType() {
        companion object {
            const val NOTIFY_ID = 4001
            const val REQUEST_OPEN_SPLASH = 402
            const val REQUEST_OPEN_REMINDER_LOCKSCREEN = 403
        }
    }

    @Parcelize
    data object Undefine : NotificationType()
}
