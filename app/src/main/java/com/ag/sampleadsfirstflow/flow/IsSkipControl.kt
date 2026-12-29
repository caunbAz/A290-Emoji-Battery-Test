package com.ag.sampleadsfirstflow.flow

import com.ads.control.ads.AzAds
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

object IsSkipControl {
    fun isSkip(): Boolean {
        return AzAds.getInstance().isSkip()
    }
}

/** Runs [block] on [receiver] only when [IsSkipControl.isSkip] is true, otherwise returns null. */
@OptIn(ExperimentalContracts::class)
inline fun <T, R> withIsSkip(receiver: T, block: T.() -> R): R? {
    contract {
        callsInPlace(block, InvocationKind.AT_MOST_ONCE)
    }
    if (!IsSkipControl.isSkip()) return null
    return receiver.block()
}
