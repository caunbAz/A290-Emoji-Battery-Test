package com.ag.sampleadsfirstflow.service.statusbar

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextPaint
import android.text.format.DateFormat
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.ImageViewCompat
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.data.catalog.EmojiBatteryCatalog
import com.ag.sampleadsfirstflow.data.model.CustomIconType
import com.ag.sampleadsfirstflow.data.model.DateTemplate
import com.ag.sampleadsfirstflow.data.model.EmojiBatterySettings
import com.ag.sampleadsfirstflow.data.model.displayedBatteryPercent
import com.ag.sampleadsfirstflow.data.model.SettingLimits
import com.ag.sampleadsfirstflow.data.repository.EmojiBatterySettingsRepository
import com.ag.sampleadsfirstflow.databinding.OverlayStatusBarBinding
import com.ag.sampleadsfirstflow.service.overlay.NotchPlacement
import com.ag.sampleadsfirstflow.service.overlay.StatusBarAnchor
import com.ag.sampleadsfirstflow.service.overlay.common.ScreenStateObserver
import com.ag.sampleadsfirstflow.service.overlay.common.accessibilityOverlayParams
import com.ag.sampleadsfirstflow.service.overlay.common.addViewSafely
import com.ag.sampleadsfirstflow.service.overlay.common.dpToPx
import com.ag.sampleadsfirstflow.service.overlay.common.removeViewSafely
import com.ag.sampleadsfirstflow.service.overlay.common.screenWidthPx
import com.ag.sampleadsfirstflow.service.overlay.common.statusBarHeightPx
import com.ag.sampleadsfirstflow.service.overlay.common.updateViewLayoutSafely
import com.ag.sampleadsfirstflow.utils.image.TrimmedIcons
import com.ag.sampleadsfirstflow.utils.image.clearStyle
import com.ag.sampleadsfirstflow.utils.image.loadAsset
import com.ag.sampleadsfirstflow.utils.image.opaqueBounds
import com.ag.sampleadsfirstflow.utils.image.showStyle
import java.util.Calendar
import java.util.Date
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Vẽ status bar giả phủ lên status bar thật bằng một cửa sổ `TYPE_ACCESSIBILITY_OVERLAY` của [service],
 * cao bằng status bar hệ thống (hoặc cao hơn nếu slider chiều cao lớn hơn), không nhận chạm.
 * Chỉ hiện khi đã [start] và Emoji battery đang bật. Cấu hình = [EmojiBatterySettings] đã lưu;
 * giờ, pin, wifi, máy bay, chuông, sạc là dữ liệu thật.
 * Receiver / network callback chỉ đăng ký khi overlay đang hiện và màn hình sáng. Mọi hàm gọi trên main thread.
 *
 * Màu: giờ / icon hệ thống / chữ dùng màu nội dung của theme (sáng / tối theo isLightContent), ghi đè bởi contentColorIndex;
 * % pin ghi đè thêm bởi percentColorIndex; từng icon tuỳ chỉnh ghi đè bởi màu riêng khi đã chọn (xem [iconColorOverride]).
 */
class StatusBarOverlayController(
    private val service: AccessibilityService,
    private val settingsRepository: EmojiBatterySettingsRepository,
    private val catalog: EmojiBatteryCatalog,
) {

    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val connectivityManager = service.getSystemService(ConnectivityManager::class.java)
    private val audioManager = service.getSystemService(AudioManager::class.java)
    private val screenState = ScreenStateObserver(service)
    private val iconColors = service.resources.getIntArray(R.array.icon_colors)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null

    private var binding: OverlayStatusBarBinding? = null
    private var params: WindowManager.LayoutParams? = null
    private var started = false
    private var shown = false
    // Cấu hình của lần update gần nhất.
    private var config: EmojiBatterySettings = settingsRepository.settings.value

    private var sourcesRegistered = false
    private var wifiConnected = false
    private var cellularConnected = false
    private var airplaneOn = false
    private var hotspotOn = false
    private var isCharging = false
    private var realBatteryPercent: Int? = null

    // Gốc toạ độ cửa sổ có thể lệch khỏi y=0 trên máy tai thỏ / HyperOS: đo vị trí thật sau layout rồi bù lp.y.
    private var offsetY = 0
    private var correctionAttempts = 0
    private var verifyPending = false
    private val location = IntArray(2)
    private val measurePaint = TextPaint()
    // Icon một màu đã cắt viền trong suốt.
    private val icons = TrimmedIcons(service)
    // Phần nhìn thấy (tỉ lệ theo bề rộng khung) của ảnh pin / emoji theo URL, đo khi tải xong, xem [applyEmojiBatteryInsets].
    private val visibleSpans = HashMap<String, ClosedFloatingPointRange<Float>>()
    // Hộp bề rộng (px) của từng ô, tính lại ở mỗi lần update / refresh, xem [updateSlotCaps].
    private var slotCaps: Map<StatusBarSlot, Float> = emptyMap()
    // Tỉ lệ rộng / cao của các phần tử có bề rộng theo nội dung, đo lại ở apply* tương ứng.
    private var percentAspect = 0f
    private var dataTypeAspect = 0f
    private var dateAspect = 0f

    // Không kiểm isLaidOut: View.layout() chỉ bật cờ laid-out SAU khi gọi listener.
    private val layoutListener = View.OnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
        if (v === binding?.root) scheduleVerify()
    }

    private val sourcesReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> updateBattery(intent)
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> updateAirplane()
                AudioManager.RINGER_MODE_CHANGED_ACTION -> updateRinger()
                ACTION_HOTSPOT_STATE_CHANGED -> onHotspotChanged(intent)
                else -> updateTime()
            }
        }
    }

    // Callback chạy trên thread của ConnectivityManager: chuyển về main thread trước khi đụng view.
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) =
            postNetwork(isTransport(network, NetworkCapabilities.TRANSPORT_WIFI), isTransport(network, NetworkCapabilities.TRANSPORT_CELLULAR))

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = postNetwork(
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
        )

        override fun onLost(network: Network) = postNetwork(false, false)
    }

    fun start() {
        if (started) return
        started = true
        screenState.start { screenOn ->
            if (screenOn) registerSources() else unregisterSources()
        }
        // StateFlow phát ngay giá trị hiện tại khi collect → lần update đầu tiên chạy ở đây.
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { newScope ->
            combine(settingsRepository.settings, catalog.data) { settings, _ -> settings }
                .onEach { update(it) }
                .launchIn(newScope)
        }
    }

    fun stop() {
        if (!started) return
        started = false
        scope?.cancel()
        scope = null
        screenState.stop()
        removeView()
    }

    /** Đọc lại chiều cao status bar / kích thước màn (đổi cấu hình / xoay màn) rồi cập nhật layout. */
    fun refresh() {
        if (!started) return
        val current = binding ?: return
        val lp = params ?: return
        if (shown) applyLayout(current)
        lp.height = barHeightPx()
        correctionAttempts = 0
        if (!windowManager.updateViewLayoutSafely(current.root, lp, TAG, "status bar")) return
        // Chiều cao không đổi thì layout listener không chạy: tự kiểm lại vị trí.
        scheduleVerify()
    }

    /** Gộp các lần kiểm vị trí thành một lần chạy sau layout. */
    private fun scheduleVerify() {
        val root = binding?.root ?: return
        if (verifyPending) return
        verifyPending = true
        root.post {
            // Runnable của view đã gỡ không được xoá cờ của view mới.
            if (root === binding?.root) {
                verifyPending = false
                verifyPosition()
            }
        }
    }

    /** So y thật của cửa sổ với 0 (quyết định ở [StatusBarAnchor.correctionStep]); quá [MAX_CORRECTIONS] lần thì giữ độ lệch cũ. */
    private fun verifyPosition() {
        val root = binding?.root ?: return
        val lp = params ?: return
        if (!root.isVisible) return
        root.getLocationOnScreen(location)
        val step = StatusBarAnchor.correctionStep(0, lp.y, location[1], offsetY, correctionAttempts, MAX_CORRECTIONS)
        if (step.done) offsetY = step.offset
        if (lp.y != step.requested) {
            lp.y = step.requested
            if (!windowManager.updateViewLayoutSafely(root, lp, TAG, "status bar")) return
        }
        if (!step.done) {
            correctionAttempts++
            scheduleVerify()
        }
    }

    /**
     * Cửa sổ được thêm một lần và giữ tới [stop] (để luôn là cửa sổ accessibility nằm dưới cùng, sticker vẽ đè lên);
     * bật/tắt Emoji battery chỉ đổi visibility và đăng ký / huỷ nguồn dữ liệu.
     */
    private fun update(newConfig: EmojiBatterySettings) {
        if (!started) return
        config = newConfig
        val current = binding ?: addView() ?: return
        shown = newConfig.emojiBatteryEnabled
        current.root.isVisible = shown
        if (!shown) {
            unregisterSources()
            StatusBarSlotLimits.publish(null)
            return
        }
        applyTheme(current)
        applyMargins(current)
        applyLayout(current)
        renderBatteryText()
        updateBarHeight(current)
        if (screenState.isScreenOn) registerSources()
    }

    /** Phần phụ thuộc kích thước màn / bar: gọi ở cả update lẫn refresh. Thứ tự giữ (cap ô trước, khoảng cách sạc sau cùng). */
    private fun applyLayout(target: OverlayStatusBarBinding) {
        applyNotch(target)
        applyGroupWidths(target)
        applyTime(target)
        measureText(target)
        updateSlotCaps(target)
        applySystemIcons(target)
        applyDataType(target)
        applyCharge(target)
        applyBatteryPercent(target)
        applyEmojiBattery(target)
        applyEmotion(target)
        applyDate(target)
        applyAnimationSlot(target)
        publishSlotLimits()
    }

    /**
     * Mỗi phần tử nằm trong một ô ([StatusBarSlot]) có hộp bề rộng riêng chia theo bề rộng mặc định của phần tử từ bề rộng còn lại của hàng.
     * Không có tai thỏ / đục lỗ thật: một budget chung; có: mỗi nửa một budget (bề rộng nhóm do [applyGroupWidths] đặt).
     * Gọi sau [applyMargins] và [applyGroupWidths].
     */
    private fun updateSlotCaps(target: OverlayStatusBarBinding) {
        val gapPx = service.resources.getDimensionPixelSize(R.dimen.status_bar_item_gap)
        val widestTime = if (DateFormat.is24HourFormat(service)) formatStatusBarTime(23, 59, true) else formatStatusBarTime(12, 59, false)
        val timePx = if (isDateTimeVisible()) target.tvTime.paint.measureText(widestTime).toInt() else 0
        val startSlots = StatusBarSlot.START.filter { it != StatusBarSlot.DATE || isDateVisible() }
        val endSlots = StatusBarSlot.END.filter { it != StatusBarSlot.HOTSPOT || isHotspotVisible() }
        val startWidth = target.groupStart.layoutParams.width
        val endWidth = target.groupEnd.layoutParams.width
        slotCaps = if (startWidth >= 0 && endWidth >= 0) {
            slotCapsPx(startWidth - timePx - gapPx * startSlots.size, startSlots) +
                slotCapsPx(endWidth - gapPx * endSlots.size, endSlots)
        } else {
            val row = target.layoutContent
            val slots = startSlots + endSlots
            slotCapsPx(windowManager.screenWidthPx() - row.paddingLeft - row.paddingRight - timePx - gapPx * slots.size, slots)
        }
    }

    /** Chiều cao tối đa (px) của [key] trong ô của nó: không vượt chiều cao bar (chữ trừ 1px vì TextView làm tròn font metrics) và vừa hộp bề rộng. */
    private fun maxHeightPx(key: SlotKey): Float {
        val bar = barHeightPx().toFloat()
        val cap = slotCaps[key.slot] ?: 0f
        return when (key) {
            SlotKey.PERCENT -> slotMaxHeightPx(bar - 1f, cap, percentAspect)
            SlotKey.DATA -> slotMaxHeightPx(bar - 1f, cap, dataTypeAspect)
            SlotKey.CHARGE -> slotMaxHeightPx(bar, cap, icons.aspect(chargeIcon()))
            SlotKey.DATE -> slotMaxHeightPx(bar - 1f, cap, dateAspect)
            else -> slotMaxHeightPx(bar, cap, 1f)
        }
    }

    /** Công bố cỡ tối đa (dp, làm tròn xuống) của mọi phần tử cho slider ở các màn cài đặt, xem [StatusBarSlotLimits]. */
    private fun publishSlotLimits() {
        val density = service.resources.displayMetrics.density
        StatusBarSlotLimits.publish(SlotKey.entries.filter { it.slot in slotCaps }.associateWith { floor(maxHeightPx(it) / density).toInt() })
    }

    /** Cạnh (px) của phần tử vuông [key]: cỡ slider [valueDp] nhưng không vượt [maxHeightPx]. */
    private fun squareSidePx(valueDp: Int, key: SlotKey): Int = cappedSidePx(service.dpToPx(valueDp).toFloat(), key)

    private fun cappedSidePx(valuePx: Float, key: SlotKey): Int = slotSizePx(valuePx, maxHeightPx(key)).roundToInt()

    /** Tỉ lệ rộng / cao của chuỗi [text] với font của [view]; font lỗi trả 0. */
    private fun textAspect(view: TextView, text: String): Float {
        measurePaint.set(view.paint)
        measurePaint.textSize = MEASURE_TEXT_SIZE_PX
        val lineHeight = measurePaint.fontSpacing
        return if (lineHeight > 0f) measurePaint.measureText(text) / lineHeight else 0f
    }

    private fun textSizePx(view: TextView, valueDp: Int, key: SlotKey): Float = textSizePx(view, valueDp, maxHeightPx(key))

    /** Cỡ chữ (px) của [view] sao cho line height = cỡ slider [valueDp] nhưng không vượt [limitPx]. */
    private fun textSizePx(view: TextView, valueDp: Int, limitPx: Float): Float {
        measurePaint.set(view.paint)
        measurePaint.textSize = MEASURE_TEXT_SIZE_PX
        val lineHeight = measurePaint.fontSpacing
        if (lineHeight <= 0f) return 0f
        return slotSizePx(service.dpToPx(valueDp).toFloat(), limitPx) * MEASURE_TEXT_SIZE_PX / lineHeight
    }

    private fun setSquareSize(view: View, sizePx: Int) = setSize(view, sizePx, sizePx)

    private fun setSize(view: View, widthPx: Int, heightPx: Int) {
        val lp = view.layoutParams
        if (lp.width == widthPx && lp.height == heightPx) return
        lp.width = widthPx
        lp.height = heightPx
        view.layoutParams = lp
    }

    private fun isDateTimeVisible(): Boolean = config.customIcon(CustomIconType.DATE_TIME).visible

    private fun isDateVisible(): Boolean = isDateTimeVisible() && config.showDate

    private fun isHotspotVisible(): Boolean = hotspotOn && config.customIcon(CustomIconType.HOTSPOT).visible

    @DrawableRes
    private fun chargeIcon(): Int = EmojiBatteryCatalog.charges.getOrElse(config.chargeIndex) { EmojiBatteryCatalog.charges.first() }

    /** Màu ARGB của index trong bảng màu icon; ngoài bảng → null. */
    @ColorInt
    private fun paletteColor(index: Int?): Int? = index?.let { iconColors.getOrNull(it) }

    /**
     * Màu riêng của icon tuỳ chỉnh [type]: repository luôn điền entry mặc định (màu index 0) nên chỉ coi là "đã chỉnh"
     * khi đã chọn; null = giữ màu nội dung (theme / contentColor).
     */
    @ColorInt
    private fun iconColorOverride(type: CustomIconType): Int? =
        paletteColor(config.customIcon(type).colorIndex)

    /** Màu nội dung: contentColorIndex nếu có, không thì sáng / tối theo theme. */
    @ColorInt
    private fun contentColor(): Int = iconColors[config.contentColorIndex ?: catalog.current.defaultColorIndex(config.themeId)]

    /** Nền theme + màu nội dung cho giờ, % pin, chữ loại mạng và các icon (màu riêng ghi đè sau ở apply* tương ứng). */
    private fun applyTheme(target: OverlayStatusBarBinding) {
        target.ivBackground.loadAsset(catalog.current.theme(config.themeId)?.url)
        val color = contentColor()
        val tint = ColorStateList.valueOf(color)
        target.tvTime.setTextColor(color)
        target.tvBattery.setTextColor(color)
        target.tvDataType.setTextColor(color)
        listOf(target.ivRinger, target.ivHotspot, target.ivAirplane, target.ivCellular, target.ivWifi, target.ivCharge).forEach {
            ImageViewCompat.setImageTintList(it, tint)
        }
    }

    /** Lề trái / phải vật lý (dp) của hàng nội dung; giữ nguyên padding dọc. */
    private fun applyMargins(target: OverlayStatusBarBinding) {
        val row = target.layoutContent
        row.setPadding(service.dpToPx(config.marginLeftDp), row.paddingTop, service.dpToPx(config.marginRightDp), row.paddingBottom)
    }

    /**
     * Chia chỗ hai nhóm đầu / cuối dòng: có tai thỏ / đục lỗ thật vắt qua giữa cạnh trên thì mỗi nhóm dùng tới giữa màn, không thì wrap_content.
     * Notch app (màn Notch) cố ý không tham gia: cỡ các phần tử phải giữ nguyên khi đổi kiểu notch. Gọi sau [applyMargins].
     */
    private fun applyGroupWidths(target: OverlayStatusBarBinding) {
        val screenWidth = windowManager.screenWidthPx()
        val row = target.layoutContent
        val widths = centerCutoutTop(screenWidth)?.let {
            NotchPlacement.sideWidths(screenWidth, row.paddingLeft, row.paddingRight)
        }
        val isRtl = service.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        setGroupWidth(target.groupStart, widths?.let { if (isRtl) it.right else it.left })
        setGroupWidth(target.groupEnd, widths?.let { if (isRtl) it.left else it.right })
    }

    /**
     * Vẽ notch app chọn ở màn Notch: vector 240x42dp căn giữa, dính cạnh trên, thu nhỏ giữ tỉ lệ khi bar thấp hơn; nằm dưới hàng nội dung.
     * None / màn ngang thì ẩn.
     */
    private fun applyNotch(target: OverlayStatusBarBinding) {
        val view = target.ivNotch
        val res = EmojiBatteryCatalog.notch(config.notchStyleId)
            ?.takeIf { config.notchVisible && service.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT }
        view.isVisible = res != null
        if (res == null) return
        view.setImageResource(res)
        val drawable = view.drawable
        val height = minOf(drawable.intrinsicHeight, barHeightPx())
        setSize(view, drawable.intrinsicWidth * height / drawable.intrinsicHeight, height)
    }

    /** Tai thỏ / đục lỗ thật ở cạnh trên, chỉ khi nằm vắt qua giữa màn; API < 30 không đọc được. */
    private fun centerCutoutTop(screenWidthPx: Int): Rect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val rect = windowManager.currentWindowMetrics.windowInsets.displayCutout?.boundingRectTop ?: return null
        val center = screenWidthPx / 2
        return rect.takeIf { !it.isEmpty && it.left < center && it.right > center }
    }

    /** [widthPx] null = wrap_content. */
    private fun setGroupWidth(group: View, widthPx: Int?) {
        val lp = group.layoutParams
        val width = widthPx ?: ViewGroup.LayoutParams.WRAP_CONTENT
        if (lp.width == width) return
        lp.width = width
        group.layoutParams = lp
    }

    /** Cỡ + màu riêng của các icon hệ thống theo màn chỉnh tương ứng (cỡ luôn áp, chặn bởi bar và hộp của ô). Ẩn / hiện theo trạng thái thật và switch của từng icon. */
    private fun applySystemIcons(target: OverlayStatusBarBinding) {
        listOf(
            Triple(target.ivHotspot, CustomIconType.HOTSPOT, SlotKey.HOTSPOT),
            Triple(target.ivAirplane, CustomIconType.AIRPLANE, SlotKey.AIRPLANE),
            Triple(target.ivRinger, CustomIconType.RINGER, SlotKey.RINGER),
            Triple(target.ivCellular, CustomIconType.SIGNAL, SlotKey.SIGNAL),
            Triple(target.ivWifi, CustomIconType.WIFI, SlotKey.WIFI),
        ).forEach { (view, type, slotKey) ->
            setSquareSize(view, squareSidePx(config.customIcon(type).sizeDp, slotKey))
            iconColorOverride(type)?.let { ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(it)) }
        }
        updateWifi()
        updateAirplane()
        updateRinger()
        target.ivHotspot.isVisible = isHotspotVisible()
    }

    /** Chữ loại mạng đã chọn, cao theo slider (chặn bởi bar và hộp của ô). Ẩn / hiện ở [updateDataType]. */
    private fun applyDataType(target: OverlayStatusBarBinding) {
        val view = target.tvDataType
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx(view, config.customIcon(CustomIconType.DATA).sizeDp, SlotKey.DATA))
        iconColorOverride(CustomIconType.DATA)?.let(view::setTextColor)
        updateDataType()
    }

    /** Icon sạc đã chọn, cao theo slider, màu riêng nếu có. Ẩn / hiện ở [updateChargeVisibility]. */
    private fun applyCharge(target: OverlayStatusBarBinding) {
        applyTrimmedIcon(target.ivCharge, chargeIcon(), CustomIconType.CHARGE, SlotKey.CHARGE)
        updateChargeVisibility()
    }

    private fun applyTrimmedIcon(view: ImageView, @DrawableRes res: Int, type: CustomIconType, key: SlotKey) {
        view.setImageDrawable(icons.get(res))
        val height = squareSidePx(config.customIcon(type).sizeDp, key)
        setSize(view, (height * icons.aspect(res)).roundToInt(), height)
        iconColorOverride(type)?.let { ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(it)) }
    }

    /** Cỡ chữ (line height theo slider) + màu % pin; percentColorIndex ưu tiên hơn màu nội dung. Gọi sau [applyTheme]. */
    private fun applyBatteryPercent(target: OverlayStatusBarBinding) {
        target.tvBattery.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx(target.tvBattery, config.percentSizeDp, SlotKey.PERCENT))
        paletteColor(config.percentColorIndex)?.let(target.tvBattery::setTextColor)
    }

    /**
     * Emoji battery 2 lớp (pin dưới, emoji trên), hai ảnh cùng khung vuông 68x68 của Figma nên chỉ cần chồng khít lên nhau.
     * Cạnh khung theo slider (chặn bởi bar và hộp của ô).
     */
    private fun applyEmojiBattery(target: OverlayStatusBarBinding) {
        val batteryUrl = catalog.current.battery(config.batteryId)?.url
        val emojiUrl = catalog.current.emoji(config.emojiId)?.url
        target.ivEmojiBatteryBattery.loadAsset(batteryUrl) { onEmojiBatteryLayerReady(batteryUrl, it) }
        target.ivEmojiBatteryEmoji.loadAsset(emojiUrl) { onEmojiBatteryLayerReady(emojiUrl, it) }
        val sidePx = squareSidePx(config.emojiBatterySizeDp, SlotKey.EMOJI_BATTERY)
        target.layoutEmojiBattery.isVisible = batteryUrl != null || emojiUrl != null
        setSquareSize(target.layoutEmojiBattery, sidePx)
        applyEmojiBatteryInsets(target, sidePx, listOfNotNull(batteryUrl, emojiUrl))
    }

    private fun onEmojiBatteryLayerReady(url: String?, bitmap: Bitmap) {
        if (url == null || visibleSpans.containsKey(url)) return
        val bounds = bitmap.opaqueBounds()
        visibleSpans[url] = bounds.left.toFloat() / bitmap.width..bounds.right.toFloat() / bitmap.width
        binding?.let(::applyEmojiBattery)
    }

    /** Khung pin có viền trong suốt: margin âm bù lại để khoảng cách nhìn thấy với % pin / icon sạc bằng icon gap. */
    private fun applyEmojiBatteryInsets(target: OverlayStatusBarBinding, sidePx: Int, urls: List<String>) {
        val spans = urls.mapNotNull(visibleSpans::get)
        val left = ((spans.minOfOrNull { it.start } ?: 0f) * sidePx).toInt()
        val right = ((1f - (spans.maxOfOrNull { it.endInclusive } ?: 1f)) * sidePx).toInt()
        val isRtl = service.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val start = service.resources.getDimensionPixelSize(R.dimen.status_bar_item_gap) - if (isRtl) right else left
        val end = -if (isRtl) left else right
        val lp = target.layoutEmojiBattery.layoutParams as ViewGroup.MarginLayoutParams
        if (lp.marginStart == start && lp.marginEnd == end) return
        lp.marginStart = start
        lp.marginEnd = end
        target.layoutEmojiBattery.layoutParams = lp
    }

    /** Emoji cảm xúc nằm trước ô animation, hiện khi "Show emotion" bật. Cỡ theo slider (chặn bởi bar và hộp của ô). */
    private fun applyEmotion(target: OverlayStatusBarBinding) {
        val view = target.ivEmotion
        val url = catalog.current.emotion(config.emotionStyleId)?.url
        view.isVisible = config.showEmotion && url != null
        if (!view.isVisible) return
        view.loadAsset(url, trim = true)
        setSquareSize(view, squareSidePx(config.customIcon(CustomIconType.EMOTION).sizeDp, SlotKey.EMOTION))
    }

    /**
     * Animation sau giờ / emotion: Lottie của style đã chọn khi "Enable animation" bật, cạnh = slider (chặn bởi bar và hộp của ô).
     */
    private fun applyAnimationSlot(target: OverlayStatusBarBinding) {
        val style = catalog.current.animation(config.animationStyleId)?.takeIf { config.animationEnabled }
        target.ivAnimation.isVisible = style != null
        if (style == null) {
            target.ivAnimation.clearStyle()
            return
        }
        target.ivAnimation.showStyle(style)
        setSquareSize(target.ivAnimation, squareSidePx(config.animationSizeDp, SlotKey.ANIMATION))
    }

    /** Giờ: cỡ và màu theo màn Date & time, chặn bởi chiều cao bar và 1/[TIME_WIDTH_DIVISOR] bề rộng màn. Gọi trước [updateSlotCaps]. */
    private fun applyTime(target: OverlayStatusBarBinding) {
        val view = target.tvTime
        view.isVisible = isDateTimeVisible()
        iconColorOverride(CustomIconType.DATE_TIME)?.let(view::setTextColor)
        val limit = slotMaxHeightPx(barHeightPx() - 1f, windowManager.screenWidthPx() / TIME_WIDTH_DIVISOR.toFloat(), textAspect(view, WIDEST_TIME_TEXT))
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx(view, config.customIcon(CustomIconType.DATE_TIME).sizeDp, limit))
    }

    /** Tỉ lệ của các chữ có bề rộng theo nội dung. Gọi trước [updateSlotCaps] và các apply* của chúng. */
    private fun measureText(target: OverlayStatusBarBinding) {
        // Đo theo chuỗi dài nhất để cỡ chữ không nhảy khi % đổi.
        val widest = if (config.trollEnabled && config.trollPercent != null) MAX_TROLL_PERCENT_TEXT else MAX_PERCENT_TEXT
        percentAspect = textAspect(target.tvBattery, widest)
        target.tvDataType.text = EmojiBatteryCatalog.dataTypes.getOrElse(config.dataTypeIndex) { EmojiBatteryCatalog.dataTypes.first() }
        dataTypeAspect = textAspect(target.tvDataType, target.tvDataType.text.toString())
        target.tvDate.text = dateText()
        dateAspect = textAspect(target.tvDate, target.tvDate.text.toString())
    }

    private fun dateText(): String = DateTemplate.of(config.dateTemplateIndex).format(Date())

    /** Ngày nằm sau giờ, hiện khi "Show date" bật; chiều cao = slider (chặn bởi bar và hộp của ô). */
    private fun applyDate(target: OverlayStatusBarBinding) {
        val view = target.tvDate
        view.isVisible = isDateVisible()
        if (!view.isVisible) return
        view.setTextColor(iconColorOverride(CustomIconType.DATE_TIME) ?: contentColor())
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx(view, config.customIcon(CustomIconType.DATE_TIME).sizeDp, SlotKey.DATE))
    }

    /** Chiều cao cửa sổ = max(status bar thật, slider chiều cao). */
    private fun barHeightPx(): Int = maxOf(statusBarHeightPx(service), service.dpToPx(config.barHeightDp))

    /** Đổi chiều cao cửa sổ khi slider chiều cao đổi; root đổi khung nên layout listener tự kiểm lại vị trí. */
    private fun updateBarHeight(target: OverlayStatusBarBinding) {
        val lp = params ?: return
        val height = barHeightPx()
        if (lp.height == height) return
        lp.height = height
        windowManager.updateViewLayoutSafely(target.root, lp, TAG, "status bar")
    }

    private fun addView(): OverlayStatusBarBinding? {
        val newBinding = OverlayStatusBarBinding.inflate(LayoutInflater.from(service), null, false)
        val lp = accessibilityOverlayParams(
            width = ViewGroup.LayoutParams.MATCH_PARENT,
            height = barHeightPx(),
            gravity = Gravity.TOP or Gravity.START,
            touchable = false,
        ).apply { y = StatusBarAnchor.requestedPosition(0, offsetY) }
        correctionAttempts = 0
        newBinding.root.addOnLayoutChangeListener(layoutListener)
        if (!windowManager.addViewSafely(newBinding.root, lp, TAG, "status bar")) {
            newBinding.root.removeOnLayoutChangeListener(layoutListener)
            return null
        }
        binding = newBinding
        params = lp
        return newBinding
    }

    private fun removeView() {
        unregisterSources()
        val current = binding ?: return
        binding = null
        params = null
        shown = false
        verifyPending = false
        current.root.removeOnLayoutChangeListener(layoutListener)
        StatusBarSlotLimits.publish(null)
        windowManager.removeViewSafely(current.root, TAG, "status bar")
    }

    /** Đăng ký nguồn dữ liệu thật (chỉ khi overlay đang hiện) và đọc lại toàn bộ giá trị. */
    private fun registerSources() {
        if (sourcesRegistered || !shown) return
        sourcesRegistered = true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(ACTION_HOTSPOT_STATE_CHANGED)
        }
        // ACTION_BATTERY_CHANGED là sticky: receiver nhận ngay giá trị pin hiện tại khi đăng ký.
        ContextCompat.registerReceiver(service, sourcesReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Không đăng ký được network callback", e)
        }
        wifiConnected = isTransport(connectivityManager.activeNetwork, NetworkCapabilities.TRANSPORT_WIFI)
        cellularConnected = isTransport(connectivityManager.activeNetwork, NetworkCapabilities.TRANSPORT_CELLULAR)
        updateTime()
        updateWifi()
        updateAirplane()
        updateRinger()
    }

    private fun unregisterSources() {
        if (!sourcesRegistered) return
        sourcesRegistered = false
        try {
            service.unregisterReceiver(sourcesReceiver)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Receiver chưa đăng ký", e)
        }
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Network callback chưa đăng ký", e)
        }
        mainHandler.removeCallbacksAndMessages(null)
    }

    private fun updateTime() {
        val now = Calendar.getInstance()
        binding?.tvTime?.text = formatStatusBarTime(
            now.get(Calendar.HOUR_OF_DAY),
            now.get(Calendar.MINUTE),
            DateFormat.is24HourFormat(service),
        )
        // Qua nửa đêm thì ngày đổi: các broadcast đổi giờ / múi giờ cũng đi qua đây.
        binding?.let { if (isDateVisible()) it.tvDate.text = dateText() }
    }

    private fun updateBattery(intent: Intent) {
        // Pin đầy mà vẫn cắm thì EXTRA_PLUGGED vẫn > 0 nên icon sạc vẫn hiện.
        isCharging = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) > 0
        updateChargeVisibility()
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return
        realBatteryPercent = level * 100 / scale
        renderBatteryText()
    }

    /** Ghi % pin lên bar: số giả khi Troll bật và đã Apply, ngược lại % thật. */
    private fun renderBatteryText() {
        val percent = displayedBatteryPercent(realBatteryPercent, config.trollEnabled, config.trollPercent) ?: return
        binding?.tvBattery?.text = service.getString(R.string.percent_format, percent)
    }

    private fun updateWifi() {
        binding?.ivWifi?.isVisible = wifiConnected && config.customIcon(CustomIconType.WIFI).visible
    }

    private fun updateAirplane() {
        airplaneOn = Settings.Global.getInt(service.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        binding?.ivAirplane?.isVisible = airplaneOn && config.customIcon(CustomIconType.AIRPLANE).visible
        binding?.ivCellular?.isVisible = !airplaneOn && config.customIcon(CustomIconType.SIGNAL).visible
        updateDataType()
    }

    /** Icon loại mạng chỉ hiện khi không bật máy bay và mạng mặc định là cellular (xem [isDataTypeVisible]). */
    private fun updateDataType() {
        binding?.tvDataType?.isVisible =
            isDataTypeVisible(airplaneOn, cellularConnected) && config.customIcon(CustomIconType.DATA).visible
    }

    /** Hotspot có ô riêng chỉ khi đang bật nên đổi trạng thái thì chia lại chỗ cho cả hàng. */
    private fun onHotspotChanged(intent: Intent) {
        val enabled = intent.getIntExtra(EXTRA_HOTSPOT_STATE, 0) == HOTSPOT_STATE_ENABLED
        if (enabled == hotspotOn) return
        hotspotOn = enabled
        binding?.let(::applyLayout)
    }

    private fun updateChargeVisibility() {
        binding?.ivCharge?.isVisible = isCharging && config.customIcon(CustomIconType.CHARGE).visible
    }

    private fun updateRinger() {
        val target = binding?.ivRinger ?: return
        val iconRes = ringerIconRes(audioManager.ringerMode).takeIf { config.customIcon(CustomIconType.RINGER).visible }
        // Gone (không phải invisible) để không chừa ô trống giữa giờ và emotion khi chuông bình thường.
        target.isVisible = iconRes != null
        if (iconRes != null) target.setImageResource(iconRes)
    }

    private fun isTransport(network: Network?, transport: Int): Boolean {
        network ?: return false
        return connectivityManager.getNetworkCapabilities(network)?.hasTransport(transport) == true
    }

    private fun postNetwork(wifi: Boolean, cellular: Boolean) {
        mainHandler.post {
            if (!sourcesRegistered) return@post
            wifiConnected = wifi
            cellularConnected = cellular
            updateWifi()
            updateDataType()
        }
    }

    private companion object {
        const val TAG = "StatusBarOverlay"
        const val MAX_CORRECTIONS = 3
        const val MEASURE_TEXT_SIZE_PX = 100f
        const val MAX_PERCENT_TEXT = "100%"
        const val WIDEST_TIME_TEXT = "00:00"
        // Chuỗi rộng nhất của Troll Battery.
        const val MAX_TROLL_PERCENT_TEXT = "150%"

        // Broadcast hệ thống (không có hằng số public) báo trạng thái điểm phát Wi-Fi.
        const val ACTION_HOTSPOT_STATE_CHANGED = "android.net.wifi.WIFI_AP_STATE_CHANGED"
        const val EXTRA_HOTSPOT_STATE = "wifi_state"
        const val HOTSPOT_STATE_ENABLED = 13
        // Giờ chiếm tối đa 1/4 bề rộng màn để còn chỗ cho các phần tử khác.
        const val TIME_WIDTH_DIVISOR = 4
    }
}
