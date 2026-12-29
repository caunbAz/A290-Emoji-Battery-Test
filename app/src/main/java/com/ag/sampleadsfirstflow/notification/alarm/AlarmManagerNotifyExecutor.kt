package com.ag.sampleadsfirstflow.notification.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ag.sampleadsfirstflow.notification.NotifyLockScreenReceiver
import java.util.Calendar
import java.util.Locale

class AlarmManagerNotifyExecutor : NotificationExecutor {
    override fun pushIntervalOfDay(context: Context, schedule: Schedule.Day, isReminder: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent =
            Intent(context.applicationContext, NotifyLockScreenReceiver::class.java).let { intent ->
                intent.putExtra(NotifyLockScreenReceiver.ARG_SCHEDULE_CONFIG, schedule)
                intent.putExtra(NotifyLockScreenReceiver.ARG_REMINDER, isReminder)
                PendingIntent.getBroadcast(
                    context,
                    schedule.scheduleId,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
        val hour = schedule.hour
        val minute = schedule.minute

        val calendarSetInDay = Calendar.getInstance(Locale.ROOT).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        val calendarCurrentTime = Calendar.getInstance(Locale.ROOT).apply {
            add(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
        }
        if (calendarCurrentTime.timeInMillis - calendarSetInDay.timeInMillis > 0) {
            calendarSetInDay.add(Calendar.DATE, 1)
        }

        val canScheduleExactAlarms =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canScheduleExactAlarms) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendarSetInDay.timeInMillis,
                    intent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendarSetInDay.timeInMillis,
                    intent
                )
            }
        }
    }

    override fun pushIntervalOfWeek(
        context: Context,
        schedule: Schedule.Week,
        isReminder: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent =
            Intent(context.applicationContext, NotifyLockScreenReceiver::class.java).let { intent ->
                intent.putExtra(NotifyLockScreenReceiver.ARG_SCHEDULE_CONFIG, schedule)
                intent.putExtra(NotifyLockScreenReceiver.ARG_REMINDER, isReminder)
                PendingIntent.getBroadcast(
                    context,
                    schedule.scheduleId,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
        val dayOfWeek = schedule.dayOfWeek
        val hour = schedule.hour
        val minute = schedule.minute
        val currentTime = System.currentTimeMillis()
        val calendarSetInDay = Calendar.getInstance(Locale.ROOT).apply {
            timeInMillis = currentTime
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        if (calendarSetInDay.timeInMillis <= currentTime) {
            calendarSetInDay.add(Calendar.DAY_OF_YEAR, 7)
        }

        val canScheduleExactAlarms =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canScheduleExactAlarms) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendarSetInDay.timeInMillis,
                    intent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendarSetInDay.timeInMillis,
                    intent
                )
            }
        }
    }

    companion object {
        fun getInstance() = AlarmManagerNotifyExecutor()
    }
}
