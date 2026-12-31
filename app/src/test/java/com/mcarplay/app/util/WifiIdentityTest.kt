package com.mcarplay.app.util

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class WifiIdentityTest {
    @Test
    fun acceptsRandomizedAddressAndRejectsPlaceholders() {
        // 车机热点上看到的随机化地址（本地管理位置位）必须接受，输出小写冒号格式
        assertEquals("c2:11:22:33:44:55", WifiIdentity.normalizeMac("C2-11-22-33-44-55"))
        assertEquals("c2:11:22:33:44:55", WifiIdentity.normalizeMac("c21122334455"))
        assertNull(WifiIdentity.normalizeMac("aa:bb:cc:dd:ee:ff"))
        assertNull(WifiIdentity.normalizeMac("02:00:00:00:00:00"))
        assertNull(WifiIdentity.normalizeMac("01:00:5e:00:00:fb"))
        assertNull(WifiIdentity.normalizeMac("00:00:00:00:00:00"))
        assertNull(WifiIdentity.normalizeMac("zz:11:22:33:44:55"))
        assertNull(WifiIdentity.normalizeMac(""))
    }

    @Test
    fun saveClearAndRejectInvalidWithoutTouchingStoredValue() {
        val context: Context = RuntimeEnvironment.getApplication()
        WifiIdentity.setManualMac(context, null)
        assertNull(WifiIdentity.manualMac(context))

        assertEquals("c2:11:22:33:44:55", WifiIdentity.setManualMac(context, "C2:11:22:33:44:55"))
        assertEquals("c2:11:22:33:44:55", WifiIdentity.manualMac(context))

        // 非法输入返回 null，但不能清掉已保存的值
        assertNull(WifiIdentity.setManualMac(context, "aa:bb:cc:dd:ee:ff"))
        assertEquals("c2:11:22:33:44:55", WifiIdentity.manualMac(context))

        assertNull(WifiIdentity.setManualMac(context, null))
        assertNull(WifiIdentity.manualMac(context))
    }
}
