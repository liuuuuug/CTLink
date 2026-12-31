package com.mcarplay.app.util

import android.content.Context
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DebugFileLogStartTest {
    @Test
    fun processStartClearsOldLogAndLegacyPreviousSegment() {
        val context: Context = RuntimeEnvironment.getApplication()
        val logFile = File(context.filesDir, "main_debug.log")
        val previous = File(context.filesDir, "main_debug.log.previous")
        logFile.writeText("[11:00:00.000] old version line\n")
        previous.writeText("[10:00:00.000] legacy rotated line\n")

        DebugFileLog.markSessionStart(context)
        DebugFileLog.append(context, "current run line")

        val full = DebugFileLog.readRecent(context, Int.MAX_VALUE, false).orEmpty()
        assertTrue(full.contains("current run line"))
        assertTrue(full.contains(DebugFileLog.SESSION_MARKER))
        assertFalse(full.contains("old version line"))
        assertFalse(full.contains("legacy rotated line"))
        assertFalse(previous.exists())

        val current = DebugFileLog.readRecent(context, Int.MAX_VALUE, true).orEmpty()
        assertTrue(current.contains("current run line"))
        assertFalse(current.contains(DebugFileLog.SESSION_MARKER))
    }
}
