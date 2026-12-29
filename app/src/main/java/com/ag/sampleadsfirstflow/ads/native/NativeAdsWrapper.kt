package com.ag.sampleadsfirstflow.ads.native

import android.app.Activity
import android.widget.FrameLayout
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isGone
import androidx.core.view.isInvisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.ads.control.ads.AzAdCallback
import com.ads.control.ads.AzAds
import com.ads.control.ads.populateNativeAdView
import com.ads.control.ads.wrapper.ApAdError
import com.ads.control.ads.wrapper.ApNativeAd
import com.ads.control.helper.AdOptionVisibility
import com.ads.control.helper.adnative.NativeAdConfig
import com.ads.control.helper.adnative.NativeAdHelper
import com.ads.control.helper.adnative.params.AdNativeMediation
import com.ads.control.helper.adnative.params.AdNativeState
import com.ads.control.helper.adnative.params.NativeAdParam
import com.ads.control.helper.adnative.params.NativeLayoutMediation
import com.ads.control.helper.adnative.params.ShowFallback
import com.ads.control.helper.adnative.preload.NativeAdUnit
import com.ads.control.helper.adnative.preload.NativePreloadState
import com.ads.control.util.AdPlacementRegistry
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.flow.AdRemoteKeys
import com.ag.sampleadsfirstflow.remoteconfig.model.type.LayoutNativeType
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.utils.extensions.gone
import com.ag.sampleadsfirstflow.utils.extensions.visible
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * A wrapper for handling native ads, providing an interface for loading,
 * displaying, and managing ad states with proper lifecycle management and memory optimization.
 */
class NativeAdsWrapper(
    activity: AppCompatActivity,
    private val config: NativePlacement,
    private val lifecycleOwner: LifecycleOwner,
    private val adContainer: () -> FrameLayout,
    private val shimmerView: () -> ShimmerFrameLayout
) : DefaultLifecycleObserver {
    private var activityRef: WeakReference<AppCompatActivity> = WeakReference(activity)

    private val nativeAdHelper: NativeAdHelper by lazy {
        NativeAdHelperFactory.create(
            activity = activity,
            placement = config,
            lifecycleOwner = lifecycleOwner
        )
    }

    // Internal callback slots. registerAdCallbacks() only assigns these; the actual
    // AzAdCallback is registered exactly once (see ensureAdListenerRegistered) so
    // repeated calls to setup/registerAdCallbacks never cause duplicate listeners.
    private var onAdLoaded: ((ApNativeAd) -> Unit)? = null
    private var onAdFailed: ((ApAdError?) -> Unit)? = null
    private var onAdClicked: (() -> Unit)? = null
    private var onAdImpression: (() -> Unit)? = null

    private val isListenerRegistered = AtomicBoolean(false)

    init {
        lifecycleOwner.lifecycle.addObserver(this)
    }

    /**
     * Registers the single [AzAdCallback] for this wrapper's [nativeAdHelper], if not
     * already registered. Always caches every successfully loaded ad in [NativeAdCache],
     * then forwards events to whatever callbacks were set via [registerAdCallbacks].
     */
    private fun ensureAdListenerRegistered() {
        if (!isListenerRegistered.compareAndSet(false, true)) return

        nativeAdHelper.registerAdListener(object : AzAdCallback() {
            override fun onNativeAdLoaded(nativeAd: ApNativeAd) {
                super.onNativeAdLoaded(nativeAd)
                NativeAdCache.put(config, nativeAd)
                onAdLoaded?.invoke(nativeAd)
            }

            override fun onAdFailedToLoad(adError: ApAdError?) {
                super.onAdFailedToLoad(adError)
                onAdFailed?.invoke(adError)
            }

            override fun onAdClicked() {
                super.onAdClicked()
                onAdClicked?.invoke()
            }

            override fun onAdImpression() {
                super.onAdImpression()
                onAdImpression?.invoke()
            }
        })
    }

    override fun onDestroy(owner: LifecycleOwner) {
        cleanup()
        super.onDestroy(owner)
    }

    private fun cleanup() {
        nativeAdHelper.cancel()
        activityRef.clear()
        onAdLoaded = null
        onAdFailed = null
        onAdClicked = null
        onAdImpression = null
    }

    /**
     * Get the number of available ads for a specific placement
     * @return The number of available ads
     */
    fun getAvailableAdCount(): Int = NativeAdPreloadManager.getAvailableAdCount(config)

    /**
     * Get the ad preload state flow for monitoring loading status
     * @return StateFlow emitting the current preload state
     */
    fun getAdPreloadState(): StateFlow<NativePreloadState> =
        NativeAdPreloadManager.getAdPreloadState(config)

    /**
     * Setup the native ad by configuring the container and shimmer views
     * @param tag Optional debug tag for the ad
     */
    fun setupNativeAd(tag: String? = null) {
        ensureAdListenerRegistered()
        nativeAdHelper.apply {
            setNativeContentView(adContainer.invoke())
            setShimmerLayoutView(shimmerView.invoke())
            tag?.let { setTagForDebug(it) }
            activityRef.get()?.let { activity ->
                if (config.displayLayoutId != null) {
                    setCustomContentView { nativeAd, _ ->
                        val layout = config.displayLayoutId ?: config.preloadLayoutId()
                        nativeAd.layoutCustomNative = layout
                        AzAds.getInstance().populateNativeAdView(
                            activity,
                            nativeAd,
                            adContainer(),
                            shimmerView(),
                            layout
                        )
                    }
                }
            }
        }
    }

    fun setupNativeAd(tag: String? = null, block: NativeAdView.() -> Unit) {
        ensureAdListenerRegistered()
        nativeAdHelper.apply {
            setNativeContentView(adContainer.invoke())
            setShimmerLayoutView(shimmerView.invoke())
            tag?.let { setTagForDebug(it) }
            activityRef.get()?.let { activity ->
                setCustomContentView { nativeAd, _ ->
                    val layout = config.displayLayoutId ?: config.preloadLayoutId()
                    nativeAd.layoutCustomNative = layout
                    AzAds.getInstance().populateNativeAdView(
                        activity,
                        nativeAd,
                        adContainer(),
                        shimmerView(),
                        layout
                    )
                    val adView = adContainer().getChildAt(0) as? NativeAdView
                    adView?.block()
                }
            }
        }
    }

    fun setFlagReload(isReload: Boolean) {
        nativeAdHelper.flagUserEnableReload = isReload
    }

    fun registerAdCallbacks(
        onLoaded: ((ApNativeAd) -> Unit)? = null,
        onFailed: ((ApAdError?) -> Unit)? = null,
        onClicked: (() -> Unit)? = null,
        onImpression: (() -> Unit)? = null
    ) {
        onAdLoaded = onLoaded
        onAdFailed = onFailed
        onAdClicked = onClicked
        onAdImpression = onImpression
        ensureAdListenerRegistered()
    }

    /**
     * Get the ad state flow to monitor loading status
     * @return Flow emitting the current ad state
     */
    fun getAdState(): Flow<AdNativeState> = nativeAdHelper.getAdNativeState()

    /**
     * Cancel the current ad request
     */
    fun cancelRequest() {
        nativeAdHelper.cancel()
    }

    /**
     * Request ads using the configured parameters.
     *
     * Whether this placement may show at all is always decided by [config] — the wrapper's own
     * placement. [cacheFrom] only picks WHICH cached ad fills the slot while a fresh one loads;
     * pass another placement to borrow the previous screen's ad (null = this placement's own cache).
     */
    fun requestAds(isUseCache: Boolean = false, cacheFrom: NativePlacement? = null) {
        if (!config.canShowAds()) {
            adContainer().gone()
            nativeAdHelper.cancel()
            cleanup()
            return
        } else {
            if (adContainer().isGone || adContainer().isInvisible) {
                adContainer().visible()
            }
        }
        val lastCacheAd = getLastCachedAd(cacheFrom ?: config)
        if (isUseCache && lastCacheAd != null) {
            nativeAdHelper.requestAds(NativeAdParam.Ready(lastCacheAd))
        }
        nativeAdHelper.requestAds(NativeAdParam.Request.create())
    }

    fun requestAdsOnboarding() {
        nativeAdHelper.nativeAd?.let {
            nativeAdHelper.requestAds(NativeAdParam.Ready(it))
        }
        nativeAdHelper.requestAds(NativeAdParam.Request.create())
    }

    fun pollAdNative(): ApNativeAd? {
        return NativeAdPreloadManager.pollAdNative(config)
    }

    /**
     * Attempts to safely preload ads for the specified placement.
     * @param buffer Number of ads to preload (default: 1)
     */
    fun safePreloadAd(buffer: Int = 1) {
        activityRef.get()?.let { activity ->
            NativeAdPreloadManager.safePreloadAd(activity, config, buffer)
        }
    }

    fun preloadAd(buffer: Int = 1) {
        activityRef.get()?.let { activity ->
            NativeAdPreloadManager.preloadAd(activity, config, buffer)
        }
    }

    fun getLastCachedAd(config: NativePlacement = this.config): ApNativeAd? =
        NativeAdCache.get(config)

    fun hasCachedAd(): Boolean = NativeAdCache.has(config)
    fun clearCachedAd() {
        NativeAdCache.clear(config)
    }
}

object NativeAdCache {

    private val cacheMap = ConcurrentHashMap<NativePlacement, ApNativeAd>()

    @Synchronized
    fun put(placement: NativePlacement, ad: ApNativeAd) {
        val old = cacheMap[placement]
        if (old != null && old !== ad) {
            runCatching { old.admobNativeAd?.destroy() }
        }
        cacheMap[placement] = ad
    }

    fun get(placement: NativePlacement): ApNativeAd? = cacheMap[placement]
    fun has(placement: NativePlacement): Boolean = cacheMap.containsKey(placement)

    @Synchronized
    fun clear(placement: NativePlacement) {
        cacheMap.remove(placement)?.let { runCatching { it.admobNativeAd?.destroy() } }
    }

    /** Removes and destroys all cached ads — e.g. call on prolonged app background / low memory. */
    @Synchronized
    fun clearAll() {
        cacheMap.keys.toList().forEach { clear(it) }
    }
}

/**
 * Factory for creating NativeAdHelper instances with optimized configuration
 */
internal object NativeAdHelperFactory {
    /**
     * Creates a NativeAdHelper instance configured for the specified placement
     */
    fun create(
        activity: AppCompatActivity,
        placement: NativePlacement,
        lifecycleOwner: LifecycleOwner? = null,
    ): NativeAdHelper {
        val canShowAds = placement.canShowAds()

        return NativeAdHelper(
            activity,
            lifecycleOwner ?: activity,
            createNativeAdConfig(placement, canShowAds, placement.preloadLayoutId())
        ).apply {
            adVisibility = placement.adVisibility
        }
    }

    /**
     * Creates the ad configuration for the placement
     */
    private fun createNativeAdConfig(
        placement: NativePlacement,
        canShowAds: Boolean,
        finalLayoutId: Int,
    ): NativeAdConfig {
        val units = placement.listUnits()
        return NativeAdConfig(
            idAds = units.maxByOrNull { it.weight }?.adUnit ?: "",
            canShowAds = canShowAds,
            canReloadAds = true,
            layoutId = finalLayoutId,
            configKey = placement.configKey,
        ).apply {
            setListUnits(units)
            setShowFallback(placement.showFallback)
            if (placement.layoutMeta != null) {
                setLayoutMediation(
                    NativeLayoutMediation(AdNativeMediation.FACEBOOK, placement.layoutMeta.invoke())
                )
            }
        }
    }
}

/**
 * Enum defining different ad placements with their configurations
 */
enum class NativePlacement(
    val configKey: String,
    val listUnits: () -> List<NativeAdUnit>,
    val canShowAds: () -> Boolean,
    val adVisibility: AdOptionVisibility = AdOptionVisibility.GONE,
    @LayoutRes val preloadLayoutId: () -> Int,
    @LayoutRes var displayLayoutId: Int? = null,
    val layoutMeta: (() -> Int)? = null,
    val showFallback: ShowFallback = ShowFallback.LOAD_NEW,
) {

    SPLASH(
        configKey = AdRemoteKeys.NATIVE_SPLASH,
        listUnits = {
            remoteAds.adNativeSplashConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeSplashConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeSplashConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeSplashConfig.layout) },
    ),
    LANGUAGE_DOWNLOAD(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE_DOWNLOAD,
        listUnits = {
            remoteAds.adNativeLanguageDownloadConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageDownloadConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageDownloadConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageDownloadConfig.layout) },
    ),
    LANGUAGE_LOADING(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE_LOADING,
        listUnits = {
            remoteAds.adNativeLanguageLoadingConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageLoadingConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageLoadingConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageLoadingConfig.layout) },
    ),

    LANGUAGE_SMALL(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE_SMALL,
        listUnits = {
            remoteAds.adNativeLanguageSmallConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageSmallConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageSmallConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageSmallConfig.layout) },
    ),
    LANGUAGE_1(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE,
        listUnits = {
            remoteAds.adNativeLanguageConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageConfig.layout) },
    ),
    LANGUAGE_2(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE_DUP,
        listUnits = {
            remoteAds.adNativeLanguageDupConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageDupConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageDupConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageDupConfig.layout) },
    ),
    LANGUAGE_DROP(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE_DROP,
        listUnits = {
            remoteAds.adNativeLanguageDropConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageDropConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageDropConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageDropConfig.layout) },
    ),
    LANGUAGE_APPLYING(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE_APPLYING,
        listUnits = {
            remoteAds.adNativeLanguageApplyingConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageApplyingConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageApplyingConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageApplyingConfig.layout) },
    ),
    LANGUAGE_NEXT(
        configKey = AdRemoteKeys.NATIVE_LANGUAGE_NEXT,
        listUnits = {
            remoteAds.adNativeLanguageNextConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeLanguageNextConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeLanguageNextConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeLanguageNextConfig.layout) },
    ),

    ONBOARDING(
        configKey = AdRemoteKeys.NATIVE_ONBOARDING,
        listUnits = {
            remoteAds.adNativeOnboardingConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeOnboardingConfig.enable },
        adVisibility = AdOptionVisibility.INVISIBLE,
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeOnboardingConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeOnboardingConfig.layout) },
    ),

    ONBOARDING_FULL_1(
        configKey = AdRemoteKeys.NATIVE_ONBOARDING_FULL_1,
        listUnits = {
            remoteAds.adNativeOnboardingFull1Config.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeOnboardingFull1Config.enable },
        preloadLayoutId = {
            R.layout.layout_native_full_screen_onb
        },
        layoutMeta = { LayoutSelector.getMetaLayout(isFullScreen = true) },
    ),

    ONBOARDING_FULL_2(
        configKey = AdRemoteKeys.NATIVE_ONBOARDING_FULL_2,
        listUnits = {
            remoteAds.adNativeOnboardingFull2Config.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeOnboardingFull2Config.enable },
        preloadLayoutId = {
            R.layout.layout_native_full_screen_onb
        },
        layoutMeta = { LayoutSelector.getMetaLayout(isFullScreen = true) },
    ),

    FEATURE(
        configKey = AdRemoteKeys.NATIVE_FEATURE,
        listUnits = {
            remoteAds.adNativeFeatureConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeFeatureConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeFeatureConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeFeatureConfig.layout) },
    ),
    HOME(
        configKey = AdRemoteKeys.NATIVE_HOME,
        listUnits = {
            remoteAds.adNativeHomeConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeHomeConfig.enable },
        preloadLayoutId = {
            LayoutSelector.getLayout(remoteAds.adNativeHomeConfig.layout)
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeHomeConfig.layout) },
    ),

    // Native full-screen shown right after an Interstitial closes (auto-skip interstitial flow).
    FULL_AFTER_INTER_SPLASH(
        configKey = AdRemoteKeys.NATIVE_FULL_AFTER_INTER_SPLASH,
        listUnits = {
            remoteAds.adNativeFullAfterInterSplashConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeFullAfterInterSplashConfig.enable },
        preloadLayoutId = {
            R.layout.layout_native_full_screen_onb
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeFullAfterInterSplashConfig.layout) },
    ),
    FULL_AFTER_INTER_HOME(
        configKey = AdRemoteKeys.NATIVE_FULL_AFTER_INTER_HOME,
        listUnits = {
            remoteAds.adNativeFullAfterInterHomeConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeFullAfterInterHomeConfig.enable },
        preloadLayoutId = {
            R.layout.layout_native_full_screen_onb
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeFullAfterInterHomeConfig.layout) },
    ),
    FULL_AFTER_LANGUAGE(
        configKey = AdRemoteKeys.NATIVE_FULL_AFTER_LANGUAGE,
        listUnits = {
            remoteAds.adNativeFullAfterLanguageConfig.listAds
                .filter { it.enableAd }
                .map { NativeAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adNativeFullAfterLanguageConfig.enable },
        preloadLayoutId = {
            R.layout.layout_native_full_screen_onb
        },
        layoutMeta = { LayoutSelector.getMetaLayout(type = remoteAds.adNativeFullAfterLanguageConfig.layout) },
    ),
    ;

    companion object {
        fun NativePlacement.preloadAd(
            context: Activity,
            isSkipCheck: Boolean = false,
            buffer: Int = 1
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                if (isSkipCheck) {
                    if (IsSkipControl.isSkip()) {
                        NativeAdPreloadManager.preloadAd(
                            activity = context,
                            placement = this@preloadAd,
                            buffer = buffer
                        )
                    }
                } else {
                    NativeAdPreloadManager.preloadAd(
                        activity = context,
                        placement = this@preloadAd,
                        buffer = buffer
                    )
                }
            }
        }

        fun registerForTester() {
            NativePlacement.entries.forEach { AdPlacementRegistry.registerScreen(it.configKey, it.name) }
        }
    }

    /**
     * Helper object for layout selection with memory-efficient caching
     */
    private object LayoutSelector {

        /**
         * Returns the appropriate meta layout based on CTR
         * @param isFullScreen Whether to return a full screen layout
         * @return Layout resource ID
         */
        fun getMetaLayout(isFullScreen: Boolean = false, type: String = ""): Int {
            val metaCtrLow = remoteAds.metaCtrLow
            if (isFullScreen) {
                return if (metaCtrLow) R.layout.layout_native_full_screen_meta_low
                else R.layout.layout_native_full_screen_meta_high
            }
            return when (type) {
                LayoutNativeType.NativeSmallCtaBottom.type -> if (metaCtrLow) R.layout.layout_native_small_meta_low_cta_bottom else R.layout.layout_native_small_meta_high_cta_bottom
                LayoutNativeType.NativeSmallCtaTop.type -> if (metaCtrLow) R.layout.layout_native_small_meta_low_cta_top else R.layout.layout_native_small_meta_high_cta_top
                LayoutNativeType.NativeSmallCtaRight.type -> R.layout.layout_native_small_cta_right
                LayoutNativeType.NativeMediumCtaBottom.type -> if (metaCtrLow) R.layout.layout_native_medium_meta_low_cta_bottom else R.layout.layout_native_medium_meta_high_cta_bottom
                LayoutNativeType.NativeMediumCtaTop.type -> if (metaCtrLow) R.layout.layout_native_medium_meta_low_cta_top else R.layout.layout_native_medium_meta_high_cta_top
                LayoutNativeType.MediumCtaRightBottom.type -> R.layout.layout_native_medium_cta_right_bottom
                LayoutNativeType.MediumCtaRightTop.type -> R.layout.layout_native_medium_cta_right_top
                LayoutNativeType.NativeMediumMediaLeftCtaBottom.type -> if (metaCtrLow) R.layout.layout_native_medium_meta_low_left_cta_bottom else R.layout.layout_native_medium_meta_high_left_cta_bottom
                LayoutNativeType.NativeMediumMediaLeftCtaRight.type -> if (metaCtrLow) R.layout.layout_native_medium_meta_low_left_cta_right else R.layout.layout_native_medium_meta_high_left_cta_right
                else -> if (metaCtrLow) R.layout.layout_native_medium_meta_low_left_cta_bottom else R.layout.layout_native_medium_meta_high_left_cta_bottom
            }
        }

        fun getLayout(type: String): Int {
            return when (type) {
                LayoutNativeType.NativeSmallCtaBottom.type -> R.layout.layout_native_small_cta_bottom
                LayoutNativeType.NativeSmallCtaTop.type -> R.layout.layout_native_small_cta_top
                LayoutNativeType.NativeSmallCtaRight.type -> R.layout.layout_native_small_cta_right
                LayoutNativeType.NativeMediumCtaBottom.type -> R.layout.layout_native_medium_cta_bottom
                LayoutNativeType.NativeMediumCtaTop.type -> R.layout.layout_native_medium_cta_top
                LayoutNativeType.MediumCtaRightBottom.type -> R.layout.layout_native_medium_cta_right_bottom
                LayoutNativeType.MediumCtaRightTop.type -> R.layout.layout_native_medium_cta_right_top
                LayoutNativeType.NativeMediumMediaLeftCtaBottom.type -> R.layout.layout_native_medium_left_cta_bottom
                LayoutNativeType.NativeMediumMediaLeftCtaRight.type -> R.layout.layout_native_medium_left_cta_right
                else -> R.layout.layout_native_medium_left_cta_bottom
            }
        }
    }
}