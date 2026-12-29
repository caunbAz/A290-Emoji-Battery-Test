package com.ag.sampleadsfirstflow.remoteconfig.model

import com.google.gson.annotations.SerializedName

data class RatingConfig(
    @SerializedName("exit_app_rating_session")
    val exitAppRatingSession: List<Int>
) {
    companion object {
        val defaultRateConfig = RatingConfig(
            exitAppRatingSession = listOf(1,2,3,4,5)
        )
    }
}