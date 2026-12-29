package com.ag.sampleadsfirstflow.service.overlay

import android.accessibilityservice.AccessibilityService
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.view.View
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.model.StyleItem
import com.ag.sampleadsfirstflow.utils.image.showStyle
import com.airbnb.lottie.LottieAnimationView
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.StickerScreenRect
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepository
import com.ag.sampleadsfirstflow.data.repository.StickerEditingState
import com.ag.sampleadsfirstflow.service.overlay.common.accessibilityOverlayParams
import com.ag.sampleadsfirstflow.service.overlay.common.addViewSafely
import com.ag.sampleadsfirstflow.service.overlay.common.removeViewSafely
import com.ag.sampleadsfirstflow.service.overlay.common.screenSizePx
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Vẽ sticker đã Save (màn Stickers) lên một cửa sổ accessibility phủ toàn màn, không nhận chạm.
 * Chỉ vẽ khi Emoji battery bật, sticker có toạ độ màn hình và kích thước màn hiện tại khớp lúc Save. Màn Stickers đang mở thì
 * tạm ẩn (xem [StickerEditingState]) để chỉ còn sticker trong vùng xem trước. Cửa sổ chỉ tồn tại khi có sticker cần vẽ.
 * Mỗi sticker là một LottieAnimationView chạy lặp.
 */
class StickerOverlayController(
    private val service: AccessibilityService,
    private val settingsRepository: EmojiBatterySettingsRepository,
    private val stickerEditing: StickerEditingState,
    private val catalog: EmojiBatteryCatalog,
) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var scope: CoroutineScope? = null
    private var root: FrameLayout? = null
    private var config: EmojiBatterySettings = settingsRepository.settings.value
    private val location = IntArray(2)
    /** Danh sách sticker đang vẽ: cấu hình đổi mà không đụng sticker thì không dựng lại view. */
    private var rendered: List<Pair<StyleItem, StickerScreenRect>>? = null

    fun start() {
        if (scope != null) return
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { newScope ->
            combine(settingsRepository.settings, stickerEditing.active, catalog.data) { settings, editing, _ ->
                if (editing) settings.copy(stickers = emptyList()) else settings
            }
                .onEach { config = it; render() }
                .launchIn(newScope)
        }
    }

    fun stop() {
        scope?.cancel()
        scope = null
        removeView()
    }

    /** Xoay màn / đổi display size: lọc lại theo kích thước màn mới. */
    fun refresh() {
        if (scope == null) return
        rendered = null // gốc cửa sổ có thể đổi theo hướng màn → dựng lại.
        render()
    }

    private fun render() {
        val screen = windowManager.screenSizePx()
        val visible = if (!config.emojiBatteryEnabled) emptyList() else config.stickers.mapNotNull { placement ->
            val rect = placement.screen?.takeIf { it.screenWidth == screen.width && it.screenHeight == screen.height } ?: return@mapNotNull null
            val item = catalog.current.sticker(placement.id) ?: return@mapNotNull null
            item to rect
        }
        if (visible.isEmpty()) {
            removeView()
            return
        }
        // Dựng lại view mỗi lần settings đổi làm sticker nháy (ảnh mới hiện ở (0, 0) 1 frame trước khi post dời về chỗ).
        if (visible == rendered && root != null) return
        val view = root ?: addView() ?: return
        rendered = visible
        view.removeAllViews()
        visible.forEach { (item, rect) ->
            view.addView(
                LottieAnimationView(service).apply {
                    showStyle(item)
                    setTag(R.id.sticker_screen_rect, rect)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    // Đặt ngay theo gốc cửa sổ đã đo lần trước; post bên dưới chỉ chỉnh lại nếu gốc đổi.
                    translationX = (rect.left - location[0]).toFloat()
                    translationY = (rect.top - location[1]).toFloat()
                },
                FrameLayout.LayoutParams(rect.size, rect.size),
            )
        }
        view.post(::placeChildren)
    }

    /** Gốc cửa sổ có thể lệch khỏi (0, 0) (tai thỏ / ROM): trừ vị trí thật của gốc để ảnh nằm đúng toạ độ màn hình đã lưu. */
    private fun placeChildren() {
        val view = root ?: return
        view.getLocationOnScreen(location)
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i)
            val rect = child.getTag(R.id.sticker_screen_rect) as? StickerScreenRect ?: continue
            child.translationX = (rect.left - location[0]).toFloat()
            child.translationY = (rect.top - location[1]).toFloat()
        }
    }

    private fun addView(): FrameLayout? {
        val view = FrameLayout(service).apply { importantForAccessibility = FrameLayout.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
        val lp = accessibilityOverlayParams(
            width = ViewGroup.LayoutParams.MATCH_PARENT,
            height = ViewGroup.LayoutParams.MATCH_PARENT,
            gravity = Gravity.TOP or Gravity.START,
            touchable = false,
        )
        if (!windowManager.addViewSafely(view, lp, TAG, "sticker")) return null
        root = view
        return view
    }

    private fun removeView() {
        val view = root ?: return
        root = null
        rendered = null
        windowManager.removeViewSafely(view, TAG, "sticker")
    }

    private companion object {
        const val TAG = "StickerOverlay"
    }
}
