package com.ag.sampleadsfirstflow.ads.interstitial

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.ads.control.ads.AzAds
import com.ads.control.ads.hasAnyInterstitialReady
import com.ads.control.ads.isInterstitialReady
import com.ads.control.ads.pollInterstitialAd
import com.ads.control.ads.pollInterstitialAdAny
import com.ads.control.ads.pollInterstitialAdAwait
import com.ads.control.ads.preloadInterstitial
import com.ads.control.ads.showInterstitial
import com.ads.control.ads.wrapper.InterstitialAdEvent
import com.ads.control.billing.AppPurchase
import com.ads.control.helper.interstitial.preload.InterstitialAdUnit
import com.ag.sampleadsfirstflow.ads.interstitial.InterstitialAdManager.lastTimeInterstitialShow
import com.ag.sampleadsfirstflow.databinding.DialogLoadingBinding
import com.ag.sampleadsfirstflow.flow.AdRemoteKeys
import com.ag.sampleadsfirstflow.remoteconfig.remoteAds
import com.ag.sampleadsfirstflow.utils.network.isInternetAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.getValue


class InterstitialAdsWrapper(
    private val config: InterstitialPlacement,
) {
    companion object {
        const val TIME_WAIT_INTER_LOAD = 5000L
    }

    private var interDialog: DialogLoading? = null
    private var currentStepInter = 1
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var loadJob: Job? = null
    private val showType by lazy {
        when {
            config.timeInterval() > 0 -> InterShowType.INTERVAL
            else -> InterShowType.NONE
        }
    }

    private fun isAdsReady(): Boolean = when (config.showMode) {
        InterShowSource.LIST ->
            AzAds.getInstance().isInterstitialReady(config.units(), config.configKey)

        InterShowSource.STORE_ANY ->
            AzAds.getInstance().hasAnyInterstitialReady(config.configKey)
    }

    fun resetConfig() {
        lastTimeInterstitialShow = 0
        currentStepInter = 1
    }

    fun updateTimeShowInter() {
        lastTimeInterstitialShow = System.currentTimeMillis()
    }

    fun preloadAd(context: Context) {
        if (context.isInternetAvailable()
            && config.canShowAds()
            && !AppPurchase.getInstance().isPurchased()
        ) {
            AzAds.getInstance()
                .preloadInterstitial(context, config.units(), config.configKey)
        }
    }

    fun showAd(
        activity: Activity,
        shouldReloadAds: Boolean = false,
        onAdsClose: () -> Unit = {},
        onNextAction: () -> Unit = {},
    ) {
        when (showType) {
            InterShowType.INTERVAL -> showInterInterval(
                activity,
                shouldReloadAds,
                onAdsClose = onAdsClose,
                onNextAction
            )

            InterShowType.NONE -> showInterNone(
                activity,
                shouldReloadAds,
                onAdsClose = onAdsClose,
                onNextAction
            )
        }
    }

    fun loadAnShowInter(
        activity: Activity?,
        onNextAction: () -> Unit,
    ) {
        loadJob?.cancel()
        interDialog?.dismiss()
        interDialog = null

        if (activity == null || activity.isFinishing || activity.isDestroyed || !config.canShowAds() || config.units().isEmpty()) {
            onNextAction()
            return
        }
        activity.let { activity ->
            if (!isAdsReady()
                && activity.isInternetAvailable()
                && !AppPurchase.getInstance().isPurchased()
            ) {
                interDialog = DialogLoading(activity)
                interDialog?.show()
                loadJob = scope.launch {
                    preloadAd(activity)
                    val loaded = AzAds.getInstance().pollInterstitialAdAwait(
                        units = config.units(),
                        timeoutMs = TIME_WAIT_INTER_LOAD,
                        fallbackAny = false,
                        configKey = config.configKey
                    )
                    interDialog?.dismiss()
                    interDialog = null
                    if (loaded == null) {
                        onNextAction()
                        return@launch
                    }
                    AzAds.getInstance().showInterstitial(
                        activity,
                        loaded,
                        onNextAction = { onNextAction() },
                        onResult = { event ->
                            if (event is InterstitialAdEvent.Dismissed) {
                                lastTimeInterstitialShow = System.currentTimeMillis()
                            }
                        },
                    )
                }
            } else {
                val ad = AzAds.getInstance()
                    .pollInterstitialAd(config.units(), configKey = config.configKey)
                if (ad == null) {
                    onNextAction()
                    return@let
                }
                AzAds.getInstance().showInterstitial(
                    activity,
                    ad,
                    onNextAction = { onNextAction() },
                    onResult = { event ->
                        if (event is InterstitialAdEvent.Dismissed) {
                            lastTimeInterstitialShow = System.currentTimeMillis()
                        }
                    },
                )
            }
        }
    }

    private fun showInterInterval(
        activity: Activity,
        shouldReloadAds: Boolean = false,
        onAdsClose: () -> Unit = {},
        onNextAction: () -> Unit = {},
    ) {
        if (canShowAdsInterval() || canShowAdsStepInterval()) {
            showFromStore(activity, shouldReloadAds, onAdsClose, onNextAction)
        } else {
            onNextAction()
        }
        currentStepInter++
    }

    private fun showInterNone(
        activity: Activity,
        shouldReloadAds: Boolean = false,
        onAdsClose: () -> Unit = {},
        onNextAction: () -> Unit = {},
    ) {
        if (canShowAdsStep()) {
            showFromStore(activity, shouldReloadAds, onAdsClose = onAdsClose, onNextAction)
        } else {
            onNextAction()
        }
        currentStepInter++
    }

    private fun showFromStore(
        activity: Activity,
        shouldReloadAds: Boolean,
        onAdsClose: () -> Unit = {},
        onNextAction: () -> Unit,
    ) {
        val ad = when (config.showMode) {
            InterShowSource.LIST ->
                AzAds.getInstance().pollInterstitialAd(config.units(), configKey = config.configKey)

            InterShowSource.STORE_ANY ->
                AzAds.getInstance().pollInterstitialAdAny(config.configKey)
        }
        if (ad == null) {
            onNextAction()
            return
        }
        AzAds.getInstance().showInterstitial(
            activity,
            ad,
            onNextAction = { onNextAction() },
            onResult = { event ->
                if (event is InterstitialAdEvent.Dismissed) {
                    lastTimeInterstitialShow = System.currentTimeMillis()
                    onAdsClose()
                    if (shouldReloadAds) preloadAd(activity)
                }
            },
        )
    }

    private fun canShowAdsInterval(): Boolean {
        val timeInterval = System.currentTimeMillis() - lastTimeInterstitialShow
        return timeInterval > config.timeInterval() && isAdsReady()
    }

    private fun canShowAdsStepInterval(): Boolean {
        return if (config.timeSteps().isEmpty()) {
            false
        } else {
            config.timeSteps().contains(currentStepInter) && isAdsReady()
        }
    }

    private fun canShowAdsStep(): Boolean {
        return if (config.timeSteps().isEmpty() && isAdsReady()) {
            true
        } else {
            config.timeSteps().contains(currentStepInter) && isAdsReady()
        }
    }

    private class DialogLoading(context: Context) : Dialog(context) {
        private val binding: DialogLoadingBinding by lazy {
            DialogLoadingBinding.inflate(
                LayoutInflater.from(context)
            )
        }

        private fun initialize() {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setGravity(Gravity.CENTER)
            window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContentView(binding.root)
            initialize()
            setCancelable(false)
            this.setCanceledOnTouchOutside(false)
        }

        override fun show() {
            val activity = context as? Activity
            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                return
            }
            try {
                if (isShowing) {
                    dismiss()
                }
                super.show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        override fun dismiss() {
            try {
                super.dismiss()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

enum class InterShowType {
    INTERVAL,
    NONE
}

/** Nguồn chọn ad lúc show. */
enum class InterShowSource {
    /** Best-weight trong list riêng của placement. */
    LIST,

    /** Best-weight trên toàn store, bất kể placement. */
    STORE_ANY,
}

enum class InterstitialPlacement(
    val configKey: String,
    val units: () -> List<InterstitialAdUnit>,
    val canShowAds: () -> Boolean,
    val timeInterval: () -> Long,
    val timeSteps: () -> List<Int>,
    val showMode: InterShowSource = InterShowSource.LIST,
) {
    INTER_ALL(
        configKey = AdRemoteKeys.INTER_ALL,
        units = {
            remoteAds.adInterAllConfig.listAds
                .filter { it.enableAd }
                .map { InterstitialAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adInterAllConfig.enable },
        timeInterval = { remoteAds.adInterAllConfig.timeInterval },
        timeSteps = { remoteAds.adInterAllConfig.timeSteps },
    ),
    INTER_ONBOARDING(
        configKey = AdRemoteKeys.INTER_ONBOARDING,
        units = {
            remoteAds.adInterOnboardingConfig.listAds
                .filter { it.enableAd }
                .map { InterstitialAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adInterOnboardingConfig.enable },
        timeInterval = { remoteAds.adInterOnboardingConfig.timeInterval },
        timeSteps = { remoteAds.adInterOnboardingConfig.timeSteps },
    ),
    INTER_AFTER_WELCOME2(
        configKey = AdRemoteKeys.INTER_WELCOME_DUP,
        units = {
            remoteAds.adInterWelComeDupConfig.listAds
                .filter { it.enableAd }
                .map { InterstitialAdUnit(it.adUnit, it.weight) }
        },
        canShowAds = { remoteAds.adInterWelComeDupConfig.enable },
        timeInterval = { remoteAds.adInterWelComeDupConfig.timeInterval },
        timeSteps = { remoteAds.adInterWelComeDupConfig.timeSteps },
    ),
    ;
}

fun Activity.runAfterResumed(action: () -> Unit) {
    val appCompatActivity = this as? AppCompatActivity
    if (appCompatActivity == null) {
        action()
        return
    }
    if (appCompatActivity.isFinishing || appCompatActivity.isDestroyed) return
    if (appCompatActivity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
        !appCompatActivity.supportFragmentManager.isStateSaved
    ) {
        action()
        return
    }
    appCompatActivity.lifecycle.addObserver(object : LifecycleEventObserver {
        override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
            if (event == Lifecycle.Event.ON_RESUME &&
                !appCompatActivity.isFinishing &&
                !appCompatActivity.isDestroyed &&
                !appCompatActivity.supportFragmentManager.isStateSaved
            ) {
                appCompatActivity.lifecycle.removeObserver(this)
                action()
            } else if (event == Lifecycle.Event.ON_DESTROY) {
                appCompatActivity.lifecycle.removeObserver(this)
            }
        }
    })
}
