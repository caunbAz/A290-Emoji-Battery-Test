package com.ag.sampleadsfirstflow.remoteconfig

import com.ag.sampleadsfirstflow.remoteconfig.config.RemoteAdsConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AdsSwitchTest {
    private val config = RemoteAdsConfiguration.getInstance()

    @Test
    fun `granted consent opens the gate only when the switch is on`() {
        config.canRequestAdsProvider = { true }
        assertEquals(RemoteAdsConfiguration.IS_ADS_ON, config.canRequestAds)
    }

    @Test
    fun `missing consent keeps the gate closed`() {
        config.canRequestAdsProvider = { false }
        assertFalse(config.canRequestAds)
    }

    @Test
    fun `ads stay off even when consent is granted`() {
        config.canRequestAdsProvider = { true }
        assertFalse(config.isAdsEnable)
    }
}
