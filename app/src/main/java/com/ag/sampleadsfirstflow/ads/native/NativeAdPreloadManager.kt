package com.ag.sampleadsfirstflow.ads.native

import android.app.Activity
import android.util.Log
import com.ads.control.ads.wrapper.ApNativeAd
import com.ads.control.helper.adnative.preload.NativeAdPreload
import com.ads.control.helper.adnative.preload.NativePreloadState
import com.ag.sampleadsfirstflow.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.lang.ref.WeakReference

/**
 * Manager for native ad preloading against the shared, weight-keyed [NativeAdStore].
 *
 * Preloading is per weighted-unit list now; the SDK reuses ads across placements that share an ad
 * unit, so this manager just forwards placement [NativeAdUnit] lists to [NativeAdPreload].
 */
internal object NativeAdPreloadManager {
    private val preloadInstance: NativeAdPreload by lazy { NativeAdPreload.getInstance() }

    private var activityRef: WeakReference<Activity>? = null

    /** Total buffered ads across the placement's units. */
    fun getAvailableAdCount(placement: NativePlacement): Int {
        return if (placement.canShowAds()) {
            preloadInstance.bufferCount(placement.listUnits(), placement.configKey)
        } else {
            0
        }
    }

    /** Preload state of the placement's representative ad unit (highest-weight unit). */
    fun getAdPreloadState(placement: NativePlacement): StateFlow<NativePreloadState> {
        val unit = placement.listUnits().maxByOrNull { it.weight }
            ?: return MutableStateFlow(NativePreloadState.None)
        return preloadInstance.getAdPreloadState(unit.adUnit, placement.configKey)
    }

    /** Poll the best buffered ad for the placement, or `null`. */
    fun pollAdNative(placement: NativePlacement): ApNativeAd? {
        if (!placement.canShowAds()) return null
        return preloadInstance.pollAdNative(placement.listUnits(), placement.configKey)
    }

    /**
     * Forces a preload for [placement] regardless of current buffer state.
     * Skipped when [placement.canShowAds] is false.
     */
    fun preloadAd(
        activity: Activity,
        placement: NativePlacement,
        buffer: Int = 1,
    ) {
        if (!placement.canShowAds()) return
        activityRef = WeakReference(activity)
        handleInternalPreload(placement, buffer)
    }

    /**
     * Preloads only under safe conditions: always in debug; in release only when the placement's
     * buffer is empty and no preload is in progress.
     */
    fun safePreloadAd(
        activity: Activity,
        placement: NativePlacement,
        buffer: Int = 1,
    ) {
        if (!placement.canShowAds()) return
        activityRef = WeakReference(activity)
        preloadIfSafe(placement, buffer)
    }

    private fun preloadIfSafe(placement: NativePlacement, buffer: Int) {
        val shouldPreload = isNativeQueueEmptyAndNoPreloadActionInProgress(placement)
        if (!BuildConfig.build_debug && !shouldPreload) return
        handleInternalPreload(placement, buffer)
    }

    /** True when the placement has no buffered ad and no preload is in progress. */
    private fun isNativeQueueEmptyAndNoPreloadActionInProgress(placement: NativePlacement): Boolean {
        return !preloadInstance.isPreloadAvailable(placement.listUnits(), placement.configKey)
    }

    private fun handleInternalPreload(placement: NativePlacement, buffer: Int) {
        activityRef?.get()?.let { activity ->
            if (BuildConfig.build_debug) {
                Log.d("AZ_NATIVE", "REQUEST  preload [${placement.name}] buffer=$buffer")
            }
            preloadInstance.preload(activity, placement.listUnits(), buffer, placement.configKey)
        }
    }

    fun cleanup() {
        activityRef?.clear()
        activityRef = null
    }
}
