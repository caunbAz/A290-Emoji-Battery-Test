package com.ag.sampleadsfirstflow.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.ads.control.admob.AppOpenManager
import com.ag.sampleadsfirstflow.R
import com.ag.sampleadsfirstflow.ads.banner.BannerAdWrapper
import com.ag.sampleadsfirstflow.ads.banner.BannerPlacement
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager
import com.ag.sampleadsfirstflow.ads.native.NativeAdsWrapper
import com.ag.sampleadsfirstflow.ads.native.NativePlacement
import com.ag.sampleadsfirstflow.ads.reward.RewardAdManager
import com.ag.sampleadsfirstflow.base.BaseActivity
import com.ag.sampleadsfirstflow.databinding.ActivityMainBinding
import com.ag.sampleadsfirstflow.remoteconfig.analytics.Analytics
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.az.inappupdate.AppUpdate
import com.az.inappupdate.AppUpdateManager

class MainActivity : BaseActivity<ActivityMainBinding>() {
    private var isCheckedUpdate = false
    private val notificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean -> }

    private val bannerAdsWrapper by lazy {
        BannerAdWrapper(
            activity = this,
            config = BannerPlacement.BANNER_ALL,
            lifecycleOwner = this,
            adContainer = { binding.flBanner }
        )
    }

    private val nativeAdsWrapper by lazy {
        NativeAdsWrapper(
            activity = this,
            config = NativePlacement.HOME,
            lifecycleOwner = this,
            adContainer = { binding.flNativeAd },
            shimmerView = { binding.shimmerAd.shimmerContainerNative }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (preferenceHelper.isUfo()) {
            Analytics.track("ufo_home")
        }
    }

    override fun inflateBinding(layoutInflater: LayoutInflater): ActivityMainBinding {
        return ActivityMainBinding.inflate(layoutInflater)
    }

    override fun updateUI(savedInstanceState: Bundle?) {
        checkUpdate()
        binding.btnNextScreen.setOnClickListener {
            InterstitialAdManager.showInterAll(this) {
                Toast.makeText(this, "Next Screen", Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnReward.setOnClickListener {
            RewardAdManager.showRewardAll(
                activity = this,
                onNextAction = {
                    Toast.makeText(this, "You have received the reward.", Toast.LENGTH_SHORT).show()
                },
                onAdNotReady = {
                    Toast.makeText(this, "Ad Not Ready, please wait ad loading", Toast.LENGTH_SHORT).show()
                    RewardAdManager.loadRewardAll(this)
                }
            )
        }

        requestNotificationPermission()
    }

    @SuppressLint("InlinedApi")
    private fun requestNotificationPermission() {
        if (!isNotificationGranted()) {
            AppOpenManager.getInstance().disableAdResumeByClickAction()
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun loadAd() {
        super.loadAd()
        InterstitialAdManager.loadInterAll(this)
        RewardAdManager.loadRewardAll(this)
        bannerAdsWrapper.setupBannerAd("banner_home")
        bannerAdsWrapper.setAutoReload(
            enabled = true,
            intervalSeconds = 5000
        )
        bannerAdsWrapper.requestAds()

        nativeAdsWrapper.setupNativeAd("native_home") {
            findViewById<View>(R.id.ctlRoot).setBackgroundResource(R.drawable.bg_native_ads)
            findViewById<View>(R.id.ad_call_to_action).setBackgroundResource(R.drawable.bg_button_gradient)
        }
        nativeAdsWrapper.requestAds()
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AppUpdate.REQ_CODE_VERSION_UPDATE) {
            when {
                resultCode == Activity.RESULT_OK -> {
                    AppOpenManager.getInstance().disableAppResume()
                }

                AppUpdateManager.getInstance(this)
                    .getStyleUpdate() == AppUpdateManager.STYLE_FORCE_UPDATE
                    -> {
                    AppOpenManager.getInstance().disableAppResume()
                }

                remoteAds.appOpenAdConfig.enable -> {
                    AppOpenManager.getInstance().enableAppResume()
                }
            }
            AppUpdateManager.getInstance(this).onCheckResultUpdate(requestCode, resultCode) {
                if (it) {
                    AppOpenManager.getInstance().disableAppResume()
                }
            }
        }
    }

    private fun checkUpdate() {
        if (!isCheckedUpdate) {
            isCheckedUpdate = true
            AppUpdateManager.getInstance(this).checkUpdateApp(this) {
                if (it) {
                    AppOpenManager.getInstance().disableAppResume()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppUpdateManager.getInstance(this).checkNewAppVersionState(this)
    }

    private fun isNotificationGranted(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }

        return true
    }

}
