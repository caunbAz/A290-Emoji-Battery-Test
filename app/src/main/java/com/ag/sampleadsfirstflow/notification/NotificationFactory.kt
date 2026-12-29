package com.ag.sampleadsfirstflow.notification

import android.content.Context

interface NotificationFactory {
    fun pushNotificationByType(notificationType: NotificationType)

    fun cancel(id: Int)

    fun isActive(id: Int): Boolean

    companion object {
        @JvmStatic
        fun getInstance(context: Context): NotificationFactory = NotificationFactoryImpl(context)
    }
}
