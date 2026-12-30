package info.free.scp.view.random

import info.free.scp.bean.ScpItemModel
import info.free.scp.data.random.RandomDataSource
import info.free.scp.data.random.RandomRepository
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RandomListLoaderTest {
    /** 手动执行的调度器，用来控制查询何时完成。 */
    private class QueuedDispatcher : CoroutineDispatcher() {
        val tasks = ArrayDeque<Runnable>()
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            tasks.add(block)
        }

        fun runAll() {
            while (tasks.isNotEmpty()) tasks.removeFirst().run()
        }
    }

    private class Source(private val pools: Map<String, Int>) : RandomDataSource {
        var queries = 0
        override fun getRandomDocuments(range: String, count: Int): List<ScpItemModel> {
            queries++
            return List(minOf(count, pools.getValue(range))) { it }.map { index ->
                ScpItemModel().apply {
                    link = "/$range-$index"
                    title = link
                }
            }
        }

        override fun getReadLinks(): Set<String> = emptySet()
        override fun shouldHideFinished() = false
        override fun hasOfflineDetail(link: String) = true
    }

    private val io = QueuedDispatcher()
    private val source = Source(mapOf("a" to 3, "b" to 2))
    private val loader = RandomListLoader(
        RandomRepository(source, batchSize = 2),
        CoroutineScope(Job() + Dispatchers.Unconfined),
        io
    )
    private val links get() = loader.state.value.documents.map { it.link }

    @Test
    fun onlyOneLoadRunsAtATimeAndStopsAtTheEnd() {
        loader.start("a")
        loader.loadMore()
        assertEquals(1, io.tasks.size)
        io.runAll()
        assertFalse(loader.state.value.endReached)

        loader.loadMore()
        io.runAll()
        assertEquals(listOf("/a-0", "/a-1", "/a-2"), links)
        assertTrue(loader.state.value.endReached)

        val queries = source.queries
        loader.loadMore()
        io.runAll()
        assertEquals(queries, source.queries)
    }

    @Test
    fun resultOfAPreviousRangeIsDiscarded() {
        loader.start("a")
        loader.start("b")
        io.runAll()

        assertEquals(listOf("/b-0", "/b-1"), links)
        assertFalse(loader.state.value.loading)
        assertFalse(loader.state.value.endReached)
    }
}
