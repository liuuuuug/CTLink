package com.mcarplay.app.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticExportPolicyTest {
    @Test
    fun unredactedExportIsAnExplicitUserChoiceAndDefaultsOff() {
        // 默认值：未加载偏好前按脱敏处理，避免新装/升级后意外导出真实标识。
        assertFalse(DiagnosticExportPolicy.unredacted)
        // 写盘细节始终全量明文，脱敏只在导出渲染阶段发生。
        assertEquals("peer 10.0.0.1 ssid=Home", DiagnosticExportPolicy.storedDetail("peer 10.0.0.1 ssid=Home"))
    }

    @Test
    fun redactionStillChangesExportContent() {
        val report =
            SupportReport.render(
                reportId = "r",
                environment = emptyMap(),
                summary = "summary",
                journal = "",
                log = "peer 10.0.0.1 ssid=Home",
                exitInfo = "",
                scope = "support",
                storage = "ok",
                redact = true,
            )
        assertTrue(report.contains("privacyMode=REDACTED"))
        assertFalse(report.contains("10.0.0.1"))
    }

    @Test
    fun unredactedExportKeepsRawContent() {
        val report =
            SupportReport.render(
                reportId = "r",
                environment = emptyMap(),
                summary = "summary",
                journal = "",
                log = "peer 10.0.0.1 ssid=Home",
                exitInfo = "",
                scope = "support",
                storage = "ok",
                redact = false,
            )
        assertTrue(report.contains("privacyMode=UNREDACTED"))
        assertTrue(report.contains("peer 10.0.0.1 ssid=Home"))
    }
}
