package com.ag.sampleadsfirstflow.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class FeatureModel(
    @param:DrawableRes val icon: Int,
    @param:StringRes val name: Int,
    var isSelected: Boolean = false,
)
