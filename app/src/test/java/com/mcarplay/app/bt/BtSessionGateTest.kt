package com.mcarplay.app.bt

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.Closeable
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class BtSessionGateTest {
    @Test
    fun independentWifiHandoffBlocksOutbound() {
        assertFalse(BtSessionGate.beginOutbound(Closeable {}, wifiHandoffDetached = true))
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun acceptedInboundBlocksOutboundOnlyAfterCommit() {
        assertTrue(BtSessionGate.registerInbound())
        try {
            assertFalse("待验证入站不得屏蔽出站拨号", BtSessionGate.outboundPaused)
            assertFalse("同一时刻只允许一条待验证入站", BtSessionGate.registerInbound())
            assertTrue(BtSessionGate.commitInbound())
            assertTrue(BtSessionGate.outboundPaused)
            assertFalse(BtSessionGate.beginOutbound(Closeable {}))
            assertFalse(BtSessionGate.registerInbound())
        } finally {
            BtSessionGate.inboundFinished()
        }
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun headUnitReconnectCancelsDialingOutboundOnlyAfterHandshakeCommit() {
        val pending = AtomicBoolean(true)
        val preempted = AtomicBoolean(false)
        var closed = false
        val socket = Closeable { closed = true }
        assertTrue(BtSessionGate.beginOutbound(socket, pending, preempted))
        try {
            assertTrue(BtSessionGate.registerInbound())
            assertFalse("验证前不得关闭在途出站 socket", closed)
            assertFalse("验证前不得把出站标记为被抢占", preempted.get())
            assertTrue("验证前出站拨号仍有效", pending.get())
            assertTrue(BtSessionGate.outboundPaused)
            assertTrue(BtSessionGate.commitInbound())
            assertTrue("验证通过后必须关闭在途出站 socket", closed)
            assertTrue("拨号线程必须停止为 preempted", preempted.get())
            assertFalse("拨号结果不得再算成功", pending.get())
            assertTrue(BtSessionGate.outboundPaused)
            assertFalse(BtSessionGate.registerInbound())
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun failedInboundHandshakeLeavesDialingOutboundUsable() {
        val pending = AtomicBoolean(true)
        val preempted = AtomicBoolean(false)
        var closed = false
        val socket = Closeable { closed = true }
        assertTrue(BtSessionGate.beginOutbound(socket, pending, preempted))
        try {
            assertTrue(BtSessionGate.registerInbound())
            // 模拟 accept() 后立刻 Broken pipe / EOF：只释放登记，不惩罚出站。
            BtSessionGate.inboundFinished()
            assertFalse(closed)
            assertFalse(preempted.get())
            assertTrue(pending.get())
            // 出站拨号在入站握手失败后仍能正常完成，不会抛 RFCOMM dial timeout。
            BtSessionGate.connectOutbound(pending) { }
            assertFalse(pending.get())
            assertFalse("出站 socket 仍登记中，不应放行新出站", BtSessionGate.beginOutbound(Closeable {}))
        } finally {
            BtSessionGate.outboundFinished(socket)
        }
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun commitWithoutRegistrationIsRejectedAndClosesInbound() {
        var inboundClosed = false
        assertFalse(BtSessionGate.commitInbound(Closeable { inboundClosed = true }))
        assertTrue("未登记（或登记已被出站成功后撤销）应关闭入站，避免双会话", inboundClosed)
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun registeredOutboundRejectsInboundWithoutClosingOutbound() {
        var closed = false
        val socket = Closeable { closed = true }
        assertTrue(BtSessionGate.beginOutbound(socket))
        try {
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(BtSessionGate.commitInbound(Closeable {}))
            assertFalse(BtSessionGate.beginOutbound(Closeable {}))
            assertFalse(closed)
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
    }

    @Test
    fun completedOutboundDialMakesInboundCommitCloseInboundSocketOnly() {
        val pending = AtomicBoolean(true)
        val preempted = AtomicBoolean(false)
        var closed = false
        var inboundClosed = false
        val socket = Closeable { closed = true }
        assertTrue(BtSessionGate.beginOutbound(socket))
        try {
            BtSessionGate.connectOutbound(pending, preempted) { }
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(BtSessionGate.commitInbound(Closeable { inboundClosed = true }))
            assertTrue("提交被拒时只关闭入站 socket", inboundClosed)
            assertFalse("已建立的出站会话不得被拆", closed)
            assertFalse(preempted.get())
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
    }

    @Test
    fun pendingsRegisteredAtBeginOutboundCanBePreemptedAfterCommit() {
        val pending = AtomicBoolean(true)
        var closed = false
        val socket =
            Closeable {
                assertFalse(pending.get())
                closed = true
            }
        assertTrue(BtSessionGate.beginOutbound(socket, pending))
        try {
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(closed)
            assertTrue(BtSessionGate.commitInbound())
            assertTrue(closed)
            assertFalse(pending.get())
            assertTrue(BtSessionGate.outboundPaused)
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun inboundCanClaimGateAsSoonAsOutboundIsReleased() {
        val socket = Closeable {}
        assertTrue(BtSessionGate.beginOutbound(socket))
        try {
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(BtSessionGate.commitInbound(Closeable {}))
        } finally {
            BtSessionGate.outboundFinished(socket)
            BtSessionGate.inboundFinished()
        }

        assertTrue(BtSessionGate.registerInbound())
        assertTrue(BtSessionGate.commitInbound())
        BtSessionGate.inboundFinished()
    }

    @Test
    fun releasingAnotherSocketKeepsRegisteredOutboundInControl() {
        val socket = Closeable {}
        assertTrue(BtSessionGate.beginOutbound(socket))
        try {
            BtSessionGate.outboundFinished(Closeable {})
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(BtSessionGate.commitInbound(Closeable {}))
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
    }

    @Test
    fun timeoutReleasesClosedSocketBeforeTheDialReturns() {
        val pending = AtomicBoolean(true)
        val dialing = CountDownLatch(1)
        val returnFromConnect = CountDownLatch(1)
        var closed = false
        val socket =
            Closeable {
                assertFalse(pending.get())
                // 出站超时关闭期间：入站可登记，但不得抢占已失效的出站。
                assertTrue(BtSessionGate.registerInbound())
                assertFalse(BtSessionGate.commitInbound(Closeable {}))
                BtSessionGate.inboundFinished()
                closed = true
            }
        val completed =
            FutureTask {
                try {
                    assertThrows(SocketTimeoutException::class.java) {
                        BtSessionGate.connectOutbound(pending) {
                            dialing.countDown()
                            check(returnFromConnect.await(5, TimeUnit.SECONDS))
                        }
                    }
                } finally {
                    BtSessionGate.outboundFinished(socket)
                }
            }
        assertTrue(BtSessionGate.beginOutbound(socket))
        val worker = thread(isDaemon = true) { completed.run() }
        try {
            assertTrue(dialing.await(5, TimeUnit.SECONDS))
            assertTrue(BtSessionGate.expireOutbound(socket, pending))
            assertTrue(closed)
            assertFalse(completed.isDone)
            assertTrue(BtSessionGate.registerInbound())
            assertTrue(BtSessionGate.commitInbound())
            try {
                returnFromConnect.countDown()
                completed.get(5, TimeUnit.SECONDS)
                assertTrue(BtSessionGate.outboundPaused)
            } finally {
                BtSessionGate.inboundFinished()
            }
        } finally {
            returnFromConnect.countDown()
            worker.join(5_000)
            BtSessionGate.outboundFinished(socket)
        }
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun timeoutLeavesCompletedDialAlone() {
        val socket = Closeable { error("completed dial must stay open") }
        assertTrue(BtSessionGate.beginOutbound(socket))
        try {
            assertFalse(BtSessionGate.expireOutbound(socket, AtomicBoolean(false)))
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(BtSessionGate.commitInbound(Closeable {}))
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
    }

    @Test
    fun closeFailureLeavesTimedOutDialRegisteredUntilWorkerFinishes() {
        val pending = AtomicBoolean(true)
        val socket = Closeable { throw IOException("close failed") }
        assertTrue(BtSessionGate.beginOutbound(socket))
        try {
            assertThrows(IOException::class.java) { BtSessionGate.expireOutbound(socket, pending) }
            assertFalse(pending.get())
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(BtSessionGate.commitInbound(Closeable {}))
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
    }

    @Test
    fun inFlightOutboundDialYieldsToVerifiedInboundAndClosesDialingSocket() {
        val pending = AtomicBoolean(true)
        val preempted = AtomicBoolean(false)
        val dialing = CountDownLatch(1)
        val unblockConnect = CountDownLatch(1)
        var closed = false
        val socket =
            Closeable {
                // 关闭完成前不允许重入放行第二条入站
                assertFalse(pending.get())
                assertTrue(preempted.get())
                assertFalse(BtSessionGate.registerInbound())
                closed = true
                unblockConnect.countDown()
            }
        val workerDone =
            FutureTask {
                try {
                    assertThrows(SocketTimeoutException::class.java) {
                        BtSessionGate.connectOutbound(pending, preempted) {
                            dialing.countDown()
                            check(unblockConnect.await(5, TimeUnit.SECONDS))
                        }
                    }
                } finally {
                    BtSessionGate.outboundFinished(socket)
                }
            }
        assertTrue(BtSessionGate.beginOutbound(socket))
        val worker = thread(isDaemon = true) { workerDone.run() }
        try {
            assertTrue(dialing.await(5, TimeUnit.SECONDS))
            // 出站仍在 connect() 阻塞：先登记，验证通过后提交所有权才抢占出站。
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(closed)
            assertFalse(preempted.get())
            assertTrue(BtSessionGate.commitInbound())
            assertTrue(closed)
            assertTrue(preempted.get())
            // 超时器随后触发不应误伤已接管的入站状态
            assertFalse(BtSessionGate.expireOutbound(socket, pending))
            workerDone.get(5, TimeUnit.SECONDS)
            assertTrue(BtSessionGate.outboundPaused)
            assertFalse(BtSessionGate.registerInbound())
        } finally {
            unblockConnect.countDown()
            worker.join(5_000)
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun outboundConnectSuccessRevokesPendingInbound() {
        val pending = AtomicBoolean(true)
        val preempted = AtomicBoolean(false)
        var outboundClosed = false
        var inboundClosed = false
        val socket = Closeable { outboundClosed = true }
        assertTrue(BtSessionGate.beginOutbound(socket, pending, preempted))
        try {
            assertTrue(BtSessionGate.registerInbound())
            BtSessionGate.connectOutbound(pending, preempted) {
                // 出站 socket.connect() 成功返回后立即撤销待验证入站登记
                assertTrue(BtSessionGate.revokePendingInbound())
            }
            assertFalse(BtSessionGate.commitInbound(Closeable { inboundClosed = true }))
            assertTrue("撤销登记后入站应被关闭，避免两条链路同时进入 iAP2", inboundClosed)
            assertFalse(outboundClosed)
            assertFalse(preempted.get())
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
        assertFalse(BtSessionGate.outboundPaused)
    }

    @Test
    fun completedOutboundDialStillRejectsInbound() {
        val pending = AtomicBoolean(true)
        val preempted = AtomicBoolean(false)
        var closed = false
        val socket = Closeable { closed = true }
        assertTrue(BtSessionGate.beginOutbound(socket))
        try {
            BtSessionGate.connectOutbound(pending, preempted) { }
            assertTrue(BtSessionGate.registerInbound())
            assertFalse(BtSessionGate.commitInbound(Closeable {}))
            assertFalse(closed)
            assertFalse(preempted.get())
        } finally {
            BtSessionGate.inboundFinished()
            BtSessionGate.outboundFinished(socket)
        }
    }
}
