package info.free.scp.view.random

/**
 * 随机页交给阅读页的完整链接列表。列表可能很长，放进 Intent 会超出大小上限，所以留在进程内；
 * Intent 里只带当前项附近的一段，进程被回收后用它兜底。
 */
object RandomReadingQueue {
    var links: List<String> = emptyList()

    /** 返回阅读页应使用的链接列表和当前下标。 */
    fun resolve(link: String, queueIndex: Int, fallback: List<String>, fallbackIndex: Int): Pair<List<String>, Int> =
        if (links.getOrNull(queueIndex) == link) links to queueIndex else fallback to fallbackIndex
}
