package com.ag.sampleadsfirstflow.utils

import android.app.Activity
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.ag.sampleadsfirstflow.ui.home.MainActivity

/**
 * Manages HeadUp Notification lifecycle registration.
 *
 * Encapsulates all Activity + Process lifecycle logic that was previously
 * in MyApplication. Call [register] once in Application.onCreate().
 *
 * Behavior:
 * - Foreground notification: shown each time MainActivity is resumed
 * - Background notification: shown when app goes to background
 * - Background notification: cleared when app returns to foreground
 */
object HeadUpNotificationManager {

    private const val TAG = "HeadUpNotificationManager"

    fun register(application: Application) {
        val headUpNotification = HeadUpNotification.getInstance()
        headUpNotification.createHeadUpNotificationChannel(application)
        registerActivityLifecycle(application, headUpNotification)
        registerProcessLifecycle(application, headUpNotification)
    }

    private fun registerActivityLifecycle(
        application: Application,
        headUpNotification: HeadUpNotification
    ) {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                if (activity !is MainActivity) return

                headUpNotification.clearNotification(activity, HeadUpNotification.BACKGROUND_NOTIFICATION_ID)

                try {
                    val notification = headUpNotification.getOnAppForegroundedNotification(activity)
                    val notificationManager = activity.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.notify(HeadUpNotification.FOREGROUND_NOTIFICATION_ID, notification)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to show foreground notification", e)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    private fun registerProcessLifecycle(
        application: Application,
        headUpNotification: HeadUpNotification
    ) {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                headUpNotification.clearNotification(
                    application,
                    HeadUpNotification.BACKGROUND_NOTIFICATION_ID
                )
            }

            override fun onStop(owner: LifecycleOwner) {
                try {
                    val notification = headUpNotification.getOnAppBackgroundedNotification(application)
                    val notificationManager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.notify(HeadUpNotification.BACKGROUND_NOTIFICATION_ID, notification)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to show background notification", e)
                }
            }
        })
    }
}
