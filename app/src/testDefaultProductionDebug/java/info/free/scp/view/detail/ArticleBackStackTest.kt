package info.free.scp.view.detail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleBackStackTest {
    private val stack = ArticleBackStack()

    private fun entry(link: String, scrollY: Int = 0) = ArticleBackEntry(link, null, scrollY)

    @Test
    fun linksReturnOneLevelAtATimeWithReadingPosition() {
        stack.followLink(entry("/scp-001", 120))
        stack.followLink(entry("/scp-002", 340))

        assertEquals(entry("/scp-002", 340), stack.pop())
        assertEquals(entry("/scp-001", 120), stack.pop())
        assertNull(stack.pop())
    }

    @Test
    fun linkingBackToAnEarlierArticleKeepsEveryLevel() {
        stack.followLink(entry("/scp-001"))
        stack.followLink(entry("/scp-002"))

        assertEquals("/scp-002", stack.pop()?.link)
        assertEquals("/scp-001", stack.pop()?.link)
    }

    @Test
    fun steppingToANewArticleCanGoBack() {
        stack.step(entry("/scp-001"), "/scp-002")

        assertEquals("/scp-001", stack.pop()?.link)
    }

    @Test
    fun steppingToAVisitedArticleClearsHistory() {
        stack.step(entry("/scp-001"), "/scp-002")
        stack.step(entry("/scp-002"), "/SCP-001")

        assertTrue(stack.isEmpty)
    }

    @Test
    fun webPagesAreBoundedByHistoryIndexNotByLink() {
        val boundary = WebEntryBoundary()
        val history = listOf("about:blank", "http://site/a", "http://site/b", "http://site/a")
        boundary.onVisited(history[0], 0)
        boundary.onVisited(history[1], 1)
        boundary.onVisited(history[2], 2)
        boundary.onVisited(history[3], 3)

        assertTrue(boundary.canGoBack(history, 3))
        assertTrue(boundary.canGoBack(history, 2))
        assertFalse(boundary.canGoBack(history, 1))
    }

    @Test
    fun webTrailStartsAtTheEntryPage() {
        val boundary = WebEntryBoundary()
        boundary.onVisited("http://site/w1", 1)

        val history = listOf("data:text/html", "http://site/w1", "http://site/w2", "http://site/forward")

        assertEquals(listOf("http://site/w1", "http://site/w2"), boundary.trail(history, 2))
        boundary.reset()
        assertFalse(boundary.canGoBack(history, 2))
    }

    @Test
    fun aLateCallbackFromAnEarlierPageAddsNoExtraLevel() {
        val boundary = WebEntryBoundary()
        // 重置之后，上一个网页的回调才到，入口被记在了正文之前
        boundary.onVisited("http://site/w", 1)
        val history = listOf("about:blank", "http://site/w", "data:text/html", "http://site/w")

        assertEquals(listOf("http://site/w"), boundary.trail(history, 3))
        assertFalse(boundary.canGoBack(history, 3))
    }

    @Test
    fun redirectedAndMultiplePagesKeepOneLevelEach() {
        val boundary = WebEntryBoundary()
        boundary.onVisited("https://site/redirected", 2)
        val history = listOf("about:blank", "data:text/html", "https://site/redirected", "https://site/next")

        assertEquals(listOf("https://site/redirected", "https://site/next"), boundary.trail(history, 3))
    }

    @Test
    fun quickBackWhileTheArticleLoadsDropsOnePageAtATime() {
        val (afterFirst, firstScroll) = skipPendingWebPage(listOf("http://site/w1", "http://site/w2"), 900)

        assertEquals(listOf("http://site/w1"), afterFirst)
        assertEquals(0, firstScroll)

        val (afterSecond, secondScroll) = skipPendingWebPage(afterFirst, 900)

        assertTrue(afterSecond.isEmpty())
        assertEquals(900, secondScroll)
    }
}
