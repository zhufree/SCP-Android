package info.free.scp.data.discover

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal interface DiscoverDataSource {
    fun readCache(): String
    fun readBundled(): String
    fun fetchRemote(): String?
    fun writeCache(raw: String)
}

internal class DiscoverRepository(private val source: DiscoverDataSource) {
    private val refreshMutex = Mutex()

    fun catalogs(): Flow<DiscoverCatalog> = flow {
        val local = tryIo(source::readCache)?.let(::parseDiscoverCatalog)
            ?: tryIo(source::readBundled)?.let(::parseDiscoverCatalog)
        if (local != null) emit(local)

        val remote = refreshMutex.withLock {
            val raw = tryIo(source::fetchRemote) ?: return@withLock null
            val catalog = parseDiscoverCatalog(raw) ?: return@withLock null
            currentCoroutineContext().ensureActive()
            tryIo { source.writeCache(raw) }
            catalog
        }
        if (remote != null) {
            emit(remote)
        } else if (local == null) {
            emit(DiscoverCatalog.Empty)
        }
    }.flowOn(Dispatchers.IO)

    private inline fun <T> tryIo(block: () -> T): T? = try {
        block()
    } catch (_: IOException) {
        null
    }
}
