package com.ag.sampleadsfirstflow.ui.language

import com.ag.sampleadsfirstflow.remoteconfig.remoteLogic

enum class LanguageFlow {
    Flow1, Flow2, Flow3;
    companion object{
        fun getLanguageFlow(flow: Int = remoteLogic.flowAppLanguage): LanguageFlow  = when(flow) {
            3 -> Flow3
            2 -> Flow2
            else -> Flow1
        }
    }
}