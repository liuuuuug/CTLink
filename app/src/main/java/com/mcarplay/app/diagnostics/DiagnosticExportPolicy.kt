package com.mcarplay.app.diagnostics

import android.content.Context

/**
 * 诊断日志的落盘与导出策略。
 *
 * 设计：
 *  - **运行期落盘**始终全量明文（不脱敏、不截断），保证实车协议排障拿得到原始字节；
 *  - **导出**由用户在导出时选择「脱敏版」或「未脱敏版」，默认脱敏；
 *    选择结果只影响导出文件的渲染，不改变已落盘的日志。
 */
object DiagnosticExportPolicy {
    private const val PREFS = "diagnostic_export"
    private const val KEY_UNREDACTED = "unredacted"

    /** 最近一次导出选择的记忆值（默认脱敏，供界面展示默认选中项）。 */
    @Volatile
    var unredacted: Boolean = false
        private set

    fun load(context: Context) {
        unredacted =
            context
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_UNREDACTED, false)
    }

    fun setUnredacted(
        context: Context,
        enabled: Boolean,
    ) {
        unredacted = enabled
        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_UNREDACTED, enabled)
            .apply()
    }

    /** 写盘细节始终全量明文，导出时再按用户选择脱敏。 */
    fun storedDetail(text: String): String = text

    fun rawEvent(
        stage: String,
        detail: String,
    ) {
        ConnectionDiagnostics.runtimeLog("RAW stage=$stage $detail")
    }

    /** 经已有后台写入队列记录原始异常，避免在 UI/媒体线程写盘。 */
    fun exception(
        stage: String,
        error: Throwable,
    ) {
        ConnectionDiagnostics.runtimeLog("RAW stage=$stage\n${error.stackTraceToString()}")
    }
}
