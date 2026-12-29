package com.ag.sampleadsfirstflow.remoteconfig.config

import com.ag.sampleadsfirstflow.flow.AdRemoteKeys
import com.ag.sampleadsfirstflow.remoteconfig.BaseRemoteConfiguration
import com.ag.sampleadsfirstflow.remoteconfig.model.AdBannerConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.AdInterConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.AdNativeConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.AdRewardConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.app_open.AppOpenAdConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.onboading.OnboardingScreen
import com.ag.sampleadsfirstflow.remoteconfig.model.splash.AdSplashConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.gson.Gson

class RemoteAdsConfiguration private constructor() : BaseRemoteConfiguration() {
    private val gson = Gson()
    override fun getPreferencesName(): String {
        return PREFS_NAME
    }

    override fun sync(remoteConfig: FirebaseRemoteConfig) {
        remoteConfig.saveToLocal(AdsEnable)
        remoteConfig.saveToLocal(MetaCtrLow)

        remoteConfig.saveToLocal(SplashConfig)
        remoteConfig.saveToLocal(NativeSplashConfig)
        remoteConfig.saveToLocal(NativeLanguageLoadingConfig)
        remoteConfig.saveToLocal(NativeLanguageConfig)
        remoteConfig.saveToLocal(NativeLanguageDupConfig)
        remoteConfig.saveToLocal(NativeOnboardingConfig)
        remoteConfig.saveToLocal(OnboardingScreenConfig)
        remoteConfig.saveToLocal(NativeOnboardingFull1Config)
        remoteConfig.saveToLocal(NativeOnboardingFull2Config)
        remoteConfig.saveToLocal(NativeFeatureConfig)
        remoteConfig.saveToLocal(NativeHomeConfig)
        remoteConfig.saveToLocal(InterAllConfig)
        remoteConfig.saveToLocal(BannerAllConfig)
        remoteConfig.saveToLocal(RewardAllConfig)
        remoteConfig.saveToLocal(OpenAdConfig)
        remoteConfig.saveToLocal(TimeLoadDialogResume)
        remoteConfig.saveToLocal(LockscreenSchedulesConfig)

        remoteConfig.saveToLocal(InterOnboardingConfig)
        remoteConfig.saveToLocal(InterAfterWelcomeDup)
        remoteConfig.saveToLocal(NativeFullAfterInterSplashConfig)
        remoteConfig.saveToLocal(NativeFullAfterInterHomeConfig)
        remoteConfig.saveToLocal(NativeFullAfterLanguageConfig)
        remoteConfig.saveToLocal(NativeLanguageSmallConfig)
        remoteConfig.saveToLocal(NativeLanguageDownloadConfig)
        remoteConfig.saveToLocal(NativeLanguageApplyingConfig)
        remoteConfig.saveToLocal(NativeLanguageDropConfig)
        remoteConfig.saveToLocal(NativeLanguageNextConfig)
    }

    private data object AdsEnable : RemoteKeys.BooleanKey(AdRemoteKeys.AD_ENABLE, true)
    private data object MetaCtrLow : RemoteKeys.BooleanKey(AdRemoteKeys.META_CTR_LOW, true)

    private data object OnboardingScreenConfig : RemoteKeys.StringKey(
        AdRemoteKeys.ONBOARDING_CONFIG,
        Gson().toJson(OnboardingScreen.default())
    )

    private data object SplashConfig : RemoteKeys.StringKey(
        AdRemoteKeys.SPLASH_INTER,
        Gson().toJson(AdSplashConfig.defaultSplash()),
    )

    private data object NativeSplashConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_SPLASH,
        Gson().toJson(AdNativeConfig.defaultSplash()),
    )
    private data object NativeLanguageDownloadConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE_DOWNLOAD,
        Gson().toJson(AdNativeConfig.defaultLanguageDownload()),
    )
    private data object NativeLanguageDropConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE_DROP,
        Gson().toJson(AdNativeConfig.defaultLanguageDrop()),
    )
    private data object NativeLanguageApplyingConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE_APPLYING,
        Gson().toJson(AdNativeConfig.defaultLanguageApplying()),
    )
    private data object NativeLanguageNextConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE_NEXT,
        Gson().toJson(AdNativeConfig.defaultLanguageNext()),
    )

    private data object NativeLanguageLoadingConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE_LOADING,
        Gson().toJson(AdNativeConfig.defaultLanguageLoading()),
    )

    private data object NativeLanguageConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE,
        Gson().toJson(AdNativeConfig.defaultLanguage()),
    )

    private data object NativeLanguageDupConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE_DUP,
        Gson().toJson(AdNativeConfig.defaultLanguageDup()),
    )

    private data object NativeOnboardingConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_ONBOARDING,
        Gson().toJson(AdNativeConfig.defaultOnboarding()),
    )

    private data object NativeOnboardingFull1Config : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_ONBOARDING_FULL_1,
        Gson().toJson(AdNativeConfig.defaultOnboardingFull1())
    )

    private data object NativeOnboardingFull2Config : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_ONBOARDING_FULL_2,
        Gson().toJson(AdNativeConfig.defaultOnboardingFull2())
    )

    private data object NativeFeatureConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_FEATURE,
        Gson().toJson(AdNativeConfig.defaultFeature())
    )

    private data object NativeHomeConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_HOME,
        Gson().toJson(AdNativeConfig.defaultHome())
    )

    private data object InterAllConfig : RemoteKeys.StringKey(
        AdRemoteKeys.INTER_ALL,
        Gson().toJson(AdInterConfig.defaultAll()),
    )

    private data object InterOnboardingConfig : RemoteKeys.StringKey(
        AdRemoteKeys.INTER_ONBOARDING,
        Gson().toJson(AdInterConfig.interAfterOnboarding()),
    )

    private data object InterAfterWelcomeDup : RemoteKeys.StringKey(
        AdRemoteKeys.INTER_WELCOME_DUP,
        Gson().toJson(AdInterConfig.interAfterWelcome()),
    )

    private data object BannerAllConfig : RemoteKeys.StringKey(
        AdRemoteKeys.BANNER_ALL,
        Gson().toJson(AdBannerConfig.defaultAll()),
    )

    private data object RewardAllConfig : RemoteKeys.StringKey(
        AdRemoteKeys.REWARD_ALL,
        Gson().toJson(AdRewardConfig.defaultAll())
    )

    private data object OpenAdConfig : RemoteKeys.StringKey(
        AdRemoteKeys.APP_OPEN_RESUME,
        Gson().toJson(AppOpenAdConfig.defaultAll())
    )

    private data object TimeLoadDialogResume :
        RemoteKeys.LongKey(AdRemoteKeys.TIME_LOAD_DIALOG_RESUME, 3000)

    private data object LockscreenSchedulesConfig : RemoteKeys.StringKey(
        AdRemoteKeys.LOCKSCREEN_SCHEDULES,
        "03:00,08:00,13:00,18:00,23:00"
    )

    private data object NativeFullAfterInterSplashConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_FULL_AFTER_INTER_SPLASH,
        Gson().toJson(AdNativeConfig.defaultFullAfterInterSplash())
    )

    private data object NativeFullAfterInterHomeConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_FULL_AFTER_INTER_HOME,
        Gson().toJson(AdNativeConfig.defaultFullAfterInterHome())
    )

    private data object NativeFullAfterLanguageConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_FULL_AFTER_LANGUAGE,
        Gson().toJson(AdNativeConfig.defaultFullAfterLanguage())
    )

    private data object NativeLanguageSmallConfig : RemoteKeys.StringKey(
        AdRemoteKeys.NATIVE_LANGUAGE_SMALL,
        Gson().toJson(AdNativeConfig.defaultLanguageSmall())
    )

    /**
     * UMP gate (AdsConsentManager.canRequestAds), wired in Application.onCreate; until then ads
     * stay allowed.
     */
    @Volatile
    var canRequestAdsProvider: () -> Boolean = { true }

    val canRequestAds: Boolean
        get() = IS_ADS_ON && runCatching { canRequestAdsProvider() }.getOrDefault(false)

    /**
     * Every ad config goes through this. Hard-coded off: the first version ships without ads and
     * remote config must not be able to turn them on. To bring ads back, return
     * `AdsEnable.get() && canRequestAds` (no ad without valid consent) and set [IS_ADS_ON].
     */
    val isAdsEnable: Boolean get() = false
    val metaCtrLow: Boolean get() = MetaCtrLow.get()


    val adNativeLanguageSmallConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeLanguageSmallConfig, AdNativeConfig.defaultLanguageSmall()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adSplashConfig: AdSplashConfig
        get() = gson.fromJsonConfig(SplashConfig, AdSplashConfig.defaultSplash()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeSplashConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeSplashConfig, AdNativeConfig.defaultSplash()) {
            it.copy(enable = it.enable && isAdsEnable)
        }
    val adNativeLanguageLoadingConfig: AdNativeConfig
        get() = gson.fromJsonConfig(
            NativeLanguageLoadingConfig,
            AdNativeConfig.defaultLanguageLoading()
        ) {
            it.copy(enable = it.enable && isAdsEnable)
        }
    val adNativeLanguageDownloadConfig: AdNativeConfig
        get() = gson.fromJsonConfig(
            NativeLanguageDownloadConfig,
            AdNativeConfig.defaultLanguageDownload()
        ) {
            it.copy(enable = it.enable && isAdsEnable)
        }
    val adNativeLanguageApplyingConfig: AdNativeConfig
        get() = gson.fromJsonConfig(
            NativeLanguageApplyingConfig,
            AdNativeConfig.defaultLanguageApplying()
        ) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeLanguageDropConfig: AdNativeConfig
        get() = gson.fromJsonConfig(
            NativeLanguageDropConfig,
            AdNativeConfig.defaultLanguageDrop()
        ) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeLanguageNextConfig: AdNativeConfig
        get() = gson.fromJsonConfig(
            NativeLanguageNextConfig,
            AdNativeConfig.defaultLanguageNext()
        ) {
            it.copy(enable = it.enable && isAdsEnable)
        }


    val adNativeLanguageConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeLanguageConfig, AdNativeConfig.defaultLanguage()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeLanguageDupConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeLanguageDupConfig, AdNativeConfig.defaultLanguageDup()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeOnboardingConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeOnboardingConfig, AdNativeConfig.defaultOnboarding()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeOnboardingFull1Config: AdNativeConfig
        get() = gson.fromJsonConfig(
            NativeOnboardingFull1Config,
            AdNativeConfig.defaultOnboardingFull1()
        ) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeOnboardingFull2Config: AdNativeConfig
        get() = gson.fromJsonConfig(
            NativeOnboardingFull2Config,
            AdNativeConfig.defaultOnboardingFull2()
        ) {
            it.copy(enable = it.enable && isAdsEnable)
        }
    val onboardingScreenConfig: OnboardingScreen
        get() = gson.fromJsonConfig(OnboardingScreenConfig, OnboardingScreen.default()) {
            it.copy(
                isEnableScreen1 = it.isEnableScreen1 && isAdsEnable,
                isEnableScreen2 = it.isEnableScreen2 && isAdsEnable,
                isEnableScreen3 = it.isEnableScreen3 && isAdsEnable,
                isEnableScreen4 = it.isEnableScreen4 && isAdsEnable,
            )
        }

    val adNativeFeatureConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeFeatureConfig, AdNativeConfig.defaultFeature()) {
            it.copy(enable = it.enable && isAdsEnable)
        }
    val adNativeHomeConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeHomeConfig, AdNativeConfig.defaultHome()) {
            it.copy(enable = it.enable && isAdsEnable)
        }
    val adInterAllConfig: AdInterConfig
        get() = gson.fromJsonConfig(InterAllConfig, AdInterConfig.defaultAll()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adInterOnboardingConfig: AdInterConfig
        get() = gson.fromJsonConfig(InterOnboardingConfig, AdInterConfig.interAfterOnboarding()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adInterWelComeDupConfig: AdInterConfig
        get() = gson.fromJsonConfig(InterAfterWelcomeDup, AdInterConfig.interAfterWelcome()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adBannerAllConfig: AdBannerConfig
        get() = gson.fromJsonConfig(BannerAllConfig, AdBannerConfig.defaultAll()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adRewardAllConfig: AdRewardConfig
        get() = gson.fromJsonConfig(RewardAllConfig, AdRewardConfig.defaultAll()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val appOpenAdConfig: AppOpenAdConfig
        get() = gson.fromJsonConfig(OpenAdConfig, AppOpenAdConfig.defaultAll()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    /** Longest time (ms) the welcome dialog waits for the App Open resume ad. */
    val timeLoadDialogResumeMs: Long get() = TimeLoadDialogResume.get()

    val adNativeFullAfterInterSplashConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeFullAfterInterSplashConfig, AdNativeConfig.defaultFullAfterInterSplash()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeFullAfterInterHomeConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeFullAfterInterHomeConfig, AdNativeConfig.defaultFullAfterInterHome()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val adNativeFullAfterLanguageConfig: AdNativeConfig
        get() = gson.fromJsonConfig(NativeFullAfterLanguageConfig, AdNativeConfig.defaultFullAfterLanguage()) {
            it.copy(enable = it.enable && isAdsEnable)
        }

    val lockscreenNotificationSchedules: List<Pair<Int, Int>>
        get() = runCatching {
            LockscreenSchedulesConfig.get()
                .split(",")
                .mapNotNull { timeStr ->
                    val parts = timeStr.trim().split(":")
                    if (parts.size == 2) {
                        val hour = parts[0].toIntOrNull()
                        val minute = parts[1].toIntOrNull()
                        if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                            Pair(hour, minute)
                        } else null
                    } else null
                }
        }.getOrElse { emptyList() }

    companion object {
        /**
         * Switch for the consent form, the ads network init and the ad notice on splash. Separate
         * from [isAdsEnable], which can only be true after consent has been requested.
         */
        const val IS_ADS_ON = false

        private const val PREFS_NAME = "remote_config_ads_prefs"

        @Volatile
        private var _instance: RemoteAdsConfiguration? = null

        fun getInstance(): RemoteAdsConfiguration =
            _instance ?: synchronized(this) {
                _instance ?: RemoteAdsConfiguration().also { _instance = it }
            }
    }
}
