package com.ag.sampleadsfirstflow.service.gesture

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.GestureAction
import com.ag.sampleadsfirstflow.data.model.StatusBarGesture
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepository
import com.ag.sampleadsfirstflow.service.overlay.common.accessibilityOverlayParams
import com.ag.sampleadsfirstflow.service.overlay.common.addViewSafely
import com.ag.sampleadsfirstflow.service.overlay.common.removeViewSafely
import com.ag.sampleadsfirstflow.service.overlay.common.statusBarHeightPx
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Cửa sổ trong suốt phủ đúng vùng status bar
 * (chỉ khi bật cả Emoji battery và Gestures) bắt tap / tap & hold bằng [GestureDetector], vuốt nhận lúc ACTION_UP qua
 * [StatusBarGestureClassifier]; action đã gán chạy bằng performGlobalAction.
 */
class StatusBarGestureController(
    private val service: AccessibilityService,
    private val settingsRepository: EmojiBatterySettingsRepository,
) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val minSwipeDistancePx = MIN_SWIPE_DISTANCE_DP * service.resources.displayMetrics.density
    private var scope: CoroutineScope? = null
    private var view: View? = null
    private var downX = 0f
    private var downY = 0f
    private var longPressFired = false

    private val detector = GestureDetector(
        service,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                onGesture(StatusBarGesture.SINGLE_TAP)
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                longPressFired = true
                onGesture(StatusBarGesture.TAP_AND_HOLD)
            }
        },
    )

    fun start() {
        if (scope != null) return
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { newScope ->
            settingsRepository.settings.onEach(::render).launchIn(newScope)
        }
    }

    fun stop() {
        scope?.cancel()
        scope = null
        hide()
    }

    /** Xoay màn / đổi display size: gắn lại để tính lại chiều cao status bar. */
    fun refresh() {
        if (view == null) return
        hide()
        show()
    }

    private fun render(settings: EmojiBatterySettings) {
        if (settings.emojiBatteryEnabled && settings.gesturesEnabled) show() else hide()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun show() {
        if (view != null) return
        val overlay = View(service).apply { setOnTouchListener { _, event -> onTouch(event) } }
        val params = accessibilityOverlayParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            statusBarHeightPx(service),
            Gravity.TOP,
            touchable = true,
        ).apply {
            // Bỏ inset để phủ đúng vùng status bar.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
        }
        if (windowManager.addViewSafely(overlay, params, TAG, "cử chỉ")) view = overlay
    }

    private fun hide() {
        val overlay = view ?: return
        windowManager.removeViewSafely(overlay, TAG, "cử chỉ")
        view = null
    }

    /** Mỗi lần chạm ra tối đa một cử chỉ: đã long press thì bỏ qua vuốt; vuốt vượt slop nên detector không bắn tap. */
    private fun onTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                longPressFired = false
            }
            MotionEvent.ACTION_UP -> if (!longPressFired) {
                StatusBarGestureClassifier.classify(event.x - downX, event.y - downY, minSwipeDistancePx)?.let(::onGesture)
            }
        }
        return detector.onTouchEvent(event)
    }

    private fun onGesture(gesture: StatusBarGesture) {
        val settings = settingsRepository.settings.value
        val action = settings.gestureAction(gesture)
        if (action == GestureAction.NONE) return
        // Rung nhẹ trên overlay (không cần quyền VIBRATE).
        if (settings.gestureHapticEnabled) view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        perform(action)
    }

    private fun perform(action: GestureAction): Boolean = when (action) {
        GestureAction.NONE -> false
        GestureAction.OPEN_APP -> openApp()
        GestureAction.BACK -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        GestureAction.HOME -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        GestureAction.RECENT_APPS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
        GestureAction.NOTIFICATIONS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        GestureAction.CONTROL_CENTER -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        GestureAction.POWER_MENU -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
        GestureAction.LOCK_SCREEN ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        GestureAction.SCREENSHOT ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
    }

    private fun openApp(): Boolean {
        val intent = service.packageManager.getLaunchIntentForPackage(service.packageName) ?: return false
        service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    private companion object {
        const val MIN_SWIPE_DISTANCE_DP = 24
        const val TAG = "StatusBarGesture"
    }
}
