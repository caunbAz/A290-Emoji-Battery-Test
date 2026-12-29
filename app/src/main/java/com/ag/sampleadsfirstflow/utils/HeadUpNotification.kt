package com.ag.sampleadsfirstflow.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TaskStackBuilder
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ui.splash.SplashActivity

class HeadUpNotification {
    companion object {
        const val HEADER_CHANNEL_ID = "HEADER_SAMPLE_ADS_CHANNEL_ID"
        const val HEADER_CHANNEL_NAME = "App Notifications"
        const val HEADER_CHANNEL_DESCRIPTION = "Notifications for App"

        const val FOREGROUND_NOTIFICATION_ID = 5290
        const val BACKGROUND_NOTIFICATION_ID = 2905

        @Volatile
        private var instance: HeadUpNotification? = null

        fun getInstance() = instance ?: synchronized(this) {
            instance ?: HeadUpNotification().also { instance = it }
        }
    }

    /**
     * Notification hiển thị khi user vào màn Home lần đầu
     */
    fun getOnAppForegroundedNotification(context: Context): Notification {
        val textColor = getTextColorBasedOnTheme(context)

        val expandLayout = RemoteViews(context.packageName, R.layout.layout_expand_notification).apply {
            setTextColor(R.id.tvHeadLine, textColor)
            setTextColor(R.id.tvContent, textColor)
            setTextViewText(R.id.tvHeadLine, context.getString(R.string.header_noty_home))
            setTextViewText(R.id.tvContent, context.getString(R.string.des_noty_home))
        }

        val collapseLayout = RemoteViews(context.packageName, R.layout.layout_collapse_notification).apply {
            setTextColor(R.id.tvHeadLine, textColor)
            setTextColor(R.id.tvContent, textColor)
            setTextViewText(R.id.tvHeadLine, context.getString(R.string.header_noty_home))
            setTextViewText(R.id.tvContent, context.getString(R.string.des_noty_home))
        }

        return NotificationCompat.Builder(context, HEADER_CHANNEL_ID)
            .setCustomContentView(collapseLayout)
            .setCustomHeadsUpContentView(expandLayout)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setColor(context.resources.getColor(R.color.white, context.theme))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(getHeadUpNotificationIntent(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /**
     * Notification hiển thị khi app vào background
     */
    fun getOnAppBackgroundedNotification(context: Context): Notification {
        val textColor = getTextColorBasedOnTheme(context)

        val expandLayout = RemoteViews(context.packageName, R.layout.layout_expand_notification).apply {
            setTextColor(R.id.tvHeadLine, textColor)
            setTextColor(R.id.tvContent, textColor)
            setTextViewText(R.id.tvHeadLine, context.getString(R.string.header_noty_out_app))
            setTextViewText(R.id.tvContent, context.getString(R.string.des_noty_out_app))
        }

        val collapseLayout = RemoteViews(context.packageName, R.layout.layout_collapse_notification).apply {
            setTextColor(R.id.tvHeadLine, textColor)
            setTextColor(R.id.tvContent, textColor)
            setTextViewText(R.id.tvHeadLine, context.getString(R.string.header_noty_out_app))
            setTextViewText(R.id.tvContent, context.getString(R.string.des_noty_out_app))
        }

        return NotificationCompat.Builder(context, HEADER_CHANNEL_ID)
            .setCustomContentView(collapseLayout)
            .setCustomHeadsUpContentView(expandLayout)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setColor(context.resources.getColor(R.color.white, context.theme))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(getHeadUpNotificationIntent(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /**
     * Detect dark/light mode để set màu text phù hợp
     */
    private fun getTextColorBasedOnTheme(context: Context): Int {
        val isDarkMode = when (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) {
            Configuration.UI_MODE_NIGHT_YES -> true
            else -> false
        }
        return if (isDarkMode)
            ContextCompat.getColor(context, R.color.white)
        else
            ContextCompat.getColor(context, R.color.black)
    }

    /**
     * PendingIntent khi tap vào notification -> mở app
     */
    private fun getHeadUpNotificationIntent(context: Context): PendingIntent {
        val intent = Intent(context, SplashActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return TaskStackBuilder.create(context).run {
            addNextIntentWithParentStack(intent)
            getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)!!
        }
    }

    /**
     * Tạo Notification Channel (bắt buộc cho Android O+)
     * Gọi trong Application.onCreate()
     */
    fun createHeadUpNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(HEADER_CHANNEL_ID, HEADER_CHANNEL_NAME, importance).apply {
                description = HEADER_CHANNEL_DESCRIPTION
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Clear notification by ID
     */
    fun clearNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
