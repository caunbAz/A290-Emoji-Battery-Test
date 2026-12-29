package com.ag.sampleadsfirstflow.ui.language.flow3

import android.os.Bundle
import android.view.View
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.ui.language.LanguageIntroConfig

class LanguageDownloadV3Activity : LanguageV3Activity(){
    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.LANGUAGE_DOWNLOAD,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAd },
            shimmerView = { binding.shimmerAd.shimmerContainerNative }
        )
    }

    override fun onUserInteracted() = Unit

    override fun onResume() {
        super.onResume()
        // Only start counting once the splash interstitial is gone, so the screen is really visible.
        InterstitialAdManager.isCloseInterSplash.observe(this@LanguageDownloadV3Activity) {
            if (it) {
                countDownSkip(
                    remoteLogic.languageDownloadingConfig.showTimeMs,
                    onProgress = { progress -> binding.progressIndicatorLoad.progress = progress },
                ) {
                    // Loading screen can be turned off remotely; then the picker follows directly.
                    if (LanguageIntroConfig.isLoadingEnabled) navigateToLangLoading() else navigateToLang1()
                }
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (preferenceHelper.isUfo()) {
            Analytics.track("ufo_language_download")
        }
    }

    override fun loadAd() {
        super.loadAd()
        if (!remoteAds.isAdsEnable) {
            binding.flNativeAd.visibility = View.GONE
            return
        }
        with(nativeAdsWrapper) {
            setupNativeAd("native_language_download")
            requestAds()
        }
        // Last intro screen before the picker when Loading is off, so it owns the LANGUAGE_2 preload.
        if (LanguageIntroConfig.shouldDownloadingPreloadLanguage2) {
            NativePlacement.LANGUAGE_2.preloadAd(this@LanguageDownloadV3Activity)
        }
    }
}
