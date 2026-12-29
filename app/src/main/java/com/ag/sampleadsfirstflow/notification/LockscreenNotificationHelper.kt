package com.ag.sampleadsfirstflow.notification

import android.content.Context
import android.util.Log
import com.ag.sampleadsfirstflow.BuildConfig
import com.ag.sampleadsfirstflow.notification.alarm.NotificationExecutor
import com.ag.sampleadsfirstflow.notification.alarm.Schedule
import com.ag.sampleadsfirstflow.remoteconfig.config.RemoteAdsConfiguration

object LockscreenNotificationHelper {

    private const val TAG = "LockscreenNotification"

    /**
     * Setup lockscreen notifications based on remote config
     * Call this after remote config is fetched successfully
     *
     * Note: Controlled by BuildConfig.ENABLE_LOCKSCREEN_NOTIFICATION flag
     */
    fun setupLockscreenNotifications(context: Context) {
        // Check if lockscreen notification is enabled via BuildConfig
        if (!BuildConfig.ENABLE_LOCKSCREEN_NOTIFICATION) {
            Log.d(TAG, "Lockscreen notification disabled by BuildConfig")
            return
        }

        val remoteConfig = RemoteAdsConfiguration.getInstance()

        // Get schedules from remote config
        val schedules = remoteConfig.lockscreenNotificationSchedules

        // If schedules is empty, don't setup anything
        if (schedules.isEmpty()) {
            Log.d(TAG, "No schedules configured, skipping setup")
            return
        }

        // Schedule notifications for each time slot
        schedules.forEachIndexed { index, (hour, minute) ->
            val scheduleId = LockscreenNotificationConstants.SCHEDULE_ID_TIME_1 + index

            val schedule = Schedule.Day(
                hour = hour,
                minute = minute,
                scheduleId = scheduleId
            )

            NotificationExecutor.create()
                .pushIntervalOfDay(context, schedule, isReminder = true)
        }
    }

    /**
     * Cancel all lockscreen notifications
     */
    fun cancelAllLockscreenNotifications(context: Context) {
        // Note: To properly cancel, you would need to use AlarmManager.cancel()
        // with the same PendingIntent used when scheduling
        // This is a simplified version
    }
}
// Lockscreen Notification Constants
object LockscreenNotificationConstants {
    const val NOTIFICATION_CHANNEL_ID = "reverse_singing_reminders"
    const val NOTIFICATION_CHANNEL_NAME = "Daily Reminders"

    // Default schedule times (3:00, 8:00, 13:00, 18:00, 23:00)
    const val DEFAULT_HOUR_1 = 3
    const val DEFAULT_MINUTE_1 = 0
    const val DEFAULT_HOUR_2 = 8
    const val DEFAULT_MINUTE_2 = 0
    const val DEFAULT_HOUR_3 = 13
    const val DEFAULT_MINUTE_3 = 0
    const val DEFAULT_HOUR_4 = 18
    const val DEFAULT_MINUTE_4 = 0
    const val DEFAULT_HOUR_5 = 23
    const val DEFAULT_MINUTE_5 = 0

    // Schedule IDs for each time slot
    const val SCHEDULE_ID_TIME_1 = 5001
    const val SCHEDULE_ID_TIME_2 = 5002
    const val SCHEDULE_ID_TIME_3 = 5003
    const val SCHEDULE_ID_TIME_4 = 5004
    const val SCHEDULE_ID_TIME_5 = 5005
}

