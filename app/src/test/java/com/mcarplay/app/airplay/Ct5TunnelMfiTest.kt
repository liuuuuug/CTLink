package com.mcarplay.app.airplay

import com.mcarplay.app.iap2.Iap2Csm
import com.mcarplay.app.iap2.Iap2LinkEngine
import com.mcarplay.app.iap2.ReceiverProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * CT5 / GM A2LL WiFi 控制通道的 MFi 认证闭环。
 *
 * 现场证据（2026-12-29 175615/180021、2026-12-30 074508/101346）：
 * CT5 WiFi 隧道对 20/32/16B 的 0xAA02 挑战全部静默；仅沿用 RFCOMM 0xAA03 证据
 * 跳过挑战且不发 0xAA05 时，车机全程不下发 0x4157/0x4154/0x4170 订阅，
 * 约 21～30s 后 peer_fin。DroidCar 在同一形态下全静默后补发 0xAA05 并发突发，
 * 由车机后续订阅行为判定。
 *
 * 本测试保证 CT5 必须先尝试真实挑战、无 RFCOMM 证据绝不伪造 0xAA05，
 * 且不影响非 CT5 车机既有的 RFCOMM 证据沿用路径。
 */
class Ct5TunnelMfiTest {
    private fun setup(
        ct5: Boolean,
        inheritFromRfcomm: Boolean = true,
        receiverName: String = "ConfigCapableCar",
    ): VirtualIap2LinkTest.Harness {
        val h = VirtualIap2LinkTest.Harness()
        h.link.setGeneration(ReceiverProfile.LinkGeneration.EVENT_LINK)
        h.link.ct5DeviceStateBurst = ct5
        h.link.requireMfiResponse = true
        h.link.inheritMfiFromRfcomm = { inheritFromRfcomm }
        h.link.armMib3()
        h.car.start(0)
        h.exchangeUntilNormal()
        assertEquals(Iap2LinkEngine.State.NORMAL, h.car.state)
        assertTrue(h.controlFrames().map { it.second }.contains(0x1D00))
        assertEquals(listOf(0x1D02, 0xAA00), h.carSends(0x1D01, Iap2Csm.string(0, receiverName)))
        assertEquals(listOf(0xAA00), h.carSends(0xAA06, Iap2Csm.string(0, "serial")))
        return h
    }

    @Test
    fun ct5CertificateStartsRealChallengeAndOnlyAcceptsRealSignature() {
        val h = setup(ct5 = true)
        val onCertificate = h.carSends(0xAA01, Iap2Csm.param(0, ByteArray(612)))
        assertTrue("必须先发真实 0xAA02 挑战，实际=$onCertificate logs=${h.logs.takeLast(12)}", onCertificate.contains(0xAA02))
        assertEquals(listOf(20), h.challengeLengths())
        assertFalse("CT5 不得沿用 RFCOMM 证据跳过挑战", h.logs.any { it.contains("跳过无应答挑战") })
        assertFalse("未收到真实 0xAA03 前不得发 0xAA05", h.controlFrames().map { it.second }.contains(0xAA05))
        assertFalse("未收到真实 0xAA03 前不得发突发", h.logs.any { it.contains("MIB3 突发已发") })

        val onSignature = h.carSends(0xAA03, Iap2Csm.param(0, ByteArray(96)))
        assertTrue("收到真实 0xAA03 后才发 0xAA05，实际=$onSignature", onSignature.contains(0xAA05))
        assertTrue(h.logs.any { it.contains("MIB3 突发已发") })
    }

    @Test
    fun ct5SilentTunnelWithRfcommEvidenceSendsAa05AndBurst() {
        val h = setup(ct5 = true, inheritFromRfcomm = true)
        val onCertificate = h.carSends(0xAA01, Iap2Csm.param(0, ByteArray(612)))
        assertTrue("CT5 仍须先尝试真实 0xAA02 挑战", onCertificate.contains(0xAA02))
        assertEquals(listOf(20), h.challengeLengths())
        assertFalse("未收到真实 0xAA03 前不得提前发 0xAA05", h.controlFrames().map { it.second }.contains(0xAA05))

        // 推进 20B → 32B → 16B 全部挑战窗口，车机始终静默
        repeat(4) {
            h.advanceClock(8_000)
            h.link.onCarBytes(Iap2LinkEngine.MARKER)
            h.exchange()
        }
        val ids = h.controlFrames().map { it.second }
        assertTrue("RFCOMM 已有真实 0xAA03 证据且隧道全静默时补发 0xAA05", 0xAA05 in ids)
        assertTrue("补发 0xAA05 后发起 MIB3 突发", h.logs.any { it.contains("MIB3 突发已发") })
        assertTrue(h.logs.any { it.contains("补发 0xaa05") })
    }

    @Test
    fun ct5EcCertificateStartsWith32BChallengeAndCompletesTunnelAuth() {
        val h = setup(ct5 = true, inheritFromRfcomm = true, receiverName = "CadillacEcCertCar")
        // CT5 612B PKCS#7 证书含 ecPublicKey OID（与实车 0xAA01 一致），要求 32B 挑战
        val ecOid = byteArrayOf(0x06, 0x07, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x02, 0x01)
        val cert = byteArrayOf(0x02, 0x64, 0x00, 0x00, 0x30, 0x82.toByte(), 0x02, 0x5C) + ecOid + ByteArray(604)
        val onCertificate = h.carSends(0xAA01, Iap2Csm.param(0, cert))
        assertTrue("收到 0xAA01 后须发真实 0xAA02 挑战", 0xAA02 in onCertificate)
        assertEquals("612B EC 证书须首档发 32B 挑战（与 DroidCar 实车一致）", listOf(32), h.challengeLengths())
        assertTrue(h.logs.any { it.contains("证书推导首档 32B") })
        val onSignature = h.carSends(0xAA03, Iap2Csm.param(0, ByteArray(68)))
        assertTrue("收到真实 0xAA03 后才发 0xAA05", 0xAA05 in onSignature)
        assertTrue(h.logs.any { it.contains("隧道 rx=0xaa03 签名") })
        assertTrue(h.logs.any { it.contains("MIB3 突发已发") })
    }

    @Test
    fun ct5BurstMatchesDroidCarFields() {
        val h = setup(ct5 = true, inheritFromRfcomm = true)
        h.carSends(0xAA01, Iap2Csm.param(0, ByteArray(612)))
        repeat(4) {
            h.advanceClock(8_000)
            h.link.onCarBytes(Iap2LinkEngine.MARKER)
            h.exchange()
        }
        val ids = h.controlFrames().map { it.second }
        assertFalse("隧道突发不得多发 0x4E0D（仅 RFCOMM 问候发送）", 0x4E0D in ids)
        assertEquals(
            "0x4E0A 语言须为 NUL 结尾的 zh",
            Iap2Csm.encode(0x4E0A, Iap2Csm.string(0, "zh")).toList(),
            h.lastRawFrameOf(0x4E0A)?.toList(),
        )
        assertEquals(
            "0x4E09 设备信息须为 NUL 结尾的 iPhone",
            Iap2Csm.encode(0x4E09, Iap2Csm.string(0, "iPhone")).toList(),
            h.lastRawFrameOf(0x4E09)?.toList(),
        )
        val uuidFrame = h.lastRawFrameOf(0x4E0C)
        assertNotNull(uuidFrame)
        assertEquals(
            "0x4E0C 会话标识须为 NUL 结尾",
            0,
            Iap2Csm
                .parseParams(uuidFrame!!.copyOfRange(6, uuidFrame.size))
                .first()
                .value
                .last()
                .toInt(),
        )
    }

    @Test
    fun nonCt5StillInheritsRfcommEvidenceWhenConfigured() {
        val h = setup(ct5 = false, inheritFromRfcomm = true)
        val onCertificate = h.carSends(0xAA01, Iap2Csm.param(0, ByteArray(642)))
        assertFalse("非 CT5 仍沿用既有跳过策略", onCertificate.contains(0xAA02))
        assertTrue(onCertificate.contains(0x4E0C))
        assertTrue(h.logs.any { it.contains("沿用 RFCOMM 0xaa03 已确认认证") })
        assertFalse(h.controlFrames().map { it.second }.contains(0xAA05))
    }
}
