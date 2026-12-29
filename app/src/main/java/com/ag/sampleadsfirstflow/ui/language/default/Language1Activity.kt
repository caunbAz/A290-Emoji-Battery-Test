package com.ag.sampleadsfirstflow.ui.language.default

import android.os.Bundle
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics

class Language1Activity : LanguageActivity() {
    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_1,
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
            Analytics.track("ufo_language_1")
        }
    }

    override fun loadAd() {
        super.loadAd()
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_1")
            requestAds()
        }
        with(nativeAdsWrapperSmall){
            setupNativeAd("native_language_small")
            requestAds(true)
        }
        NativePlacement.LANGUAGE_APPLYING.preloadAd(this@Language1Activity)
    }
}
