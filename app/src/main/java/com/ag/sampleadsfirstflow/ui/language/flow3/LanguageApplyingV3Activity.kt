package com.ag.sampleadsfirstflow.ui.language.flow3

import android.os.Bundle
import com.ag.sampleadsfirstflow.ads.native.FirstFlowNativePreloaded
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.flow.FirstFlowNavigator
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.ui.language.LanguageNextActivity

class LanguageApplyingV3Activity : LanguageV3Activity() {
    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_APPLYING,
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
            Analytics.track("ufo_language_applying")
        }
    }

    override fun updateUI(savedInstanceState: Bundle?) {
        super.updateUI(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        countDownSkip(
            LanguageNextActivity.AUTO_NEXT_DELAY_MS,
            onProgress = { binding.progressIndicator.progress = it },
        ) {
            proceedToApply()
        }
    }

    override fun loadAd() {
        super.loadAd()
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_applying")
            requestAds()
        }
        with(nativeAdsWrapperSmall) {
            setupNativeAd("native_language_small")
            requestAds(true)
        }
        // Onboarding can be skipped by its reopen flag, so preload whatever screen really follows.
        FirstFlowNativePreloaded.preloadForStep(
            this@LanguageApplyingV3Activity,
            FirstFlowNavigator.stepAfterLanguage(),
        )
    }
}
