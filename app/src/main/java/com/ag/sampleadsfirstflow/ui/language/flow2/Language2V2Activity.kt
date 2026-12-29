package com.ag.sampleadsfirstflow.ui.language.flow2

import android.os.Bundle
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.flow.withIsSkip
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.utils.extensions.gone

class Language2V2Activity : LanguageV2Activity() {
    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_2,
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
            Analytics.track("ufo_language_2")
        }
    }

    override fun loadAd() {
        super.loadAd()
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_2")
            requestAds()
        }
        with(nativeAdsWrapperSmall) {
            setupNativeAd("native_language_small")
            requestAds(true)
        }
        NativePlacement.LANGUAGE_NEXT.preloadAd(context = this@Language2V2Activity)
        NativePlacement.FULL_AFTER_LANGUAGE.preloadAd(this@Language2V2Activity, isSkipCheck = true)
    }

    override fun touchScreen() {
        super.touchScreen()
        startCountDownTime { goNext(LanguageV2ScreenType.Applying) }
    }
}
