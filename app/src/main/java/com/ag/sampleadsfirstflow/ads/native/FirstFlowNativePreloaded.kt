package com.ag.sampleadsfirstflow.ads.native

import android.app.Activity
import com.ag.sampleadsfirstflow.ads.OnboardingNativeConfig
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.flow.FirstFlowStep
import com.ag.sampleadsfirstflow.ui.language.LanguageIntroConfig

internal object FirstFlowNativePreloaded {

    fun preloadForStep(activity: Activity, step: FirstFlowStep) {
        when (step) {
            FirstFlowStep.LANGUAGE -> preloadLanguage(activity)

            FirstFlowStep.ONBOARDING -> NativePlacement.ONBOARDING.preloadAd(
                context = activity,
                buffer = OnboardingNativeConfig.preloadCount,
            )

            FirstFlowStep.WELCOME -> NativeAdPreloadManager.preloadAd(
                activity = activity,
                placement = NativePlacement.FEATURE,
                buffer = 2,
            )

            // Home loads its own native on arrival.
            FirstFlowStep.HOME -> Unit
        }
    }

    /**
     * Natives of every screen that runs before the first language picker, plus the picker's own.
     * See [LanguageIntroConfig] for how LANGUAGE_2 is split between here and the intro screens.
     */
    private fun preloadLanguage(activity: Activity) {
        if (LanguageIntroConfig.isDownloadingEnabled) {
            NativePlacement.LANGUAGE_DOWNLOAD.preloadAd(activity)
        }
        if (LanguageIntroConfig.isLoadingEnabled) {
            NativePlacement.LANGUAGE_LOADING.preloadAd(activity)
        }
        NativePlacement.LANGUAGE_1.preloadAd(activity)
        if (LanguageIntroConfig.shouldSplashPreloadLanguage2) {
            NativePlacement.LANGUAGE_2.preloadAd(activity)
        }
    }
}
