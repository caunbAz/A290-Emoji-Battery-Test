package com.ag.sampleadsfirstflow.ads

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import com.ads.control.admob.AdsConsentManager
import com.ads.control.admob.AppOpenManager
import com.ads.control.ads.AzAds
import com.ads.control.ads.wrapper.AppOpenShowOptions
import com.ads.control.ads.wrapper.ResumeLoadMode
import com.ads.control.billing.AppPurchase
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.flow.AdRemoteKeys
import com.ag.sampleadsfirstflow.remoteconfig.config.RemoteAdsConfiguration
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.ui.splash.SplashActivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

object AdsBootstrap {

    /**
     * Enables the App Open resume ad. Requested only once the user is back in the app
     * ([ResumeLoadMode.ON_RETURN]); the welcome dialog waits for it up to
     * `time_load_dialog_resume_ms`.
     */
    fun setupOpenAds(application: Application) {
        val config = remoteAds.appOpenAdConfig
        if (!config.enable) return
        val listEnableAds = config.listAds.filter { it.enableAd }.map { it.adUnit }
        if (listEnableAds.isEmpty()) return
        AppOpenManager.getInstance().apply {
            // Before init(), so the default SCREEN mode never gets to send a request.
            setResumeLoadMode(ResumeLoadMode.ON_RETURN)
            setResumeShowOptions(AppOpenShowOptions(waitForAdMs = remoteAds.timeLoadDialogResumeMs))
            // An app open splash ad that loaded but was never shown is used on the next resume.
            setShowSplashLeftoverOnResume(true)
            // The splash may run several times per process; init() must register only once.
            if (!isInitialized()) init(application, listEnableAds, AdRemoteKeys.APP_OPEN_RESUME)
        }
    }

    /**
     * The consent gate is closed in every new process. When the system kills the app in the
     * background and restores a screen directly, splash never runs, so consent and the ads network
     * are set up again here; otherwise that whole session has no ads.
     */
    fun restoreAfterProcessRestore(application: Application) {
        if (!RemoteAdsConfiguration.IS_ADS_ON) return
        application.registerActivityLifecycleCallbacks(ProcessRestoreCallbacks(application))
    }

    private class ProcessRestoreCallbacks(
        private val application: Application,
    ) : Application.ActivityLifecycleCallbacks {
        private var isRestoring = false
        private var host = WeakReference<Activity>(null)
        private var job: Job? = null

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            // SDK activities (ads, UMP...) say nothing about how our app was opened.
            if (activity !is BaseActivity<*>) return
            // Splash requests consent itself; no saved state means a normal launch.
            if (activity is SplashActivity || (!isRestoring && savedInstanceState == null)) {
                stop()
                return
            }
            isRestoring = true
        }

        // On resume, not on create: a restored screen may finish itself right away.
        override fun onActivityResumed(activity: Activity) {
            if (!isRestoring || activity !is BaseActivity<*> || activity.isFinishing) return
            val isHostAlive = host.get()?.let { !it.isFinishing && !it.isDestroyed } == true
            if (job?.isActive == true && isHostAlive) return
            job?.cancel()
            host = WeakReference(activity)
            job = activity.lifecycleScope.launch {
                val consentManager = AdsConsentManager.getInstance(activity)
                consentManager.requestConsent(activity)
                stop()
                // The gate decides, not the ConsentResult.
                if (!consentManager.canRequestAds) return@launch
                AzAds.getInstance().initAdsNetwork {
                    setupOpenAds(application)
                    reloadAds(activity)
                }
            }
        }

        /** Requests sent before the gate opened were dropped: rebuild the screen to send them. */
        private fun reloadAds(activity: Activity) {
            if (!remoteAds.isAdsEnable || AppPurchase.getInstance().isPurchased()) return
            if (activity.isFinishing || activity.isDestroyed) return
            activity.recreate()
        }

        private fun stop() {
            isRestoring = false
            application.unregisterActivityLifecycleCallbacks(this)
        }

        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
