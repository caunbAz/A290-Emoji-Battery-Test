package com.ag.sampleadsfirstflow

import android.app.Application
import android.content.pm.PackageManager
import com.ads.control.admob.Admob
import com.ads.control.admob.AdsConsentManager
import com.ads.control.admob.AppOpenManager
import com.ads.control.ads.AzAds
import com.ads.control.config.AdjustConfig
import com.ads.control.config.AppsflyerConfig
import com.ads.control.config.AzConfig
import com.ads.control.config.TaichiConfig
import com.ads.control.core.AzCore
import com.ads.control.core.AzCoreConfig
import com.ads.control.util.AppLogger
import com.ag.sampleadsfirstflow.ads.AdsBootstrap
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.di.appModule
import com.ag.sampleadsfirstflow.di.viewModelModule
import com.ag.sampleadsfirstflow.notification.lockscreen.NotifyLockScreenActivity
import com.ag.sampleadsfirstflow.remoteconfig.RemoteInitializer
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.ui.splash.NativeSplashActivity
import com.ag.sampleadsfirstflow.ui.splash.SplashActivity
import com.ag.sampleadsfirstflow.utils.HeadUpNotificationManager
import com.ag.sampleadsfirstflow.utils.Language
import com.google.firebase.FirebaseApp
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@MyApplication)
            modules(
                listOf(
                    appModule,
                    viewModelModule,
                )
            )
        }
        Language.initDeviceLanguage()
        FirebaseApp.initializeApp(this)
        RemoteInitializer.init(this)
        remoteAds.canRequestAdsProvider = {
            AdsConsentManager.getInstance(this).canRequestAds
        }
        RemoteInitializer.startFetch(BuildConfig.build_debug)
        initAds()
        AdsBootstrap.restoreAfterProcessRestore(this)
        if (BuildConfig.ENABLE_HEADUP_NOTIFICATION) {
            HeadUpNotificationManager.register(this)
        }
    }
    private fun initAds() {
        // AzCore must be initialized before AzAds.
        val coreConfig = AzCoreConfig()
        coreConfig.isDev = BuildConfig.build_debug
        coreConfig.adjust = AdjustConfig(true, "zzzzzzzzzzzzz")
        coreConfig.appsflyer = AppsflyerConfig(false, "")
        coreConfig.taichi = TaichiConfig(true)
        AzCore.init(this, coreConfig)

        val azConfig = AzConfig()
        azConfig.testDevices = listOf("C01E9C6F78D783B443CEA36BFBCBB212")
        val appInfo = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
        val appAdId = appInfo.metaData?.getString("com.google.android.gms.ads.APPLICATION_ID")
        azConfig.appAdId = appAdId?.ifEmpty { "ca-app-pub-3940256099942544~3347511713" }
        AzAds.getInstance().init(this, azConfig)

        AzAds.getInstance().isShowMessageTester = true
        NativePlacement.registerForTester()
        AppOpenManager.getInstance().disableAppResumeWithActivity(SplashActivity::class.java)
        AppOpenManager.getInstance().disableAppResumeWithActivity(NativeSplashActivity::class.java)
        AppOpenManager.getInstance().disableAppResumeWithActivity(NotifyLockScreenActivity::class.java)
        Admob.getInstance().setOpenActivityAfterShowInterAds(true)
        // Coming back from an ad click must not trigger the App Open resume ad.
        Admob.getInstance().setDisableAdResumeWhenClickAds(true)
        AppLogger.isEnabled = BuildConfig.build_debug
    }
}
