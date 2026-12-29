package com.ag.sampleadsfirstflow.ads.splash

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ads.control.admob.AppOpenManager
import com.ads.control.admob.loadOpenAppAdSplash
import com.ads.control.admob.onCheckShowAppOpenSplashWhenFail
import com.ads.control.admob.showAppOpenSplash
import com.ads.control.ads.AzAdCallback
import com.ads.control.ads.AzAds
import com.ads.control.ads.loadSplashInterstitialAds
import com.ads.control.ads.onCheckShowSplashWhenFail
import com.ads.control.ads.onShowSplash
import com.ads.control.ads.wrapper.ApAdError
import com.ads.control.billing.AppPurchase
import com.ads.control.funtion.AdCallback
import com.ads.control.helper.adnative.preload.NativeAdPreload
import com.ads.control.helper.adnative.preload.NativePreloadState
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.native.NativePlacement.Companion.preloadAd
import com.ag.sampleadsfirstflow.ads.native.NativeAfterInterActivity
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.flow.AdRemoteKeys
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.remoteconfig.model.splash.SplashConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.type.SplashType
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.ui.splash.NativeSplashActivity
import com.ag.sampleadsfirstflow.utils.network.isInternetAvailable
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import kotlin.time.Duration.Companion.milliseconds

sealed class AdState {
    data object Idle : AdState()
    data object NavigateNext : AdState()
    data object NativeFullScr : AdState()
}

class AdSplashManager private constructor() : DefaultLifecycleObserver {
    companion object {
        private const val TIME_DELAY = 3_000L
        const val TAG = "AdSplashManager"
        val instance: AdSplashManager by lazy { AdSplashManager() }
    }

    private var activityRef: WeakReference<AppCompatActivity>? = null
    private var listener: AdSplashCompleteListener? = null

    private var _adState: MutableStateFlow<AdState> = MutableStateFlow(AdState.Idle)
    val adState: StateFlow<AdState> get() = _adState

    private var splashType: SplashType? = null
    private var splashAdList: MutableList<SplashConfig> = mutableListOf()
    private var isLoadedNativeFullScreen = false

    private var timeoutJob: Job? = null
    private var isTimeOut: Boolean = false

    private var timeoutNativeJob: Job? = null
    private var isTimeoutNative = false

    private var timeDelayNativeJob: Job? = null
    private var isTimeDelayNative = false

    private var nativeStateJob: Job? = null

    private var isAppOpenBackground = false
    private var isPause = false

    /** Bumped by [reset] so callbacks of an abandoned load or show are ignored. */
    private var session = 0

    /** true once the splash ad is on screen or has handed over: the splash must not be restarted. */
    var isAdCommitted = false
        private set

    /** Drops everything from the previous splash run: timers, loaded state and pending callbacks. */
    fun reset() {
        session++
        timeoutJob?.cancel()
        timeoutNativeJob?.cancel()
        timeDelayNativeJob?.cancel()
        nativeStateJob?.cancel()
        activityRef?.get()?.lifecycle?.removeObserver(this)
        activityRef = null
        listener = null
        splashType = null
        splashAdList = mutableListOf()
        isLoadedNativeFullScreen = false
        isTimeOut = false
        isTimeoutNative = false
        isTimeDelayNative = false
        isAppOpenBackground = false
        isPause = false
        isAdCommitted = false
        updateState(AdState.Idle)
    }

    fun bind(activity: AppCompatActivity, listener: AdSplashCompleteListener? = null) {
        activityRef = WeakReference(activity)
        this.listener = listener
        activity.lifecycle.addObserver(this)
        updateState(AdState.Idle)
    }

    private fun getActivity(): AppCompatActivity? {
        return activityRef?.get()
    }

    /**
     * Callback for interstitial ads
     */
    private fun interAdCallback(ownerSession: Int) =
        object : AzAdCallback() {
            override fun onAdImpression() {
                super.onAdImpression()
                if (ownerSession != session) return
                isAdCommitted = true
            }

            override fun onNextAction() {
                super.onNextAction()
                if (ownerSession != session) return
                isAdCommitted = true
                withActivity {
                    NativePlacement.FULL_AFTER_INTER_SPLASH.preloadAd(it, isSkipCheck = true)
                    NativeAfterInterActivity.start(getActivity(), NativePlacement.FULL_AFTER_INTER_SPLASH) {
                        updateState(AdState.NavigateNext)
                    }
                }
            }

            override fun onAdClosed() {
                super.onAdClosed()
                if (ownerSession != session) return
                InterstitialAdManager.isCloseInterSplash.postValue(true)
                InterstitialAdManager.updateTimeShowInterAll()
            }

            override fun onAdFailedToShow(adError: ApAdError?) {
                super.onAdFailedToShow(adError)
                if (ownerSession != session) return
                InterstitialAdManager.isCloseInterSplash.postValue(true)
            }

            override fun onAdClicked() {
                super.onAdClicked()
            }
        }

    /**
     * Callback for open app ads
     */
    private fun openAdCallback(ownerSession: Int) =
        object : AdCallback() {
            override fun onAdImpression() {
                super.onAdImpression()
                if (ownerSession != session) return
                isAdCommitted = true
            }

            override fun onNextAction() {
                super.onNextAction()
                if (ownerSession != session || isAppOpenBackground) return
                isAdCommitted = true
                InterstitialAdManager.isCloseInterSplash.postValue(true)
                withActivity {
                    NativePlacement.FULL_AFTER_INTER_SPLASH.preloadAd(it, isSkipCheck = true)
                    NativeAfterInterActivity.start(it, NativePlacement.FULL_AFTER_INTER_SPLASH) {
                        updateState(AdState.NavigateNext)
                    }
                }
            }

            override fun onAdFailedToShow(fullScreenContentError: FullScreenContentError) {
                super.onAdFailedToShow(fullScreenContentError)
                if (ownerSession != session) return
                if (fullScreenContentError.message.contains("in foreground")) {
                    isAppOpenBackground = true
                }
            }
        }

    fun showCurrentAd() {
        when (splashType) {
            SplashType.Inter -> showInterSplash()
            SplashType.AppOpen -> showOpenSplash()
            SplashType.Native -> showNativeFullScrSplash()
            else -> {
                InterstitialAdManager.isCloseInterSplash.postValue(true)
                updateState(AdState.NavigateNext)
            }
        }
    }

    fun loadAds(isUsingTimeout: Boolean = true) {
        if (remoteAds.adSplashConfig.enable
            && remoteAds.isAdsEnable
            && getActivity()?.isInternetAvailable() == true
            && !AppPurchase.getInstance().isPurchased()
        ) {
            updateState(AdState.Idle)
            isTimeOut = false
            if (isUsingTimeout) {
                startLoadAdsTimeout()
            }
            splashAdList = remoteAds.adSplashConfig.listAds.toMutableList()
            loadNextAdSplash(true)
        } else {
            splashType = null
            onAdComplete()
        }
    }

    private fun loadNextAdSplash(isDelay: Boolean = false) {
        if (isTimeOut) return
        val adConfig = splashAdList.removeFirstOrNull() ?: return run {
            splashType = null
            onAdComplete()
        }
        loadAdSplashConfig(adConfig, isDelay)
    }

    private fun loadAdSplashConfig(splashConfig: SplashConfig, isDelay: Boolean) {
        when (splashConfig.type) {
            SplashType.Inter.type -> loadInterSplash(splashConfig, isDelay)
            SplashType.AppOpen.type -> loadOpenSplash(splashConfig, isDelay)
            SplashType.Native.type -> loadNativeSplash(splashConfig, isDelay)
            else -> {
                loadNextAdSplash()
                Analytics.track("Ad Splash Type Not Valid: ${splashConfig.type}")
            }
        }
    }

    private fun loadInterSplash(splashConfig: SplashConfig, isDelay: Boolean) {
        if (!splashConfig.enableAd) {
            loadNextAdSplash()
            return
        }

        val ownerSession = session
        withActivity {
            AzAds.getInstance().loadSplashInterstitialAds(
                it,
                splashConfig.adUnit,
                splashConfig.timeout,
                if (isDelay) TIME_DELAY else 0,
                object : AzAdCallback() {
                    override fun onNextAction() {
                        super.onNextAction()
                        if (ownerSession != session) return
                        loadNextAdSplash()
                    }

                    override fun onAdSplashReady() {
                        super.onAdSplashReady()
                        if (ownerSession != session || isTimeOut) return
                        splashType = SplashType.Inter
                        timeoutJob?.cancel()
                        onAdComplete()
                    }
                },
                AdRemoteKeys.SPLASH_INTER,
            )
        } ?: loadNextAdSplash()
    }

    private fun loadOpenSplash(splashConfig: SplashConfig, isDelay: Boolean) {
        if (!splashConfig.enableAd) {
            loadNextAdSplash()
            return
        }

        val ownerSession = session
        withActivity {
            AppOpenManager.getInstance().setSplashAdId(splashConfig.adUnit)
            AppOpenManager.getInstance().loadOpenAppAdSplash(
                it,
                if (isDelay) TIME_DELAY else 0,
                splashConfig.timeout,
                object : AdCallback() {
                    override fun onNextAction() {
                        super.onNextAction()
                        if (ownerSession != session) return
                        loadNextAdSplash()
                    }

                    override fun onAdSplashReady() {
                        super.onAdSplashReady()
                        if (ownerSession != session || isTimeOut) return
                        splashType = SplashType.AppOpen
                        timeoutJob?.cancel()
                        onAdComplete()
                    }
                },
                AdRemoteKeys.SPLASH_INTER,
            )
        } ?: loadNextAdSplash()
    }

    private fun loadNativeSplash(splashConfig: SplashConfig, isDelay: Boolean) {
        if (!splashConfig.enableAd) {
            loadNextAdSplash()
            return
        }

        withActivity { act ->
            isTimeoutNative = false
            countTimeoutNative(splashConfig.timeout)
            if (isDelay) {
                countTimeDelayNative()
            } else {
                isTimeDelayNative = true
            }
            NativeSplashActivity.nativeAdSplash = splashConfig
            isLoadedNativeFullScreen = false
            NativeAdPreload.getInstance().preload(
                act,
                splashConfig.adUnit,
                1f,
                1,
                AdRemoteKeys.SPLASH_INTER,
            )
            nativeStateJob?.cancel()
            nativeStateJob = NativeAdPreload.getInstance().getAdPreloadState(
                splashConfig.adUnit,
                AdRemoteKeys.SPLASH_INTER,
            ).onEach {
                when (it) {
                    is NativePreloadState.Consume -> {
                        isLoadedNativeFullScreen = true
                    }

                    is NativePreloadState.Complete -> {
                        if (isTimeOut || isTimeoutNative) return@onEach
                        timeoutNativeJob?.cancel()
                        if (isTimeDelayNative) onAdNativeComplete()
                    }

                    else -> Unit
                }
            }.launchIn(act.lifecycleScope)
        } ?: loadNextAdSplash()
    }

    private fun onAdNativeComplete() {
        if (!isLoadedNativeFullScreen) {
            loadNextAdSplash()
        } else {
            splashType = SplashType.Native
            timeoutJob?.cancel()
            onAdComplete()
        }
    }

    private fun countTimeDelayNative() {
        timeDelayNativeJob?.cancel()
        withActivity {
            timeDelayNativeJob = it.lifecycleScope.launch {
                delay(TIME_DELAY.milliseconds)
                if (isActive) handleTimeDelayNative()
            }
        }
    }

    private fun handleTimeDelayNative() {
        isTimeDelayNative = true
        onAdNativeComplete()
    }

    private fun countTimeoutNative(timeout: Long) {
        timeoutNativeJob?.cancel()
        withActivity {
            timeoutNativeJob = it.lifecycleScope.launch {
                delay(timeout.milliseconds)
                if (isActive) handleTimeOutNative()
            }
        }
    }

    private fun handleTimeOutNative() {
        if (isTimeoutNative) return
        if (isLoadedNativeFullScreen) {
            splashType = SplashType.Native
            timeoutJob?.cancel()
            onAdComplete()
        } else {
            loadNextAdSplash()
        }
        isTimeoutNative = true
    }

    private fun showInterSplash() {
        withActivity {
            AzAds.getInstance().onShowSplash(it, interAdCallback(session))
        }
    }

    private fun showOpenSplash() {
        withActivity {
            AppOpenManager.getInstance().showAppOpenSplash(it, openAdCallback(session))
        }
    }

    private fun showNativeFullScrSplash() {
        if (isPause) return
        InterstitialAdManager.isCloseInterSplash.postValue(true)
        updateState(AdState.NativeFullScr)
    }

    private fun startLoadAdsTimeout() {
        timeoutJob?.cancel()
        withActivity {
            timeoutJob = it.lifecycleScope.launch {
                delay(remoteAds.adSplashConfig.totalTimeout.milliseconds)
                if (isActive) handleTimeOut()
            }
        }
    }

    private fun handleTimeOut() {
        if (isTimeOut) return
        onAdComplete()
        isTimeOut = true
    }

    /**
     * Called when the activity is resumed
     */
    override fun onResume(owner: LifecycleOwner) {
        super.onResume(owner)
        isAppOpenBackground = false
        isPause = false
    }

    override fun onPause(owner: LifecycleOwner) {
        super.onPause(owner)
        isPause = true
    }

    override fun onDestroy(owner: LifecycleOwner) {
        timeoutJob?.cancel()
        timeoutNativeJob?.cancel()
        timeDelayNativeJob?.cancel()
        getActivity()?.lifecycle?.removeObserver(this)
        if (owner === activityRef?.get()) {
            activityRef = null
            listener = null
        }
        super.onDestroy(owner)
    }

    private fun updateState(state: AdState) {
        _adState.update { state }
    }

    fun onCheckShowAdsWhenFail() {
        when (splashType) {
            SplashType.Inter -> {
                withActivity {
                    AzAds.getInstance().onCheckShowSplashWhenFail(it, interAdCallback(session), 1000)
                } ?: updateStateNext()
            }

            SplashType.AppOpen -> {
                withActivity {
                    AppOpenManager.getInstance()
                        .onCheckShowAppOpenSplashWhenFail(it, openAdCallback(session), 1000)
                } ?: updateStateNext()
            }

            SplashType.Native -> {
                withActivity {
                    it.lifecycleScope.launch {
                        delay(1000)
                        InterstitialAdManager.isCloseInterSplash.postValue(true)
                        if (isLoadedNativeFullScreen) {
                            updateState(AdState.NativeFullScr)
                        } else {
                            updateState(AdState.NavigateNext)
                        }
                    }
                } ?: updateStateNext()
            }

            else -> {
                updateStateNext()
            }
        }
    }

    private fun updateStateNext() {
        withActivity {
            it.lifecycleScope.launch {
                delay(1000.milliseconds)
                InterstitialAdManager.isCloseInterSplash.postValue(true)
                updateState(AdState.NavigateNext)
            }
        } ?: run {
            InterstitialAdManager.isCloseInterSplash.postValue(true)
            updateState(AdState.NavigateNext)
        }
    }

    private fun onAdComplete() {
        listener?.onAdComplete(TAG)
    }

    private inline fun <T> withActivity(block: (AppCompatActivity) -> T): T? {
        val act = activityRef?.get()
        return if (act != null && !act.isFinishing && !act.isDestroyed) {
            block(act)
        } else null
    }
}