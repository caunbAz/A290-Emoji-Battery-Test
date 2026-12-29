package com.ag.sampleadsfirstflow.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.view.accessibility.AccessibilityEvent
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepository
import com.ag.sampleadsfirstflow.data.repository.StickerEditingState
import com.ag.sampleadsfirstflow.utils.permission.AccessibilityPermissionManager
import com.ag.sampleadsfirstflow.service.gesture.StatusBarGestureController
import com.ag.sampleadsfirstflow.service.overlay.StickerOverlayController
import com.ag.sampleadsfirstflow.service.statusbar.StatusBarOverlayController
import com.ag.sampleadsfirstflow.ui.home.MainActivity
import org.koin.android.ext.android.inject

/**
 * Accessibility Service của app: vẽ status bar giả phủ lên status bar thật qua [StatusBarOverlayController].
 * Notch + animation vẽ trong status bar giả; sticker ở [StickerOverlayController]; cử chỉ trên status bar ở [StatusBarGestureController].
 * Trạng thái bật/tắt kiểm bằng [AccessibilityPermissionManager.isGranted].
 */
class EmojiBatteryAccessibilityService : AccessibilityService() {

    private val settingsRepository: EmojiBatterySettingsRepository by inject()
    private val stickerEditing: StickerEditingState by inject()
    private val catalog: EmojiBatteryCatalog by inject()
    private val permissionManager: AccessibilityPermissionManager by inject()

    private var statusBarOverlay: StatusBarOverlayController? = null
    private var stickerOverlay: StickerOverlayController? = null
    private var gestureController: StatusBarGestureController? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        // onServiceConnected có thể gọi lại trên cùng instance: dừng controller cũ để không rò receiver / overlay.
        statusBarOverlay?.stop()
        statusBarOverlay = StatusBarOverlayController(this, settingsRepository, catalog).also { it.start() }
        // Thêm sau status bar để cửa sổ sticker nằm trên.
        stickerOverlay?.stop()
        stickerOverlay = StickerOverlayController(this, settingsRepository, stickerEditing, catalog).also { it.start() }
        // Cửa sổ cử chỉ nhận chạm nên thêm sau cùng (nằm trên).
        gestureController?.stop()
        gestureController = StatusBarGestureController(this, settingsRepository).also { it.start() }
        returnToAppIfPending()
    }

    /**
     * User vừa bật quyền từ màn hướng dẫn: đưa về lại MainActivity.
     * Accessibility service được miễn hạn chế mở activity từ background.
     */
    private fun returnToAppIfPending() {
        if (!permissionManager.isReturnToAppPending) return
        permissionManager.isReturnToAppPending = false
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            ),
        )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Xoay màn / đổi display size: đo lại chiều cao bar và bề rộng màn.
        statusBarOverlay?.refresh()
        stickerOverlay?.refresh()
        gestureController?.refresh()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        stopOverlays()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stopOverlays()
        super.onDestroy()
    }

    private fun stopOverlays() {
        statusBarOverlay?.stop()
        statusBarOverlay = null
        stickerOverlay?.stop()
        stickerOverlay = null
        gestureController?.stop()
        gestureController = null
    }
}
