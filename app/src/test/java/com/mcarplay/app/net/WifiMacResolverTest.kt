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

    /** 自动重试候选链：手动值最前，占位值兜底，SETUP 500 总能换到下一个「只改 macAddress」的候选。 */
    @Test
    fun candidatesEndWithPlaceholderSoRetryAlwaysHasANextValue() {
        val candidates = WifiMacResolver.candidates(null, manualMac = "C2:11:22:33:44:55")
        assertEquals(listOf("c2:11:22:33:44:55", "aa:bb:cc:dd:ee:ff"), candidates.map { it.mac })
        assertEquals(WifiMacResolver.SOURCE_MANUAL, candidates.first().source)
        assertEquals(WifiMacResolver.SOURCE_PLACEHOLDER, candidates.last().source)
    }

    /** 没有任何来源可用时，候选链仍只有占位值一项（不产生空重试）。 */
    @Test
    fun candidatesWithoutAnySourceHoldOnlyThePlaceholder() {
        assertEquals(
            listOf(WifiMacResolver.PLACEHOLDER_MAC),
            WifiMacResolver.candidates(null).map { it.mac },
        )
    }

    /** 候选链去重：手动值与自动值相同时不重复尝试同一个地址。 */
    @Test
    fun candidatesDedupeIdenticalAddresses() {
        val manual = "aa:bb:cc:dd:ee:ff"
        assertEquals(
            listOf(WifiMacResolver.PLACEHOLDER_MAC),
            WifiMacResolver.candidates(null, manualMac = manual).map { it.mac },
        )
    }
}
