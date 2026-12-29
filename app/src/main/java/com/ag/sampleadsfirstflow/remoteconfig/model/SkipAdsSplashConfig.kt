package com.ag.sampleadsfirstflow.remoteconfig.model

import com.google.gson.annotations.SerializedName

data class SkipAdsSplashConfig(
    @SerializedName("enable")
    val enable: Boolean,
    @SerializedName("timeout_ms")
    val timeoutMs: Long,
) {
    companion object {
        fun default(): SkipAdsSplashConfig {
            return SkipAdsSplashConfig(
                enable = true,
                timeoutMs = 5000,
            )
        }
    }
}
