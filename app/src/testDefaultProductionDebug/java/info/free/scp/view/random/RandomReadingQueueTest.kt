package info.free.scp.view.random

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class RandomReadingQueueTest {
    private val full = (0 until 1200).map { "/scp-$it" }

    @After
    fun tearDown() {
        RandomReadingQueue.links = emptyList()
    }

    @Test
    fun fullListIsNotLimitedByTheIntentWindow() {
        RandomReadingQueue.links = full

        val (links, index) = RandomReadingQueue.resolve("/scp-0", 0, full.take(500), 0)

        assertEquals(1200, links.size)
        assertEquals(0, index)
    }

    @Test
    fun fallsBackToTheIntentWindowAfterProcessDeath() {
        val window = full.subList(100, 1100)

        assertEquals(window to 500, RandomReadingQueue.resolve("/scp-600", 600, window, 500))
    }
}
