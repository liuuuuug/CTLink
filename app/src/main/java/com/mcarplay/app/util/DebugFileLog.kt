package com.mcarplay.app.util

import android.content.Context
import com.mcarplay.app.diagnostics.RotatingTextFile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 全局调试文件日志（files/main_debug.log）。
 *
 * 荣耀机型 logcat 被 HKS 加密，本文件是 adb 侧唯一调试通道（run-as 读取）。
 * MainActivity 与 CarPlayService（投影生命周期诊断）共用同一把锁，避免同文件并发写交叉。
 *
 * 每次进程启动重置文件（见 [markSessionStart]），只保留本次运行的全量明文日志；
 * 诊断报告里的「运行日志」因此不会混入旧进程/旧版本残留。
 */
object DebugFileLog {
    private val lock = Any()
    private val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    /**
     * 调试桥 tap：每条落盘的日志同步交给监听者（**远程调试变体**在 Application 里安装；
     * 日常/发布变体恒为 null，零开销）。seq 单调递增——断线重连按 seq 回补。
     * 监听者在写锁外被调用、异常被吞：绝不能让它拖慢或打断文件写入。
     */
    @Volatile
    var tap: ((seq: Long, line: String) -> Unit)? = null

    private val sequence =
        java.util.concurrent.atomic
            .AtomicLong(0)

    /** 最近一条已落盘日志的序号（0 = 本进程尚无日志）。 */
    val lastSeq: Long get() = sequence.get()

    /** 「本次进程启动」标记行：写在每次重置后的新文件开头，用于界定本次运行日志。 */
    const val SESSION_MARKER = "===== mcarplay 进程启动（本次日志起点）====="

    /**
     * 清空旧运行日志并写入本次启动标记。由 [com.mcarplay.app.SenderApp.onCreate] 调用一次。
     * 同时删除旧版轮转遗留的 `.previous` 段，避免诊断报告里出现上轮/旧版本残留。
     */
    fun markSessionStart(context: Context) {
        synchronized(lock) {
            store = null
            runCatching { File(context.filesDir, "main_debug.log").delete() }
            runCatching { File(context.filesDir, "main_debug.log.previous").delete() }
        }
        append(context, SESSION_MARKER)
    }

    /**
     * 读文件尾部原始字节（远程调试桥 `log_file.req` 用，最大 [maxBytes]）。
     * 与写线程并发安全：只读不写；文件不存在返回 null。
     */
    fun readTail(
        context: Context,
        maxBytes: Int,
    ): ByteArray? =
        runCatching {
            val file = File(context.filesDir, "main_debug.log")
            if (!file.isFile) return null
            val len = file.length()
            val start = if (len <= maxBytes) 0L else len - maxBytes
            file.inputStream().use { input ->
                input.channel.position(start)
                input.readBytes()
            }
        }.getOrNull()

    /** 进程内唯一实例（在 [lock] 内惰性创建）：每行日志不再新建 File/RotatingTextFile。 */
    private var store: RotatingTextFile? = null

    /** 全量日志不设容量上限：不轮转、不丢超大行，导出时读全文（仅本次进程）。 */
    private fun store(context: Context): RotatingTextFile =
        store ?: RotatingTextFile(File(context.filesDir, "main_debug.log"), Long.MAX_VALUE).also { store = it }

    /**
     * 读取最近 [maxBytes] 的日志正文。[currentSessionOnly] = true 时只返回最后一条 [SESSION_MARKER]
     * 之后的内容（无标记时返回全文——首次安装/旧版本文件都属这种情形）。
     */
    fun readRecent(
        context: Context,
        maxBytes: Int,
        currentSessionOnly: Boolean,
    ): String? =
        runCatching {
            val text = synchronized(lock) { store(context).read(maxBytes) }
            if (currentSessionOnly) currentSessionSlice(text) else text
        }.getOrNull()

    /**
     * 取最后一条启动标记之后的内容（纯函数，单测覆盖边界）。
     * 无标记 → 全文：旧版本写入的文件里没有标记，此时全量比空更好。
     */
    internal fun currentSessionSlice(text: String): String {
        val markerAt = text.lastIndexOf(SESSION_MARKER)
        return if (markerAt < 0) text else text.substring(markerAt + SESSION_MARKER.length)
    }

    fun append(
        context: Context,
        message: String,
    ) {
        try {
            val stamped =
                synchronized(lock) {
                    val line = "[" + timestamp.format(Date()) + "] " + message
                    store(context).append(line)
                    line
                }
            tap?.let { listener ->
                runCatching { listener(sequence.incrementAndGet(), stamped) }
            }
        } catch (_: Throwable) {
        }
    }
}
