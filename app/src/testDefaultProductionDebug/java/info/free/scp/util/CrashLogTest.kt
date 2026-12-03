package info.free.scp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread

class CrashLogTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun store(max: Int = 3) = CrashLogStore(File(tmp.root, "crash_logs"), max)

    // ---- 存储 ----

    @Test
    fun writesAndReadsLatest() {
        val s = store()
        assertFalse(s.hasCrash())
        assertNull(s.readLatest())
        s.write("first")
        s.write("second")
        assertTrue(s.hasCrash())
        assertEquals("second", s.readLatest())
    }

    @Test
    fun keepsOnlyNewestFilesInWriteOrder() {
        val s = store(3)
        for (i in 1..6) s.write("log$i")
        assertEquals(listOf("log6", "log5", "log4"), s.files().map { it.readText() })
    }

    @Test
    fun rapidWritesNeverReuseAJustEvictedName() {
        val s = store(3)
        for (i in 1..5) s.write("log$i")
        assertEquals("log5", s.readLatest())
        assertEquals(3, s.files().size)
    }

    @Test
    fun orderDoesNotDependOnTheClock() {
        val s = store(3)
        val times = listOf(9_000_000_000_000L, 5L, 1L, 0L)
        times.forEachIndexed { i, t ->
            CrashLogHandler(s, { "h" }, null, { t }).uncaughtException(Thread(null, null, "t$i"), RuntimeException())
        }
        assertTrue(s.readLatest()!!.contains("线程: t3"))
        assertEquals(listOf("t3", "t2", "t1"), s.files().map { f -> Regex("线程: (t\\d)").find(f.readText())!!.groupValues[1] })
    }

    @Test
    fun concurrentWritersGetDistinctFiles() {
        val s = store(100)
        val start = CountDownLatch(1)
        val threads = (1..20).map { i -> thread { start.await(); s.write("log$i") } }
        start.countDown()
        threads.forEach { it.join() }
        assertEquals((1..20).map { "log$it" }.toSet(), s.files().map { it.readText() }.toSet())
    }

    @Test
    fun truncatesHugeReports() {
        val s = store()
        s.write("x".repeat(CrashLogStore.MAX_CHARS * 2))
        assertTrue(s.readLatest()!!.length < CrashLogStore.MAX_CHARS + 50)
    }

    @Test
    fun emptyLatestPlaceholderFallsBackToLastNonEmptyLog() {
        val s = store()
        s.write("older but fine")
        s.write("")
        s.write("   \n")
        assertEquals("older but fine", s.readLatest())
        assertTrue(s.hasCrash())
    }

    @Test
    fun onlyEmptyLogsMeansNoCrash() {
        val s = store()
        s.write("")
        s.write(" ")
        assertNull(s.readLatest())
        assertFalse(s.hasCrash())
    }

    @Test
    fun logsLiveInNoBackupDirAndLegacyDirIsRemoved() {
        val noBackup = File(tmp.root, "no_backup")
        val files = File(tmp.root, "files")
        assertEquals(File(noBackup, "crash_logs"), CrashLogStore.logDir(noBackup))
        assertEquals(File(files, "crash_logs"), CrashLogStore.legacyDir(files))
        val legacy = CrashLogStore.legacyDir(files).also { it.mkdirs() }
        File(legacy, "crash-000001700000000.txt").writeText("old")
        File(files, "keep.txt").writeText("keep")
        CrashLogStore.deleteLegacy(files)
        assertFalse(legacy.exists())
        assertTrue(File(files, "keep.txt").exists())
        CrashLogStore.deleteLegacy(files) // 目录不存在时也不出错
    }

    // ---- 处理器 ----

    @Test
    fun reportContainsContextAndCauseChain() {
        val error = IllegalStateException("outer", IllegalArgumentException("inner"))
        val report = CrashLogHandler.buildReport(0, "main", "版本: 1.0", error)
        assertTrue(report.contains("线程: main"))
        assertTrue(report.contains("版本: 1.0"))
        assertTrue(report.contains("IllegalStateException: outer"))
        assertTrue(report.contains("Caused by: java.lang.IllegalArgumentException: inner"))
    }

    @Test
    fun handlerWritesThenCallsPreviousWithSameArguments() {
        val s = store()
        var seenThread: Thread? = null
        var seenError: Throwable? = null
        var existedWhenPreviousRan = false
        val previous = Thread.UncaughtExceptionHandler { t, e ->
            seenThread = t; seenError = e; existedWhenPreviousRan = s.hasCrash()
        }
        val handler = CrashLogHandler(s, { "header" }, previous, { 42L })
        val error = RuntimeException("boom")
        val thread = Thread(null, null, "worker-1")
        handler.uncaughtException(thread, error)
        assertSame(thread, seenThread)
        assertSame(error, seenError)
        assertTrue(existedWhenPreviousRan)
        assertTrue(s.readLatest()!!.contains("worker-1"))
    }

    @Test
    fun noPreviousHandlerDoesNotFallBackToThreadGroup() {
        val s = store()
        var defaultCalls = 0
        val oldDefault = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> defaultCalls++ }
        try {
            CrashLogHandler(s, { "h" }, null).uncaughtException(Thread(null, null, "w"), RuntimeException())
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(oldDefault)
        }
        assertEquals(0, defaultCalls)
        assertTrue(s.hasCrash())
    }

    @Test
    fun failureInsideHandlerNeverBlocksPrevious() {
        var calls = 0
        val previous = Thread.UncaughtExceptionHandler { _, _ -> calls++ }
        val blocked = File(tmp.root, "blocked").also { it.writeText("not a dir") }
        CrashLogHandler(CrashLogStore(blocked), { "h" }, previous).uncaughtException(Thread.currentThread(), RuntimeException())
        CrashLogHandler(store(), { error("no header") }, previous).uncaughtException(Thread.currentThread(), RuntimeException())
        CrashLogHandler(store(), { "h" }, previous, { error("no clock") }).uncaughtException(Thread.currentThread(), RuntimeException())
        assertEquals(3, calls)
    }

    @Test
    fun previousHandlerErrorsAreNotSwallowed() {
        val previous = Thread.UncaughtExceptionHandler { _, _ -> throw IllegalStateException("from previous") }
        try {
            CrashLogHandler(store(), { "h" }, previous).uncaughtException(Thread.currentThread(), RuntimeException())
            org.junit.Assert.fail("previous handler's exception should propagate")
        } catch (expected: IllegalStateException) {
            assertEquals("from previous", expected.message)
        }
    }

    // ---- 异常文本 ----

    @Test
    fun stackFramesKeepFileAndLineNumbers() {
        val report = CrashLogHandler.buildReport(0, "main", "h", RuntimeException("x"))
        assertTrue(Regex("""\tat info\.free\.scp\.util\.CrashLogTest\.stackFramesKeepFileAndLineNumbers\(CrashLogTest\.kt:\d+\)""").containsMatchIn(report))
        val frame = StackTraceElement("info.free.scp.view.DetailCookieDialog", "show", "DetailCookieDialog.kt", 30)
        val e = RuntimeException("x").apply { stackTrace = arrayOf(frame) }
        assertTrue(CrashLogHandler.buildReport(0, "main", "h", e).contains("DetailCookieDialog.show(DetailCookieDialog.kt:30)"))
    }

    @Test
    fun queriesAndFragmentsAreHiddenInMessages() {
        val clean = CrashLogHandler::cleanMessage
        assertEquals("failed https://a.b/c<已隐藏> end", clean("failed https://a.b/c?x=1&y=2#top end"))
        assertEquals("Timed out on /forum/t-123<已隐藏> now", clean("Timed out on /forum/t-123?code=abc#frag now"))
        assertEquals("a<已隐藏> b<已隐藏>", clean("a#1 b?2"))
        assertEquals("plain message with no urls", clean("plain message with no urls"))
        assertEquals("", clean(""))
    }

    @Test
    fun causeChainAndClassNamesAreKept() {
        val e = IllegalStateException("outer?q=1", java.io.IOException("inner /p?code=z"))
        val report = CrashLogHandler.buildReport(0, "main", "h", e)
        assertTrue(report.contains("java.lang.IllegalStateException: outer<已隐藏>"))
        assertTrue(report.contains("Caused by: java.io.IOException: inner /p<已隐藏>"))
        assertFalse(report.contains("code=z") || report.contains("q=1"))
    }

    @Test
    fun longMessageIsTruncatedAndFast() {
        val huge = "a".repeat(64 * 1024)
        val start = System.nanoTime()
        val report = CrashLogHandler.buildReport(0, "main", "h", RuntimeException(huge, RuntimeException(huge)))
        val millis = (System.nanoTime() - start) / 1_000_000
        assertTrue("took ${millis}ms", millis < 1000)
        assertTrue(report.length < CrashLogHandler.MAX_REPORT_CHARS + 1000)
        assertTrue(report.contains("a".repeat(300) + "…"))
        assertFalse(report.contains("a".repeat(400)))
    }

    @Test
    fun totalReportLengthIsBounded() {
        val deep = RuntimeException("x").apply {
            stackTrace = Array(5000) { StackTraceElement("C".repeat(50), "m$it", "F.kt", it) }
        }
        val report = CrashLogHandler.buildReport(0, "main", "h", deep)
        assertTrue(report.length < CrashLogHandler.MAX_REPORT_CHARS + 1000)
        assertTrue(report.endsWith("（已截断）\n"))
    }
}
