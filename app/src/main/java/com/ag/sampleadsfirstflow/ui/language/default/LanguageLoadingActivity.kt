package com.ag.sampleadsfirstflow.ui.language.default

import android.os.Bundle
import androidx.core.view.isVisible
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.flow.withIsSkip

import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.utils.extensions.gone

class LanguageLoadingActivity : LanguageActivity() {

    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_LOADING,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAd },
            shimmerView = { binding.shimmerAd.shimmerContainerNative }
        )
    }
    private val nativeAdsWrapperSmall by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_SMALL,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAdSmall },
            shimmerView = { binding.shimmerAdSmall.shimmerContainerNative }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (preferenceHelper.isUfo()) {
            Analytics.track("ufo_language_loading")
        }
    }

    override fun loadAd() {
        super.loadAd()
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_loading")
            requestAds()
        }
        with(nativeAdsWrapperSmall) {
            setupNativeAd("native_language_small")
            requestAds(true, NativePlacement.SPLASH)
        }
        // Last intro screen before the picker, so it owns the LANGUAGE_2 preload.
        NativePlacement.LANGUAGE_2.preloadAd(this@LanguageLoadingActivity)
    }

    override fun onResume() {
        super.onResume()
        InterstitialAdManager.isCloseInterSplash.observe(this@LanguageLoadingActivity) {
            if (it) {
                countDownSkip(
                    remoteLogic.languageLoadingConfig.showTimeMs,
                    onProgress = { progress ->
                        binding.progressIndicator.progress = progress
                    }) {
                    start(this@LanguageLoadingActivity, LanguageScreenType.Language1, enableAnimation = true)
                }
            }
        }
    }
}