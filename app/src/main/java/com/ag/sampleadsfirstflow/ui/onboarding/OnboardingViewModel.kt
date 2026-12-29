package com.ag.sampleadsfirstflow.ui.onboarding

import androidx.lifecycle.ViewModel
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.utils.PreferenceHelper

class OnboardingViewModel(
    private val preferenceHelper: PreferenceHelper
): ViewModel() {
    var isPreloadNativeFull = false
    var isPreloadNativeFeature = false
    private val listTrackingScreen = HashMap<Int, Boolean>()
    private val listTrackingFullScreen = HashMap<Int, Boolean>()
    var isFirstAutoSkip = false

    /**
     * Track analytics for onboarding screens
     * Ensures each screen is tracked exactly once
     */
    fun trackScreenView(isFullScreen: Boolean, position: Int) {
        // Only track if user is UFO and screen hasn't been tracked yet
        if (!preferenceHelper.isUfo()) return

        val trackingMap = if (isFullScreen) listTrackingFullScreen else listTrackingScreen

        // Check if already tracked
        if (trackingMap[position] == true) return

        // Mark as tracked
        trackingMap[position] = true

        // Send analytics event
        val eventName = if (isFullScreen) {
            "ufo_onboarding_full_screen_${position + 1}"
        } else {
            "ufo_onboarding_${position + 1}"
        }

        Analytics.track(eventName)
    }
}
