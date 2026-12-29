package com.ag.sampleadsfirstflow.ui.language

import android.os.Parcelable
import androidx.annotation.StringRes
import kotlinx.parcelize.Parcelize
interface ILangInterface



@Parcelize
data class LanguageItem(
    var code: String,
    var name: String,
    var flagId: Int,
    var isChoose: Boolean = false,
    var isDefault: Boolean = false,
    var isSystemDefault : Boolean = false
): ILangInterface, Parcelable
@Parcelize
data class LanguageGroupItem(
    var code: String,
    var name: String,
    var flagId: Int,
    var isChoose: Boolean = false,
    var isDefault: Boolean = false,
    var groupName: String = "",
    var groupParentName: String = ""
): Parcelable




@Parcelize
data class HeaderItem(
    @param:StringRes val stringId: Int =0
) : ILangInterface, Parcelable
