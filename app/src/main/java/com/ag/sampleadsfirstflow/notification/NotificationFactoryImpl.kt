package com.ag.sampleadsfirstflow.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.notification.lockscreen.NotifyLockScreenActivity
import com.ag.sampleadsfirstflow.notification.model.listReminder
import com.ag.sampleadsfirstflow.utils.Language

class NotificationFactoryImpl(private val context: Context) : NotificationFactory {

    companion object {
        const val NOTIFICATION_CHANNEL_DEFAULT = "Reverse Singing Notification Default"
    }

    override fun pushNotificationByType(notificationType: NotificationType) {
        when (notificationType) {
            is NotificationType.Reminder -> {
                showNotificationReminder()
            }

            else -> {}
        }
    }

    override fun cancel(id: Int) {
        context.getNotificationManager().cancel(id)
    }

    override fun isActive(id: Int): Boolean {
        return context.getNotificationManager().activeNotifications.map { it.id }.contains(id)
    }


    private fun showNotificationReminder() {
        val notificationManager = context.getNotificationManager()
        notificationManager.cancel(NotificationType.Reminder.NOTIFY_ID)
        val notificationView =
            RemoteViews(context.packageName, R.layout.layout_notification_reminder)
        val currentContext = Language.createContextLocale(context)
        val content = listReminder.random()
        notificationView.setTextViewText(
            R.id.title,
            currentContext.getString(content.title)
        )
        notificationView.setTextViewText(
            R.id.description,
            currentContext.getString(content.cta)
        )

        val builder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_DEFAULT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setCustomContentView(notificationView)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(getFullScreenIntent(), true)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setChannelId(NOTIFICATION_CHANNEL_DEFAULT)
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_DEFAULT,
                context.getString(R.string.app_name),
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }
        notificationManager.notify(
            NotificationType.Reminder.NOTIFY_ID,
            builder.build()
        )
    }

    private fun getFullScreenIntent(): PendingIntent {
        val destination =
            NotifyLockScreenActivity::class.java
        val intent = Intent(context, destination)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        return PendingIntent.getActivity(
            context,
            NotificationType.Reminder.REQUEST_OPEN_REMINDER_LOCKSCREEN,
            intent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
fun Context.getNotificationManager() =
    getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
fun Context.isUseFullScreenIntent(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        getNotificationManager().canUseFullScreenIntent()
    } else {
        true
    }
}
