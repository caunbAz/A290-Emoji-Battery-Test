package com.ag.sampleadsfirstflow.ads.interstitial

import android.app.Activity
import android.content.Context
import androidx.lifecycle.MutableLiveData
import com.ag.sampleadsfirstflow.ads.native.NativeAdPreloadManager
import com.ag.sampleadsfirstflow.flow.IsSkipControl
import com.ag.sampleadsfirstflow.ads.native.NativeAfterInterActivity
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.flow.withIsSkip

object InterstitialAdManager {
    var isCloseInterSplash = MutableLiveData(false)
    var lastTimeInterstitialShow = 0L

    private val interAll = InterstitialAdsWrapper(InterstitialPlacement.INTER_ALL)

    fun resetInterAllConfig() {
        interAll.resetConfig()
    }

    fun updateTimeShowInterAll() {
        interAll.updateTimeShowInter()
    }

    fun loadInterAll(context: Context) {
        interAll.preloadAd(context)
    }

    fun showInterAll(activity: Activity?, onNextAction: () -> Unit) {
        activity?.let {
            if (IsSkipControl.isSkip()) {
                NativeAdPreloadManager.safePreloadAd(it, NativePlacement.FULL_AFTER_INTER_HOME)
            }
            interAll.showAd(activity, true, onAdsClose = {
                NativeAfterInterActivity.start(activity, NativePlacement.FULL_AFTER_INTER_HOME) {}
            }) {
                onNextAction()
            }
        } ?: run { onNextAction() }
    }

    private val interOnboarding = InterstitialAdsWrapper(InterstitialPlacement.INTER_ONBOARDING)

    fun loadInterOnboarding(context: Context) = withIsSkip(interOnboarding) { preloadAd(context) }

    fun showInterOnboarding(
        activity: Activity?,
        isWaiting: Boolean = false,
        onNextAction: () -> Unit
    ) {
        activity?.let {
            if (IsSkipControl.isSkip()) {
                if (isWaiting) {
                    interOnboarding.loadAnShowInter(activity, onNextAction)
                } else {
                    interOnboarding.showAd(activity, false) { onNextAction() }
                }
            } else {
                onNextAction()
            }
        } ?: run { onNextAction() }
    }

    private val interWelcomeDup = InterstitialAdsWrapper(InterstitialPlacement.INTER_AFTER_WELCOME2)

    fun loadInterWelcomeDup(context: Context) = withIsSkip(interWelcomeDup) { preloadAd(context) }

    fun showInterWelcomeDup(
        activity: Activity?,
        isWaiting: Boolean = false,
        onNextAction: () -> Unit
    ) {
        activity?.let {
            if (IsSkipControl.isSkip()) {
                if (isWaiting) {
                    interWelcomeDup.loadAnShowInter(activity, onNextAction)
                } else {
                    interWelcomeDup.showAd(activity, false) { onNextAction() }
                }
            } else {
                onNextAction()
            }
        } ?: run { onNextAction() }
    }


}
