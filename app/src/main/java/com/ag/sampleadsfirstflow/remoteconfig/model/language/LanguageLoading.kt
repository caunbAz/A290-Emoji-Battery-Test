package com.ag.sampleadsfirstflow.remoteconfig.model.language

import com.google.gson.annotations.SerializedName

data class LanguageLoading(
    @SerializedName("enable_screen")
    val enableScreen: Boolean,
    @SerializedName("show_time_ms")
    val showTimeMs: Long,
) {
    companion object {
        fun defaultLoading(): LanguageLoading {
            return LanguageLoading(
                enableScreen = true,
                showTimeMs = 2000,
            )
        }
        fun defaultDownloading(): LanguageLoading {
            return LanguageLoading(
                enableScreen = true,
                showTimeMs = 2000,
            )
        }
    }
}