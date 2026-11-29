package info.free.scp.data.discover

import java.io.IOException
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverCatalogTest {
    @Test
    fun parsesGameTypesDelistedStatusAndOptionalCovers() {
        val catalog = requireNotNull(parseDiscoverCatalog(catalogJson("PC 游戏")))

        assertEquals(1, catalog.version)
        assertEquals(listOf(DiscoverGameType.PC, DiscoverGameType.MOBILE), catalog.games.map { it.type })
        assertEquals("PC 游戏", catalog.games[0].name)
        assertEquals(IMAGE_URL, catalog.games[0].cover)
        assertEquals("http://example.com/game", catalog.games[0].link)
        assertTrue(catalog.games[1].delisted)
        assertNull(catalog.games[1].cover)
        assertEquals("站点", catalog.portals.single().title)
        assertEquals("https://example.com/portal", catalog.portals.single().url)
        val withoutCover = requireNotNull(parseDiscoverCatalog(catalogJson("游戏", cover = null)))
        assertNull(withoutCover.games[0].cover)
    }

    @Test
    fun rejectsMalformedIncompleteAndUnsupportedCatalogs() {
        for (raw in listOf(
            "{",
            """{"version":1,"games":[]}""",
            catalogJson("游戏", version = 2),
            catalogJson("游戏").replace("\"PC\"", "\"console\"")
        )) {
            assertNull(raw, parseDiscoverCatalog(raw))
        }
    }

    @Test
    fun restrictsBothImageFieldsToHttpsOnTheDiscoverOrigin() {
        for (url in listOf(
            "http://scp-data.zhufree.fun/app/images/cover.png",
            "https://scp-data.zhufree.fun.example.com/app/images/cover.png",
            "https://scp-data.zhufree.fun@example.com/app/images/cover.png",
            "https://user@scp-data.zhufree.fun/app/images/cover.png",
            "https://scp-data.zhufree.fun:8443/app/images/cover.png",
            "https://scp-data.zhufree.fun/app/images/../discover.json",
            "file:///app/images/cover.png"
        )) {
            val catalog = requireNotNull(
                parseDiscoverCatalog(catalogJson("游戏", cover = url, logo = url))
            )
            assertNull(url, catalog.games[0].cover)
            assertNull(url, catalog.portals.single().logo)
        }
        val catalog = requireNotNull(parseDiscoverCatalog(catalogJson("游戏")))
        assertEquals(IMAGE_URL, catalog.portals.single().logo)
    }

    @Test
    fun blocksNonWebLinksWhileKeepingEntries() {
        val catalog = requireNotNull(
            parseDiscoverCatalog(
                catalogJson("游戏", gameLink = "market://details?id=x", portalLink = "javascript:alert(1)")
            )
        )

        assertNull(catalog.games[0].link)
        assertNull(catalog.portals.single().url)
    }
}

class DiscoverRepositoryTest {
    @Test
    fun emitsCacheBeforeRemoteThenStoresSuccessfulResponse() = runBlocking {
        val remote = catalogJson("远程")
        val source = FakeDiscoverDataSource(cache = catalogJson("缓存"), remote = remote)

        assertEquals(listOf("缓存", "远程"), DiscoverRepository(source).gameNames())
        assertEquals(listOf("cache", "remote", "write"), source.calls)
        assertEquals(remote, source.cache)
    }

    @Test
    fun usesBundledDataWhenCacheIsMissingOrInvalidAndNetworkFails() = runBlocking {
        for (cache in listOf(null, "bad json", catalogJson("缓存", version = 2))) {
            val source = FakeDiscoverDataSource(cache = cache)

            assertEquals(listOf("内置"), DiscoverRepository(source).gameNames())
            assertEquals(listOf("cache", "bundled", "remote"), source.calls)
        }
    }

    @Test
    fun ignoresMalformedOrUnsupportedRemoteDataAndKeepsCache() = runBlocking {
        val cache = catalogJson("缓存")
        for (remote in listOf("bad json", catalogJson("远程", version = 2))) {
            val source = FakeDiscoverDataSource(cache = cache, remote = remote)

            assertEquals(listOf("缓存"), DiscoverRepository(source).gameNames())
            assertEquals(listOf("cache", "remote"), source.calls)
            assertEquals(cache, source.cache)
        }
    }

    @Test
    fun emitsBundledDataBeforeRefreshOnFirstLaunch() = runBlocking {
        val remote = catalogJson("远程")
        val source = FakeDiscoverDataSource(remote = remote)

        assertEquals(listOf("内置", "远程"), DiscoverRepository(source).gameNames())
        assertEquals(listOf("cache", "bundled", "remote", "write"), source.calls)
        assertEquals(remote, source.cache)
    }

    private suspend fun DiscoverRepository.gameNames(): List<String> =
        catalogs().toList().map { it.games.first().name }
}

private class FakeDiscoverDataSource(
    var cache: String? = null,
    private val remote: String? = null
) : DiscoverDataSource {
    val calls = mutableListOf<String>()

    override fun readCache(): String {
        calls += "cache"
        return cache ?: throw IOException()
    }

    override fun readBundled(): String {
        calls += "bundled"
        return catalogJson("内置")
    }

    override fun fetchRemote(): String {
        calls += "remote"
        return remote ?: throw IOException()
    }

    override fun writeCache(raw: String) {
        calls += "write"
        cache = raw
    }
}

private const val IMAGE_URL = "https://scp-data.zhufree.fun/app/images/cover-abcd1234.png"

private fun catalogJson(
    gameName: String,
    version: Int = 1,
    cover: String? = IMAGE_URL,
    logo: String = IMAGE_URL,
    gameLink: String = "http://example.com/game",
    portalLink: String = "https://example.com/portal"
): String {
    val coverField = cover?.let { ",\"cover\":\"$it\"" }.orEmpty()
    return """
    {
      "version": $version,
      "updated_at": "2026-11-29",
      "games": [
        {"name":"$gameName","desc":"简介","type":"PC","platform":"Steam","link":"$gameLink","delisted":false$coverField},
        {"name":"手游","desc":"简介","type":"mobile","platform":"Google Play","link":"https://example.com/mobile","cover":"","delisted":true}
      ],
      "portals": [{"title":"站点","url":"$portalLink","logo":"$logo"}]
    }
    """.trimIndent()
}
