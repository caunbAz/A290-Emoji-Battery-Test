package com.ag.sampleadsfirstflow.remoteconfig.model

import com.google.gson.annotations.SerializedName

data class AdConfig(
    @SerializedName("enable_ad")
    val enableAd: Boolean,
    @SerializedName("adunit")
    val adUnit: String,
    @SerializedName("weight")
    val weight: Float = 0f,
)