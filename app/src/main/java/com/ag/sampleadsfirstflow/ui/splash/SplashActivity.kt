package com.ag.sampleadsfirstflow.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ads.control.admob.AdsConsentManager
import com.ads.control.admob.ConsentResult
import com.ads.control.ads.AzAds
import com.ads.control.billing.AppPurchase
import com.ag.sampleadsfirstflow.BuildConfig
import com.ag.sampleadsfirstflow.ads.AdsBootstrap
import com.ag.sampleadsfirstflow.ads.native.FirstFlowNativePreloaded
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.splash.AdSplashCompleteListener
import com.ag.sampleadsfirstflow.ads.splash.AdSplashManager
import com.ag.sampleadsfirstflow.ads.splash.AdState
import com.ag.sampleadsfirstflow.ads.splash.NativeSplashManager

import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivitySplashBinding
import com.ag.sampleadsfirstflow.flow.FirstFlowNavigator
import com.ag.sampleadsfirstflow.remoteconfig.RemoteInitializer
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.remoteconfig.config.RemoteAdsConfiguration
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic
import com.ag.sampleadsfirstflow.ui.dialog.NoInternetDialog
import com.ag.sampleadsfirstflow.utils.network.NetworkConnectivityObserver
import com.ag.sampleadsfirstflow.utils.network.hasInternetAccess
import com.ag.sampleadsfirstflow.utils.network.hasInternetAccessWithRetry
import com.ag.sampleadsfirstflow.utils.network.isInternetAvailable
import com.az.inappupdate.AppUpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * Splash handles the connection itself: without internet nothing runs, losing it stops every step,
 * and once it is back the splash is recreated and starts over.
 */
@SuppressLint("CustomSplashScreen")
class  SplashActivity : BaseActivity<ActivitySplashBinding>(), AdSplashCompleteListener {
    private companion object {
        const val STATE_SESSION_COUNTED = "STATE_SESSION_COUNTED"
        const val STATE_AFTER_RECONNECT = "STATE_AFTER_RECONNECT"
        const val LOSS_CONFIRM_DELAY_MS = 300L
    }

    private var isNextAction = false
    private var isFirstResume = true
    private var nativeSplashManager: NativeSplashManager? = null
    private var consentResult: ConsentResult? = null
    private var isFinishAdSplash = false

    /** Waiting for the network: late callbacks must be ignored. */
    private var isOffline = false

    /** recreate() was requested: this instance must not touch ads or navigate anymore. */
    private var isRestarting = false

    /** Saved across recreate() so one app launch counts as one session. */
    private var isSessionCounted = false

    /** UMP, remote config and attribution; cancelled when the connection drops. */
    private var splashJob: Job? = null

    /** Delayed navigation of the no-ads path. */
    private var noAdsJob: Job? = null

    private val noInternetDialog by lazy {
        // Back on the dialog leaves the app, like back on the splash itself.
        NoInternetDialog(this) { finishAffinity() }
    }

    override val observeNoInternet = false

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivitySplashBinding {
        return ActivitySplashBinding.inflate(layoutInflater)
    }

    override fun isDisplayCutout(): Boolean = true

    override fun isApplyLanguage(): Boolean = false

    override fun updateUI(savedInstanceState: Bundle?) {
        isSessionCounted = savedInstanceState?.getBoolean(STATE_SESSION_COUNTED) == true
        val isAfterReconnect = savedInstanceState?.getBoolean(STATE_AFTER_RECONNECT) == true
        binding.tvAdsNotice.isVisible = RemoteAdsConfiguration.IS_ADS_ON
        AdSplashManager.instance.reset()
        splashJob = lifecycleScope.launch {
            if (!hasInternetAccess()) {
                goOffline()
                return@launch
            }
            watchInternetLoss()
            countSession()
            awaitAll(
                async { requestUmp() },
                async {
                    withTimeoutOrNull(5000.milliseconds) {
                        if (isAfterReconnect) {
                            RemoteInitializer.refetchAfterReconnect(BuildConfig.build_debug)
                        } else {
                            RemoteInitializer.awaitReady()
                            RemoteInitializer.refetchIfNeeded(BuildConfig.build_debug)
                        }
                    }
                },
                async { AzAds.getInstance().awaitSkip(5_000) },
            )
            if (consentResult?.isDenied != false) return@launch
            onSplashReady()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_SESSION_COUNTED, isSessionCounted)
        outState.putBoolean(STATE_AFTER_RECONNECT, isRestarting && isOffline)
    }

    /** Relaunched from the launcher while running: a new session that starts over. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isFinishing) return
        isSessionCounted = false
        restartSplash()
    }

    private fun countSession() {
        if (isSessionCounted) return
        isSessionCounted = true
        if (preferenceHelper.countSessionApp == 0) {
            Analytics.track("ufo_splash")
        }
        preferenceHelper.countSessionApp += 1
    }

    private fun onSplashReady() {
        if (isOffline || isRestarting) return
        if (!remoteAds.canRequestAds) {
            // The gate decides, not the ConsentResult: Granted may still come with a closed gate (e.g.
            // the consent update failed). Never initialize the ad SDK nor request an ad.
            startAdsOrContinue()
            return
        }
        AzAds.getInstance().initAdsNetwork {
            if (isRestarting || isOffline || isDestroyed) return@initAdsNetwork
            startAdsOrContinue()
        }
    }

    private fun startAdsOrContinue() {
        if (AppPurchase.getInstance().isPurchased()) {
            navigateToNextScreen()
        } else {
            initAds()
        }
        setupInAppUpdate()
    }

    private fun watchInternetLoss() {
        lifecycleScope.launch {
            NetworkConnectivityObserver(this@SplashActivity).observe().collect { status ->
                if (status == NetworkConnectivityObserver.Status.Available || isNextAction) {
                    return@collect
                }
                // Confirm before reacting so switching Wi-Fi <-> mobile data does not flash. Wait
                // first: right after a loss the system may still report the old network as online.
                delay(LOSS_CONFIRM_DELAY_MS.milliseconds)
                if (!hasInternetAccess()) goOffline()
            }
        }
    }

    private fun goOffline() {
        if (isOffline || isRestarting || isNextAction || isFinishing) return
        // The splash ad is already on screen: let the flow finish, the next screen shows the dialog.
        if (AdSplashManager.instance.isAdCommitted) return
        isOffline = true
        splashJob?.cancel()
        noAdsJob?.cancel()
        nativeSplashManager?.cleanup()
        AdSplashManager.instance.reset()
        noInternetDialog.show()
        lifecycleScope.launch {
            // Only in the foreground; the observer emits the current status on every resume.
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                NetworkConnectivityObserver(this@SplashActivity).observe().collect { status ->
                    if (status == NetworkConnectivityObserver.Status.Available &&
                        hasInternetAccessWithRetry()
                    ) {
                        restartSplash()
                    }
                }
            }
        }
    }

    private fun restartSplash() {
        if (isRestarting) return
        isRestarting = true
        splashJob?.cancel()
        noAdsJob?.cancel()
        noInternetDialog.dismiss()
        AdSplashManager.instance.reset()
        recreate()
    }

    private fun observeAds() {
        lifecycleScope.launch {
            AdSplashManager.instance.adState.collectLatest {
                when (it) {
                    AdState.Idle -> Unit
                    AdState.NavigateNext -> navigateToNextScreen()
                    AdState.NativeFullScr -> navigateToNativeFullScreen()
                }
            }
        }
    }

    private fun setupAdManager() {
        nativeSplashManager = NativeSplashManager(
            this,
            binding.flNativeAd,
            binding.shimmerAd.shimmerContainerNative,
            this
        )
        AdSplashManager.instance.bind(this@SplashActivity, this)
    }

    private suspend fun requestUmp() {
        if (!RemoteAdsConfiguration.IS_ADS_ON) {
            consentResult = ConsentResult.NotRequired
            return
        }
        val result = AdsConsentManager.getInstance(this).requestConsent(this)
        consentResult = result
        when (result) {
            ConsentResult.NotRequired, ConsentResult.Granted -> Unit
            ConsentResult.Denied -> {
                finish()
            }

            is ConsentResult.Failed -> {
                Toast.makeText(this, "consent not gathered: ${result.message}", Toast.LENGTH_SHORT)
                    .show()
            }

            // The gate stays closed: splash goes on without ads.
            ConsentResult.Timeout -> Unit
        }
    }


    private fun setupInAppUpdate() {
        AppUpdateManager.getInstance(this@SplashActivity).setupUpdate(
            remoteLogic.inAppUpdate,
            remoteLogic.timesShowUpdate,
        )
    }

    private fun initAds() {
        InterstitialAdManager.resetInterAllConfig()
        InterstitialAdManager.isCloseInterSplash.postValue(false)
        if (isEnableAds()) {
            AdsBootstrap.setupOpenAds(application)
            setupAdManager()
            nativeSplashManager?.loadNative()
            AdSplashManager.instance.loadAds()
            observeAds()
            preloadAdNextScreen()
        } else {
            InterstitialAdManager.isCloseInterSplash.postValue(true)
            noAdsJob = lifecycleScope.launch {
                delay(3000.milliseconds)
                navigateToNextScreen()
            }
        }
    }

    /** Preloads the natives of the screen that actually follows splash — see
     *  [FirstFlowNativePreloaded]. */
    private fun preloadAdNextScreen() {
        lifecycleScope.launch(Dispatchers.IO) {
            FirstFlowNativePreloaded.preloadForStep(
                this@SplashActivity,
                FirstFlowNavigator.stepAfterSplash(),
            )
        }
    }

    private fun isEnableAds(): Boolean {
        return remoteAds.isAdsEnable && isInternetAvailable()
    }

    private fun navigateToNextScreen() {
        if (isNextAction || isOffline || isRestarting) return
        isNextAction = true
        InterstitialAdManager.isCloseInterSplash.postValue(true)
        FirstFlowNavigator.navigate(this, FirstFlowNavigator.stepAfterSplash())
        finish()
    }

    private fun navigateToNativeFullScreen() {
        if (isNextAction || isOffline || isRestarting) return
        isNextAction = true
        startActivity(Intent(this, NativeSplashActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        noInternetDialog.dismiss()
        nativeSplashManager?.cleanup()
        super.onDestroy()
    }

    override fun onAdComplete(adName: String) {
        if (isOffline || isRestarting) return
        when (adName) {
            AdSplashManager.TAG -> {
                isFinishAdSplash = true
                AdSplashManager.instance.showCurrentAd()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (isRestarting || isOffline) return
        if (isFirstResume) {
            isFirstResume = false
            return
        }
        if (remoteAds.adSplashConfig.enable && isEnableAds() && isFinishAdSplash) {
            AdSplashManager.instance.onCheckShowAdsWhenFail()
        }
    }
}
