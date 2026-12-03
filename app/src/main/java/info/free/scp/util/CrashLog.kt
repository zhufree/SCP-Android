package info.free.scp.util

import android.content.Context
import android.os.Build
import info.free.scp.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 本地崩溃日志：只写应用私有的 noBackupFilesDir（不参与系统自动备份 / 设备迁移），
 * 只保留最近 [maxFiles] 份，不联网、不自动上传。
 *
 * 新旧顺序只看写入顺序（文件名里的递增序号），不依赖系统时钟，所以时钟回拨或同一毫秒连崩都不会挤掉刚写的日志。
 * 崩溃时间写在日志正文里。
 */
class CrashLogStore(private val dir: File, private val maxFiles: Int = DEFAULT_MAX_FILES) {

    /** 写入一份日志并裁掉最旧的，内容超过 [MAX_CHARS] 时截断。 */
    fun write(report: String) {
        dir.mkdirs()
        val file = claimNext()
        file.writeText(if (report.length > MAX_CHARS) report.take(MAX_CHARS) + "\n…（已截断）" else report)
        prune()
    }

    /** 新到旧（序号大到小）排列的日志文件。 */
    fun files(): List<File> = numbered().sortedByDescending { it.first }.map { it.second }

    /** 最近一份读得出且非空白的日志内容（最新的是空占位就往前找）；都没有时为 null。 */
    fun readLatest(): String? =
        files().firstNotNullOfOrNull { f -> runCatching { f.readText() }.getOrNull()?.takeIf { it.isNotBlank() } }

    fun hasCrash(): Boolean = readLatest() != null

    private fun numbered(): List<Pair<Long, File>> =
        dir.listFiles().orEmpty().mapNotNull { f ->
            if (!f.isFile || !f.name.startsWith(PREFIX) || !f.name.endsWith(SUFFIX)) return@mapNotNull null
            f.name.removePrefix(PREFIX).removeSuffix(SUFFIX).toLongOrNull()?.let { it to f }
        }

    // createNewFile 是原子的：并发崩溃时各自抢到不同序号，不会互相覆盖
    private fun claimNext(): File {
        var seq = (numbered().maxOfOrNull { it.first } ?: 0L) + 1
        while (true) {
            val file = File(dir, PREFIX + seq.toString().padStart(10, '0') + SUFFIX)
            if (file.createNewFile()) return file
            seq++
        }
    }

    private fun prune() {
        files().drop(maxFiles.coerceAtLeast(1)).forEach { it.delete() }
    }

    companion object {
        const val DEFAULT_MAX_FILES = 3
        const val MAX_CHARS = 64 * 1024
        private const val DIR_NAME = "crash_logs"
        private const val PREFIX = "crash-"
        private const val SUFFIX = ".txt"

        fun logDir(noBackupFilesDir: File) = File(noBackupFilesDir, DIR_NAME)

        /** 上一版曾把日志写在会被自动备份的 filesDir 里，这里清掉可能残留的旧目录。 */
        fun legacyDir(filesDir: File) = File(filesDir, DIR_NAME)

        fun deleteLegacy(filesDir: File) {
            runCatching { legacyDir(filesDir).deleteRecursively() }
        }

        fun forContext(context: Context) = CrashLogStore(logDir(context.noBackupFilesDir))
    }
}

/**
 * 记录崩溃后转交给 [previous]（系统 / Firebase 等原有处理器），自身出任何错都吞掉。
 * 没有原处理器时什么也不再做：回调线程组会重新进入默认处理器，导致递归。
 */
class CrashLogHandler(
    private val store: CrashLogStore,
    private val header: () -> String,
    private val previous: Thread.UncaughtExceptionHandler?,
    private val now: () -> Long = System::currentTimeMillis
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            store.write(buildReport(now(), thread.name, header(), throwable))
        } catch (_: Throwable) {
            // 记录失败不能影响原有崩溃处理
        }
        previous?.uncaughtException(thread, throwable)
    }

    companion object {
        /** 整份报告的字符上限；在拼接过程中就停止，崩溃线程上的耗时与异常内容长度无关。 */
        const val MAX_REPORT_CHARS = 32 * 1024
        const val MAX_MESSAGE_CHARS = 300
        private const val MAX_CAUSES = 10
        private const val MASK = "<已隐藏>"

        /**
         * 异常 message：先截到 [MAX_MESSAGE_CHARS]，再按空白分词，词里第一个 ? 或 # 起到词尾整段换成 [MASK]
         * （去掉 URL 的查询和片段，绝对或相对地址都一样）。单次线性扫描，不用正则。
         */
        fun cleanMessage(message: String): String {
            val text = if (message.length > MAX_MESSAGE_CHARS) message.substring(0, MAX_MESSAGE_CHARS) + "…" else message
            val out = StringBuilder(text.length)
            var hiding = false
            for (c in text) {
                if (c.isWhitespace()) {
                    hiding = false
                    out.append(c)
                } else if (!hiding && (c == '?' || c == '#')) {
                    hiding = true
                    out.append(MASK)
                } else if (!hiding) {
                    out.append(c)
                }
            }
            return out.toString()
        }

        /** 类名、堆栈帧、cause 链原样；只有 message 经 [cleanMessage]。总长到 [MAX_REPORT_CHARS] 即停。 */
        fun buildReport(timeMillis: Long, threadName: String, header: String, throwable: Throwable): String {
            val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date(timeMillis))
            val out = StringBuilder()
            out.append("时间: ").append(time).append('\n')
            out.append("线程: ").append(threadName).append('\n')
            out.append(header).append("\n\n")
            var current: Throwable? = throwable
            var depth = 0
            while (current != null && depth < MAX_CAUSES && out.length < MAX_REPORT_CHARS) {
                if (depth > 0) out.append("Caused by: ")
                out.append(current.javaClass.name)
                current.message?.let { out.append(": ").append(cleanMessage(it)) }
                out.append('\n')
                for (frame in current.stackTrace) {
                    if (out.length >= MAX_REPORT_CHARS) break
                    out.append("\tat ").append(frame).append('\n')
                }
                current = current.cause.takeIf { it !== current }
                depth++
            }
            if (out.length >= MAX_REPORT_CHARS) out.append("…（已截断）\n")
            return out.toString()
        }

        fun deviceHeader(): String =
            "版本: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) ${BuildConfig.BUILD_TYPE} ${BuildConfig.FLAVOR}\n" +
                "机型: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                "系统: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

        /** 在原有默认处理器之前插入记录；整个安装过程出错也不影响启动。 */
        fun install(context: Context) {
            try {
                CrashLogStore.deleteLegacy(context.filesDir)
                val handler = CrashLogHandler(
                    CrashLogStore.forContext(context),
                    ::deviceHeader,
                    Thread.getDefaultUncaughtExceptionHandler()
                )
                Thread.setDefaultUncaughtExceptionHandler(handler)
            } catch (_: Throwable) {
            }
        }
    }
}
