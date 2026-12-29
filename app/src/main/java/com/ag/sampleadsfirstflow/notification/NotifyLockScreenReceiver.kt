package com.ag.sampleadsfirstflow.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ag.sampleadsfirstflow.notification.alarm.NotificationExecutor
import com.ag.sampleadsfirstflow.notification.alarm.Schedule
import com.ag.sampleadsfirstflow.utils.extensions.parcelable

class NotifyLockScreenReceiver : BroadcastReceiver() {

    companion object {
        const val ARG_SCHEDULE_CONFIG = "ARG_SCHEDULE_CONFIG"
        const val ARG_REMINDER = "ARG_REMINDER"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context != null && intent != null) {
            runCatching {
                val scheduleConfig = runCatching {
                    intent.parcelable<Schedule>(ARG_SCHEDULE_CONFIG)
                }.getOrNull()

                val isReminder = runCatching {
                    intent.getBooleanExtra(ARG_REMINDER, false)
                }.getOrNull()
                if (isReminder == true) {
                    NotificationFactory.getInstance(context)
                        .pushNotificationByType(NotificationType.Reminder())
                }
                if (scheduleConfig is Schedule.Day) {
                    NotificationExecutor.create()
                        .pushIntervalOfDay(context, scheduleConfig, isReminder == true)
                }
            }
        }
    }
}
