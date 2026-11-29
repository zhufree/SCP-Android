package info.free.scp.data.discover

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.util.concurrent.TimeUnit.SECONDS
import okhttp3.OkHttpClient
import okhttp3.Request

private const val DISCOVER_FILENAME = "discover.json"
private const val MAX_JSON_BYTES = 256 * 1024L

internal val discoverHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(3, SECONDS)
        .readTimeout(3, SECONDS)
        .callTimeout(5, SECONDS)
        .followRedirects(false)
        .build()
}

internal class AndroidDiscoverDataSource(private val context: Context) : DiscoverDataSource {
    private val cache by lazy { AtomicFile(File(context.filesDir, DISCOVER_FILENAME)) }

    override fun readCache(): String = synchronized(cache) {
        cache.openRead().bufferedReader().use { it.readText() }
    }

    override fun readBundled(): String =
        context.assets.open(DISCOVER_FILENAME).bufferedReader().use { it.readText() }

    override fun fetchRemote(): String? {
        val request = Request.Builder().url(DISCOVER_URL).build()
        return discoverHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body.source()
            if (body.request(MAX_JSON_BYTES + 1)) return@use null
            body.readUtf8()
        }
    }

    override fun writeCache(raw: String) = synchronized(cache) {
        val stream = cache.startWrite()
        try {
            stream.write(raw.toByteArray())
            cache.finishWrite(stream)
        } catch (failure: Exception) {
            cache.failWrite(stream)
            throw failure
        }
    }
}
