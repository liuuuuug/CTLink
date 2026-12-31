package com.mcarplay.app.util

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PhoneIdentityTest {
    @Test
    fun noHardcodedDeviceMacAndForceRetryRefreshesCache() {
        val context: Context = RuntimeEnvironment.getApplication()
        PhoneIdentity.resetCache()
        PhoneIdentity.setManualMac(context, null)
        PhoneIdentity.setConfirmedMac(context, null)

        // 未填写且不回退到任何写死的设备地址
        val initial = PhoneIdentity.resolve(context, forceRetry = true)
        assertEquals(PhoneIdentity.PLACEHOLDER_MAC, initial.mac)
        assertEquals(PhoneIdentity.Source.NONE, initial.source)

        PhoneIdentity.setManualMac(context, "AC:C1:EE:12:34:56")
        val updated = PhoneIdentity.resolve(context, forceRetry = true)
        assertEquals("AC:C1:EE:12:34:56", updated.mac)
        assertEquals(PhoneIdentity.Source.MANUAL, updated.source)

        assertNull(PhoneIdentity.confirmedMac(context))
        PhoneIdentity.setManualMac(context, null)
        PhoneIdentity.resetCache()
    }
}
