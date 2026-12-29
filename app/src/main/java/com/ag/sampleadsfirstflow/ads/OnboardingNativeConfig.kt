package com.ag.sampleadsfirstflow.ads

import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.remoteconfig.model.onboading.OnboardingScreen
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds


object OnboardingNativeConfig {
    /** Upper bound for the buffer preloaded on the language applying screen. */
    private const val MAX_PRELOAD = 2

    val screenConfig: OnboardingScreen
        get() = remoteAds.onboardingScreenConfig.let { config ->
            if (IsSkipControl.isSkip()) {
                config
            } else {
                config.copy(isEnableScreen2 = false, isEnableScreen4 = false)
            }
        }

    /**
     * Ads to buffer ahead of onboarding: one per enabled screen, capped at [MAX_PRELOAD]. The
     * remaining screens refill from OnboardingActivity itself as the user pages through.
     */
    val preloadCount: Int get() = screenConfig.count().coerceAtMost(MAX_PRELOAD)
}
