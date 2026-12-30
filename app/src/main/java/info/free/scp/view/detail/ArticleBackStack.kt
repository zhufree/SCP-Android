package info.free.scp.view.detail

import info.free.scp.bean.ScpModel
import info.free.scp.util.normalizeLink

internal data class ArticleBackEntry(
    val link: String,
    val document: ScpModel?,
    val scrollY: Int,
    // 离开时停在正文点开的网页上：依次经过的网页，以及最后一页的阅读位置
    val webUrls: List<String> = emptyList(),
    val webScrollY: Int = 0
)

/**
 * 当前文章在 WebView 历史里的网页入口。用历史下标划界，而不是比较链接，
 * 所以 A→B→A、只有查询参数不同的页面也能逐层退。每次由阅读页自己发起加载时 [reset]。
 */
internal class WebEntryBoundary {
    private var entryIndex: Int? = null

    fun reset() {
        entryIndex = null
    }

    fun onVisited(url: String?, currentIndex: Int) {
        if (entryIndex == null && url?.startsWith("http") == true) entryIndex = currentIndex
    }

    fun canGoBack(history: List<String>, currentIndex: Int): Boolean =
        layerStart(history, currentIndex)?.let { currentIndex > it } == true

    /** 从入口到当前页经过的网页。 */
    fun trail(history: List<String>, currentIndex: Int): List<String> {
        val start = layerStart(history, currentIndex) ?: return emptyList()
        return history.subList(start, currentIndex + 1).filter(::isWebPage)
    }

    /**
     * 当前这一层网页的起点。加载回调是异步的，[reset] 之后上一个网页迟到的回调可能把入口记低；
     * 所以还要求从当前页往回是连续的网页，遇到正文或 about:blank 就到此为止。
     */
    private fun layerStart(history: List<String>, currentIndex: Int): Int? {
        val entry = entryIndex ?: return null
        var start = currentIndex
        while (start > entry && isWebPage(history[start - 1])) start--
        return start
    }

    private fun isWebPage(url: String) = url.startsWith("http")
}

/**
 * 正文还没读出来时又按返回：最后一个待续的网页直接放弃，不加载。
 * 返回剩下的网页和接下来要恢复的位置；网页全放弃后恢复原文位置，否则更早的网页从头显示。
 */
internal fun skipPendingWebPage(webUrls: List<String>, articleScrollY: Int): Pair<List<String>, Int> {
    val remaining = webUrls.dropLast(1)
    return remaining to if (remaining.isEmpty()) articleScrollY else 0
}

/** 阅读页内的返回栈：每一层记住离开时的文章和阅读位置。 */
internal class ArticleBackStack {
    private val entries = mutableListOf<ArticleBackEntry>()

    val isEmpty: Boolean get() = entries.isEmpty()

    /** 点正文链接：逐层入栈，绕回看过的文章也照样能一层层退回去。 */
    fun followLink(from: ArticleBackEntry) {
        entries.add(from)
    }

    /** 上一篇/下一篇：目标已经在返回栈里时清空历史，否则可以退回当前篇。 */
    fun step(from: ArticleBackEntry, targetLink: String) {
        val target = normalizeLink(targetLink)
        if (entries.any { normalizeLink(it.link) == target }) entries.clear() else entries.add(from)
    }

    fun pop(): ArticleBackEntry? = entries.removeLastOrNull()
}
