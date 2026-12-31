package com.mcarplay.app.transport

import com.mcarplay.app.iap2.Iap2LinkEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class Iap2LinkChannelRestartTest {
    @Test(timeout = 5_000)
    fun bluetoothResponderClosesWhenPeerLeavesBeforeSyn() {
        val pair = InMemoryStreamPair()
        Iap2LinkChannel(pair.sideA, role = Iap2LinkChannel.Role.RESPONDER).use { phone ->
            val marker = Iap2LinkEngine.MARKER
            pair.sideB.write(marker)
            val reply = ByteArray(128)
            val size = pair.sideB.read(reply)
            assertEquals(marker.size, size)
            assertArrayEquals(marker, reply.copyOf(size))
            assertFalse(phone.awaitReady(0))

            pair.sideB.close()
            assertTrue(phone.awaitTerminated(1_000))
            assertFalse(phone.awaitReady(0))
        }
    }

    @Test
    fun newSynRebuildsTheLinkInsteadOfClosingIt() {
        val pair = InMemoryStreamPair()
        val phoneChannel = Iap2LinkChannel(pair.sideA, name = "phone-restart")
        val accessoryChannel = Iap2LinkChannel(pair.sideB, name = "accessory-restart")
        try {
            assertTrue(phoneChannel.awaitReady(5_000))
            assertTrue(accessoryChannel.awaitReady(5_000))
            // 链路先承载一条控制消息：此后的新 SYN 不再可能只是协商期重试。
            assertTrue(phoneChannel.sendControl(byteArrayOf(9, 9, 9)))
            assertNotNull("控制消息应先送达", accessoryChannel.recvControl(2_000))

            // 2026-12-29 实车复测后 redesign：车机用新 SYN 重开链路时一律重建闭环，
            // 不再关闭旧链路——CT5 die 会使 0x4301 永不到达。对齐 DroidCar。
            pair.sideB.write(synFrame(peerSequence = 161))

            assertFalse("新 SYN 不得关闭链路", phoneChannel.awaitTerminated(300))
            assertTrue("重建后链路仍可发送", phoneChannel.sendControl(byteArrayOf(1, 2, 3)))
        } finally {
            phoneChannel.close()
            accessoryChannel.close()
        }
    }

    /**
     * 2026-12-31 实车日志（Xiaomi 24129PN74C）：CT5 在 0x4300 后只发 1Hz FF55 marker、不发 SYN，
     * 手机必须回 marker+SYN 请求重开链路，否则 0x4301 永不到达、AirPlay SETUP 回 500。
     * 回归：通道构造参数 renegotiateOnPeerMarker 曾被 apply 内的引擎同名属性遮蔽成自赋值，
     * 引擎侧恒为 false，marker 只被计数、从不进入重协商。
     */
    @Test(timeout = 15_000)
    fun channelParameterEnablesPeerMarkerRenegotiation() {
        val pair = InMemoryStreamPair()
        val logs = CopyOnWriteArrayList<String>()
        val phone =
            Iap2LinkChannel(
                pair.sideA,
                name = "phone-marker",
                renegotiateOnPeerMarker = true,
                log = { logs += it },
            )
        val accessory = Iap2LinkChannel(pair.sideB, name = "accessory-marker")
        try {
            assertTrue(phone.awaitReady(5_000))
            assertTrue(accessory.awaitReady(5_000))
            pair.sideB.write(Iap2LinkEngine.MARKER)
            Thread.sleep(150)
            pair.sideB.write(Iap2LinkEngine.MARKER)
            assertTrue(
                "通道构造参数 renegotiateOnPeerMarker=true 必须传到引擎：连发 marker 后应回 marker+SYN",
                waitUntil { logs.any { it.contains("对端要求重建") } },
            )
        } finally {
            phone.close()
            accessory.close()
        }
    }

    private fun waitUntil(
        timeoutMillis: Long = 3_000,
        condition: () -> Boolean,
    ): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(20)
        }
        return condition()
    }

    /** Construct a marker + SYN frame with a changed sequence and repaired header checksum. */
    private fun synFrame(peerSequence: Int): ByteArray {
        val template = Iap2LinkEngine()
        template.start(0)
        val raw = template.takeOutput()
        val synOffset = Iap2LinkEngine.MARKER.size
        raw[synOffset + 5] = peerSequence.toByte()
        var sum = 0
        for (index in synOffset until synOffset + 8) sum += raw[index].toInt() and 0xFF
        raw[synOffset + 8] = (-sum and 0xFF).toByte()
        return raw
    }
}
