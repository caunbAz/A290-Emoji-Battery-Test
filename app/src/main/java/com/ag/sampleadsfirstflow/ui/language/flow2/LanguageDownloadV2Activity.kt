package com.ag.sampleadsfirstflow.ui.language.flow2

import android.os.Bundle
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.ui.language.LanguageIntroConfig

class LanguageDownloadV2Activity : LanguageV2Activity() {
    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_DOWNLOAD,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAd },
            shimmerView = { binding.shimmerAd.shimmerContainerNative }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (preferenceHelper.isUfo()) {
            Analytics.track("ufo_language_download")
        }
    }

    override fun loadAd() {
        super.loadAd()
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_download")
            requestAds()
        }
        // Last intro screen before the picker when Loading is off, so it owns the LANGUAGE_2 preload.
        if (LanguageIntroConfig.shouldDownloadingPreloadLanguage2) {
            NativePlacement.LANGUAGE_2.preloadAd(this@LanguageDownloadV2Activity)
        }
    }

    override fun onResume() {
        super.onResume()
        InterstitialAdManager.isCloseInterSplash.observe(this@LanguageDownloadV2Activity) {
            if (it) {
                countDownSkip(
                    remoteLogic.languageDownloadingConfig.showTimeMs,
                    onProgress = { progress -> binding.progressIndicatorLoad.progress = progress },
                ) {
                    if (LanguageIntroConfig.isLoadingEnabled) {
                        start(this@LanguageDownloadV2Activity, LanguageV2ScreenType.Loading)
                    } else {
                        start(this@LanguageDownloadV2Activity, LanguageV2ScreenType.Language1, enableAnimation = true)
                    }
                }
            }
        }
    }
}
