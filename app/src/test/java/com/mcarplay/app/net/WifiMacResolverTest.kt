package com.mcarplay.app.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class WifiMacResolverTest {
    /** 车机热点上看到的是随机化地址（本地管理位置位），必须照收。 */
    @Test
    fun acceptsRandomizedAddressFromSysfsText() {
        assertEquals("c2:11:22:33:44:55", WifiMacResolver.parseMac("C2:11:22:33:44:55\n"))
    }

    @Test
    fun rejectsPlaceholderZeroAndMulticast() {
        assertNull(WifiMacResolver.parseMac("02:00:00:00:00:00"))
        assertNull(WifiMacResolver.parseMac("00:00:00:00:00:00"))
        assertNull(WifiMacResolver.parseMac("01:00:5e:00:00:fb"))
        assertNull(WifiMacResolver.parseMac("Shizuku 未连接"))
        assertNull(WifiMacResolver.parseMac(null))
        assertNull(WifiMacResolver.formatMac(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun derivesMacFromEui64LinkLocal() {
        assertEquals("c2:11:22:33:44:55", WifiMacResolver.macFromEui64(InetAddress.getByName("fe80::c011:22ff:fe33:4455")))
    }

    /** RFC 7217 / 随机接口标识的链路本地地址没有 ff:fe，不能硬推。 */
    @Test
    fun ignoresNonEui64AndNonLinkLocal() {
        assertNull(WifiMacResolver.macFromEui64(InetAddress.getByName("fe80::1c3a:9d42:77e1:5b20")))
        assertNull(WifiMacResolver.macFromEui64(InetAddress.getByName("2001:db8::c011:22ff:fe33:4455")))
        assertNull(WifiMacResolver.macFromEui64(InetAddress.getByName("192.168.33.25")))
    }

    /** 手动填写优先于任何自动解析，来源标记为手动填写且算真实来源。 */
    @Test
    fun manualWifiMacWinsOverAutoResolution() {
        val resolved = WifiMacResolver.resolve(null, manualMac = "C2:11:22:33:44:55")
        assertEquals("c2:11:22:33:44:55", resolved?.mac)
        assertEquals(WifiMacResolver.SOURCE_MANUAL, resolved?.source)
        assertTrue(WifiMacResolver.isRealSource(resolved))
    }

    /** 手动填的占位值/非法值一律丢弃，不覆盖自动解析。 */
    @Test
    fun ignoresPlaceholderManualInput() {
        assertNull(WifiMacResolver.resolve(null, manualMac = "aa:bb:cc:dd:ee:ff"))
        assertNull(WifiMacResolver.resolve(null, manualMac = "02:00:00:00:00:00"))
        assertNull(WifiMacResolver.resolve(null, manualMac = "not-a-mac"))
    }

    /** EUI-64 反推值不算真实来源（REAL_WIFI_MAC 单变量的判据）。 */
    @Test
    fun eui64DerivedValueIsNotARealSource() {
        assertFalse(
            WifiMacResolver.isRealSource(WifiMacResolver.Resolved("c2:11:22:33:44:55", WifiMacResolver.SOURCE_EUI64)),
        )
        assertFalse(WifiMacResolver.isRealSource(null))
        assertTrue(WifiMacResolver.isRealSource(WifiMacResolver.Resolved("c2:11:22:33:44:55", WifiMacResolver.SOURCE_SYSFS)))
    }
}
