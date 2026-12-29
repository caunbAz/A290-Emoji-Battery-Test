package com.ag.sampleadsfirstflow.service.overlay.common

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Theo dõi bật/tắt màn hình: SCREEN_OFF → tắt; SCREEN_ON và USER_PRESENT → bật.
 * [isScreenOn] là trạng thái hiện tại (đọc được ngay sau [start]). Mọi hàm gọi trên main thread.
 */
class ScreenStateObserver(private val context: Context) {

    /** Mặc định true; chỉ phản ánh đúng sau [start] (trước đó chưa đọc trạng thái thật). */
    var isScreenOn = true
        private set

    private var receiver: BroadcastReceiver? = null

    /** Đăng ký receiver; [onChange] được gọi mỗi khi nhận SCREEN_OFF / SCREEN_ON / USER_PRESENT. Gọi lại khi đang chạy thì bỏ qua. */
    fun start(onChange: (screenOn: Boolean) -> Unit) {
        if (receiver != null) return
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        isScreenOn = false
                        onChange(false)
                    }
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                        isScreenOn = true
                        onChange(true)
                    }
                }
            }
        }
        receiver = newReceiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(context, newReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        // Đọc sau khi đăng ký receiver: màn tắt giữa hai bước vẫn nhận được SCREEN_OFF.
        isScreenOn = context.getSystemService(PowerManager::class.java).isInteractive
    }

    /** Huỷ đăng ký receiver; gọi nhiều lần không sao. */
    fun stop() {
        val current = receiver ?: return
        receiver = null
        try {
            context.unregisterReceiver(current)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Receiver chưa đăng ký", e)
        }
    }

    private companion object {
        const val TAG = "ScreenStateObserver"
    }
}
