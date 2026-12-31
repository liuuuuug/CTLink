package com.mcarplay.app.airplay

import com.mcarplay.app.iap2.Iap2SenderSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 会话级 SETUP 报文体的回归保护。
 *
 * WinPlay（2026-10-19 实测）按「用户选中的 iPhone 蓝牙地址」过滤会话，
 * 报文体里的 deviceID 对不上直接 403——曾用 catplay 的写死假值
 * ff:ee:dd:cc:bb:aa，表象是连上约 45 秒后自动断开（接收端等视频超时）。
 */
class SessionSetupBodyTest {
    private fun client() =
        AirPlayClient(
            Iap2SenderSession.CarPlayEndpoint(
                ssid = "DESKTOP-43KNTO6",
                passphrase = "secret",
                channel = 0,
                securityType = 2,
                airPlayPort = 17000,
                deviceIdentifier = null,
                publicKey = null,
                sourceVersion = null,
                ipAddresses = listOf("192.168.137.1"),
            ),
            log = {},
        )

    @Test
    fun deviceIdIsCarriedVerbatimIntoSetupBody() {
        val body = client().buildSessionSetupBody("10:C1:97:1A:C7:44", timingPort = 35449)
        val root = BinaryPlist.parse(body) as Map<*, *>
        assertEquals("10:C1:97:1A:C7:44", root["deviceID"])
    }

    /** 艾瑞泽 8：真 iPhone 在 macAddress 填自己的 Wi-Fi 地址，车机按它匹配热点终端（2026-11-02）。 */
    @Test
    fun macAddressDefaultsToPlaceholderAndCarriesRealWifiAddress() {
        val placeholder = BinaryPlist.parse(client().buildSessionSetupBody("10:C1:97:1A:C7:44", timingPort = 35449)) as Map<*, *>
        assertEquals("aa:bb:cc:dd:ee:ff", placeholder["macAddress"])
        val real =
            BinaryPlist.parse(
                client().buildSessionSetupBody("10:C1:97:1A:C7:44", timingPort = 35449, macAddress = "c2:11:22:33:44:55"),
            ) as Map<*, *>
        assertEquals("c2:11:22:33:44:55", real["macAddress"])
    }

    @Test
    fun deviceIdIsNotTheCatplayPlaceholder() {
        val body = client().buildSessionSetupBody("10:C1:97:1A:C7:44", timingPort = 35449)
        val root = BinaryPlist.parse(body) as Map<*, *>
        assertNotEquals("ff:ee:dd:cc:bb:aa", root["deviceID"])
    }

    @Test
    fun bodyKeepsTheFieldsReceiversNegotiateOn() {
        val port = 35449
        val body = client().buildSessionSetupBody("10:C1:97:1A:C7:44", port)
        val root = BinaryPlist.parse(body) as Map<*, *>
        // timingPort 是媒体时钟同步入口；features 决定 enabledFeatures（缺失即视频管线不启用）
        assertEquals(port.toLong(), root["timingPort"])
        val features = root["features"] as List<*>
        assertTrue(features.contains("viewAreas"))
        assertTrue(features.contains("h.264Level5.1"))
        assertTrue(features.contains("videoPlayback"))
        // 视频发送路径固定为 AVC/H.264 avcC；默认不得协商未实现的 HEVC。
        assertFalse(features.contains("hevc"))
        assertEquals(true, root["keepAliveLowPower"])
    }

    @Test
    fun mainBufferedOfferCanBeWithdrawnForReceiversWithoutBufferedAudio() {
        val defaultFeatures =
            BinaryPlist.parse(
                client().buildSessionSetupBody("10:C1:97:1A:C7:44", 35449),
            ) as Map<*, *>
        assertTrue((defaultFeatures["features"] as List<*>).contains("mainBuffered"))

        val withoutBuffered =
            BinaryPlist.parse(
                client().buildSessionSetupBody(
                    "10:C1:97:1A:C7:44",
                    35449,
                    includeMainBuffered = false,
                ),
            ) as Map<*, *>
        val features = withoutBuffered["features"] as List<*>
        assertFalse(features.contains("mainBuffered"))
        assertTrue("其余能力不得被误删", features.contains("viewAreas"))
        assertFalse("默认不提议未实现的 HEVC", features.contains("hevc"))
    }

    @Test
    fun hevcOfferRequiresExplicitOptIn() {
        val explicitHevc =
            BinaryPlist.parse(
                client().buildSessionSetupBody(
                    "10:C1:97:1A:C7:44",
                    35449,
                    includeHevc = true,
                ),
            ) as Map<*, *>
        val explicitFeatures = explicitHevc["features"] as List<*>
        assertTrue("只有显式打开时才保留未来 HEVC 输出路径", explicitFeatures.contains("hevc"))
        assertTrue("H.264 能力必须始终保留", explicitFeatures.contains("h.264Level5.1"))

        val defaultFeatures =
            BinaryPlist.parse(
                client().buildSessionSetupBody("10:C1:97:1A:C7:44", 35449),
            ) as Map<*, *>
        val features = defaultFeatures["features"] as List<*>
        assertFalse(features.contains("hevc"))
        assertTrue("H.264 能力必须保留", features.contains("h.264Level5.1"))
        assertTrue("其它通用能力不得被误删", features.contains("viewAreas"))
        assertTrue("默认仍提议 mainBuffered", features.contains("mainBuffered"))

        val h264OnlyWithoutBuffered =
            BinaryPlist.parse(
                client().buildSessionSetupBody(
                    "10:C1:97:1A:C7:44",
                    35449,
                    includeMainBuffered = false,
                ),
            ) as Map<*, *>
        val h264OnlyFeatures = h264OnlyWithoutBuffered["features"] as List<*>
        assertFalse(h264OnlyFeatures.contains("hevc"))
        assertFalse(h264OnlyFeatures.contains("mainBuffered"))
        assertTrue(h264OnlyFeatures.contains("h.264Level5.1"))
        assertTrue(h264OnlyFeatures.contains("viewAreas"))
    }

    /**
     * 未配对（et=NONE）会话必须显式带 `et=1`（catplay `AirPlayEncryptionType::NONE`）。
     * pre-HomeKit 老车机只认明文会话；缺这个键时严格接收端会把它当成
     * 「声明加密但没有密钥」而拒绝。
     */
    @Test
    fun unpairedSessionDeclaresEtNone() {
        val root =
            BinaryPlist.parse(
                client().buildSessionSetupBody("10:C1:97:1A:C7:44", 35449, encrypted = false),
            ) as Map<*, *>
        assertEquals(1L, root["et"])
        assertEquals(false, root["updateSessionRequest"])
    }

    @Test
    fun pairedSessionOmitsEt() {
        val root =
            BinaryPlist.parse(
                client().buildSessionSetupBody("10:C1:97:1A:C7:44", 35449, encrypted = true),
            ) as Map<*, *>
        assertNull(root["et"])
    }

    /** CT5 单变量实验：视频单流 SETUP 不提议 mainBuffered/hevc/iAPChannel 等音频或缓冲能力。 */
    @Test
    fun ct5VideoOnlyProbeKeepsOnlyVideoFeatures() {
        val root =
            BinaryPlist.parse(
                client().buildSessionSetupBody("10:C1:97:1A:C7:44", 35449, videoOnly = true),
            ) as Map<*, *>
        val features = root["features"] as List<*>
        assertEquals(
            listOf("uiContext", "viewAreas", "cornerMasks", "focusTransfer", "h.264Level5.1", "sessionManagement", "videoPlayback"),
            features,
        )
        assertFalse(features.contains("mainBuffered"))
        assertFalse(features.contains("hevc"))
        assertFalse(features.contains("iAPChannel"))
    }

    /** 自动重试只允许改 macAddress：sessionUUID 等差量必须逐字节一致，排除多变量干扰。 */
    @Test
    fun autoRetryReusesEveryFieldExceptMacAddress() {
        val c = client()
        val first =
            BinaryPlist.parse(
                c.buildSessionSetupBody(
                    "10:C1:97:1A:C7:44",
                    35449,
                    macAddress = "c2:11:22:33:44:55",
                    sessionUuid = "11111111-2222-3333-4444-555555555555",
                    sessionCorrelationUuid = "66666666-7777-8888-9999-AAAAAAAAAAAA",
                ),
            ) as Map<*, *>
        val second =
            BinaryPlist.parse(
                c.buildSessionSetupBody(
                    "10:C1:97:1A:C7:44",
                    35449,
                    macAddress = "aa:bb:cc:dd:ee:ff",
                    sessionUuid = "11111111-2222-3333-4444-555555555555",
                    sessionCorrelationUuid = "66666666-7777-8888-9999-AAAAAAAAAAAA",
                ),
            ) as Map<*, *>
        assertEquals("c2:11:22:33:44:55", first["macAddress"])
        assertEquals("aa:bb:cc:dd:ee:ff", second["macAddress"])
        assertEquals("11111111-2222-3333-4444-555555555555", second["sessionUUID"])
        assertEquals("66666666-7777-8888-9999-AAAAAAAAAAAA", second["sessionCorrelationUUID"])
        val differing = first.keys.filter { it != "macAddress" && first[it] != second[it] }
        assertEquals(emptyList<String>(), differing)
    }
}
