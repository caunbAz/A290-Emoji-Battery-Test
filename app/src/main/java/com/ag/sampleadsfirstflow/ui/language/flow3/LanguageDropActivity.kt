package com.ag.sampleadsfirstflow.ui.language.flow3

import android.os.Bundle
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.flow.withIsSkip
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.utils.extensions.gone

class LanguageDropActivity : LanguageV3Activity() {
    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_DROP,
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
            Analytics.track("ufo_language_drop")
        }
    }

    override fun updateUI(savedInstanceState: Bundle?) {
        super.updateUI(savedInstanceState)
    }

    override fun loadAd() {
        super.loadAd()
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_drop")
            // The drop native is only loaded on arrival, so fill the slot with the previous
            // screen's cached ad first and let the fresh LANGUAGE_DROP request replace it.
            requestAds(isUseCache = true, cacheFrom = previousPlacement)
        }
        with(nativeAdsWrapperSmall) {
            setupNativeAd("native_language_small")
            requestAds(true)
        }
    }
}
