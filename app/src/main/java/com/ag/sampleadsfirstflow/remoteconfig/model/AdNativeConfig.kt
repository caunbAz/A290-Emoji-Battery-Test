package com.ag.sampleadsfirstflow.remoteconfig.model

import com.ag.sampleadsfirstflow.remoteconfig.model.type.LayoutNativeType
import com.google.gson.annotations.SerializedName

data class AdNativeConfig(
    @SerializedName("enable")
    val enable: Boolean,
    @SerializedName("type_layout")
    val layout: String,
    @SerializedName("list_ads")
    val listAds: List<AdConfig>,
) {
    companion object {
        fun defaultFullAfterInterSplash(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultFullAfterInterHome(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultFullAfterLanguage(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultSplash(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }
        fun defaultLanguageDownload(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultLanguageSmall(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeSmallCtaRight.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }
        fun defaultLanguageLoading(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultLanguage(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultLanguageDup(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }
        fun defaultLanguageApplying(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/1044960115"
                    ),
                )
            )
        }
        fun defaultLanguageNext(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/1044960115"
                    ),
                )
            )
        }
        fun defaultLanguageDrop(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/1044960115"
                    ),
                )
            )
        }


        fun defaultOnboarding(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultOnboardingFull1(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.Other.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultOnboardingFull2(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.Other.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultFeature(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }

        fun defaultHome(): AdNativeConfig {
            return AdNativeConfig(
                enable = true,
                layout = LayoutNativeType.NativeMediumMediaLeftCtaBottom.type,
                listAds = listOf(
                    AdConfig(
                        enableAd = true,
                        adUnit = "ca-app-pub-3940256099942544/2247696110"
                    ),
                )
            )
        }
    }
}