package com.ag.sampleadsfirstflow.remoteconfig.config

import com.ag.sampleadsfirstflow.remoteconfig.BaseRemoteConfiguration
import com.ag.sampleadsfirstflow.remoteconfig.model.language.LanguageLoading
import com.ag.sampleadsfirstflow.remoteconfig.model.native_full.NativeFullConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.RatingConfig
import com.ag.sampleadsfirstflow.remoteconfig.model.emoji.EmojiAssetConfig
import com.google.gson.Gson

class RemoteLogicConfiguration private constructor() : BaseRemoteConfiguration() {
    private val gson = Gson()
    override fun getPreferencesName(): String {
        return PREFS_NAME
    }

    override fun sync(remoteConfig: FirebaseRemoteConfig) {
        remoteConfig.saveToLocal(InAppUpdate)
        remoteConfig.saveToLocal(TimesShowUpdate)
        remoteConfig.saveToLocal(LanguageLoadingConfig)
        remoteConfig.saveToLocal(NativeFullSplashConfig)
        remoteConfig.saveToLocal(NativeFullOnb1Config)
        remoteConfig.saveToLocal(NativeFullOnb2Config)
        remoteConfig.saveToLocal(TimeTurnOverAds)
        remoteConfig.saveToLocal(NativeFullInterSplash)
        remoteConfig.saveToLocal(NativeFullInterHome)
        remoteConfig.saveToLocal(NativeFullLangNext)
        remoteConfig.saveToLocal(ReopenLanguage)
        remoteConfig.saveToLocal(ReopenOnboarding)
        remoteConfig.saveToLocal(ReopenWelcome)
        remoteConfig.saveToLocal(LanguageDownLoadingConfig)
        remoteConfig.saveToLocal(FlowAppLanguage)
        remoteConfig.saveToLocal(EmojiAssets)
        remoteConfig.saveToLocal(Rating)
    }


    private data object TimeTurnOverAds : RemoteKeys.LongKey("time_turnover_ads", 3000)
    private data object NativeFullInterSplash : RemoteKeys.StringKey(
        "N500_config_2",
        Gson().toJson(NativeFullConfig.defaultFullInterSplash())
    )
    private data object NativeFullInterHome : RemoteKeys.StringKey(
        "N501_config_2",
        Gson().toJson(NativeFullConfig.defaultFullInterHome())
    )
    private data object NativeFullLangNext : RemoteKeys.StringKey(
        "N502_config_2",
        Gson().toJson(NativeFullConfig.defaultFullLangNext())
    )
    private data object ReopenLanguage : RemoteKeys.BooleanKey("reopen_language", false)
    private data object ReopenOnboarding : RemoteKeys.BooleanKey("reopen_onboarding", false)
    private data object ReopenWelcome : RemoteKeys.BooleanKey("reopen_welcome", false)
    private data object FlowAppLanguage: RemoteKeys.LongKey("flow_app_language", 1)
    val flowAppLanguage  : Int get() = FlowAppLanguage.get().toInt()
    val fullAfterInterSplashConfig: NativeFullConfig
        get() = gson.fromJsonConfig(NativeFullInterSplash, NativeFullConfig.defaultFullInterSplash())

    val fullAfterInterHomeConfig: NativeFullConfig
        get() = gson.fromJsonConfig(NativeFullInterHome, NativeFullConfig.defaultFullInterHome())

    val fullAfterLanguageConfig: NativeFullConfig
        get() = gson.fromJsonConfig(NativeFullLangNext, NativeFullConfig.defaultFullLangNext())

    val reopenLanguage: Boolean get() = ReopenLanguage.get()
    val reopenOnboarding: Boolean get() = ReopenOnboarding.get()
    val reopenWelcome: Boolean get() = ReopenWelcome.get()

    private data object InAppUpdate : RemoteKeys.StringKey("update_app", "off_pop_up_update")
    private data object TimesShowUpdate : RemoteKeys.LongKey("update_app_times", 3)

    val inAppUpdate: String get() = InAppUpdate.get()
    val timesShowUpdate: Int get() = TimesShowUpdate.get().toInt()

    private data object LanguageLoadingConfig : RemoteKeys.StringKey(
        "language_loading_config",
        Gson().toJson(LanguageLoading.defaultLoading())
    )
    private data object LanguageDownLoadingConfig : RemoteKeys.StringKey(
        "language_downloading_config",
        Gson().toJson(LanguageLoading.defaultDownloading())
    )

    private data object NativeFullSplashConfig : RemoteKeys.StringKey(
        "N106_config_2",
        Gson().toJson(NativeFullConfig.defaultSplash())
    )

    private data object NativeFullOnb1Config : RemoteKeys.StringKey(
        "N107_config_2",
        Gson().toJson(NativeFullConfig.defaultFull1())
    )

    private data object NativeFullOnb2Config : RemoteKeys.StringKey(
        "N108_config_2",
        Gson().toJson(NativeFullConfig.defaultFull2())
    )

    val languageDownloadingConfig: LanguageLoading
        get() = gson.fromJsonConfig(LanguageDownLoadingConfig, LanguageLoading.defaultDownloading())
    val languageLoadingConfig: LanguageLoading
        get() = gson.fromJsonConfig(LanguageLoadingConfig, LanguageLoading.defaultLoading())

    val nativeFullSplashConfig: NativeFullConfig
        get() = gson.fromJsonConfig(NativeFullSplashConfig, NativeFullConfig.defaultSplash())

    val nativeFullOnb1Config: NativeFullConfig
        get() = gson.fromJsonConfig(NativeFullOnb1Config, NativeFullConfig.defaultFull1())

    val nativeFullOnb2Config: NativeFullConfig
        get() = gson.fromJsonConfig(NativeFullOnb2Config, NativeFullConfig.defaultFull2())

    private data object EmojiAssets : RemoteKeys.StringKey(
        "emoji_assets_config",
        Gson().toJson(EmojiAssetConfig.default())
    )

    private data object Rating : RemoteKeys.StringKey(
        "display_rating",
        Gson().toJson(RatingConfig.defaultRateConfig)
    )

    val emojiAssetConfig: EmojiAssetConfig
        get() = gson.fromJsonConfig(EmojiAssets, EmojiAssetConfig.default())

    val ratingConfig: RatingConfig
        get() = gson.fromJsonConfig(Rating, RatingConfig.defaultRateConfig)

    companion object {
        private const val PREFS_NAME = "remote_config_logic_prefs"

        @Volatile
        private var _instance: RemoteLogicConfiguration? = null

        fun getInstance(): RemoteLogicConfiguration =
            _instance ?: synchronized(this) {
                _instance ?: RemoteLogicConfiguration().also { _instance = it }
            }
    }
}
