package com.ag.sampleadsfirstflow.notification.alarm

import android.content.Context

interface NotificationExecutor {
    fun pushIntervalOfDay(
        context: Context,
        schedule: Schedule.Day,
        isReminder: Boolean = false,
    )

    fun pushIntervalOfWeek(
        context: Context,
        schedule: Schedule.Week,
        isReminder: Boolean = false,
    )

    companion object {
        @JvmStatic
        fun create(): NotificationExecutor = AlarmManagerNotifyExecutor.getInstance()
    }
}
