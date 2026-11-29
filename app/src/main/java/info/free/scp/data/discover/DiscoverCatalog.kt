package info.free.scp.data.discover

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private const val DISCOVER_HOST = "scp-data.zhufree.fun"
internal const val DISCOVER_URL = "https://$DISCOVER_HOST/app/discover.json"
private const val SUPPORTED_VERSION = 1

@Serializable
internal data class DiscoverCatalog(
    val version: Int,
    val games: List<DiscoverGame>,
    val portals: List<DiscoverPortal>
) {
    companion object {
        val Empty = DiscoverCatalog(SUPPORTED_VERSION, emptyList(), emptyList())
    }
}

@Serializable
internal enum class DiscoverGameType {
    PC,
    @SerialName("mobile") MOBILE
}

@Serializable
internal data class DiscoverGame(
    val name: String,
    val desc: String,
    val type: DiscoverGameType,
    val platform: String,
    val link: String?,
    val cover: String? = null,
    val delisted: Boolean
)

@Serializable
internal data class DiscoverPortal(
    val title: String,
    val url: String?,
    val logo: String?
)

private val discoverJson = Json { ignoreUnknownKeys = true }

internal fun parseDiscoverCatalog(raw: String): DiscoverCatalog? {
    val catalog = try {
        discoverJson.decodeFromString<DiscoverCatalog>(raw)
    } catch (_: SerializationException) {
        return null
    }
    if (catalog.version != SUPPORTED_VERSION) return null
    return catalog.copy(
        games = catalog.games.map { game ->
            game.copy(link = webLink(game.link), cover = imageLink(game.cover))
        },
        portals = catalog.portals.map { portal ->
            portal.copy(url = webLink(portal.url), logo = imageLink(portal.logo))
        }
    )
}

private fun webLink(value: String?): String? = value?.toHttpUrlOrNull()?.toString()

private fun imageLink(value: String?): String? = value?.toHttpUrlOrNull()
    ?.takeIf { it.isHttps && it.host == DISCOVER_HOST && it.port == 443 }
    ?.takeIf { it.username.isEmpty() && it.password.isEmpty() && it.encodedPath.startsWith("/app/images/") }
    ?.toString()
