package info.free.scp.data.detail

import info.free.scp.SCPConstants.SCP_SITE_URL
import info.free.scp.util.normalizeLink

/** 正文里点到的链接指向哪里。 */
sealed interface LinkTarget {
    /** 中文站页面（含相对链接），可能是一篇可以在阅读页打开的文章。 */
    data object Site : LinkTarget

    /** 其他站点：不走文章接口，打开 [webUrl]。 */
    data class External(val webUrl: String) : LinkTarget

    /** 离线正文的页内锚点，交给 WebView 自己处理。 */
    data object Anchor : LinkTarget

    /** 非网页协议、指向应用资源目录的坏链接：忽略。 */
    data object Unsupported : LinkTarget
}

object DetailLinkResolver {
    /**
     * 省略协议的 //host/path 在离线正文里会被解析成 file://host/path，统一换成 https。
     * 本地的 file:///path 不带主机，保持原样。
     */
    fun toCanonicalUrl(requestUrl: String): String = requestUrl.replaceFirst(hostWithoutScheme, "https://")

    fun classify(requestUrl: String): LinkTarget {
        val url = toCanonicalUrl(requestUrl)
        // 离线正文的基址是 file:///android_asset/
        if (url.startsWith("file:///android_asset", ignoreCase = true)) {
            return if ('#' in url) LinkTarget.Anchor else LinkTarget.Unsupported
        }
        if (url.startsWith("file:///", ignoreCase = true)) return LinkTarget.Site
        val match = webAuthority.find(url) ?: return LinkTarget.Unsupported
        return if (match.groupValues[1].equals(siteHost, ignoreCase = true)) LinkTarget.Site
            else LinkTarget.External(toHttps(url))
    }

    /** 要交给 WebView 打开的原网页地址。 */
    fun toWebUrl(link: String): String = toHttps(toFullUrl(link))

    // 应用禁止明文流量（中文站除外），这些站点本身也会把 http 跳到 https
    private fun toHttps(url: String): String = url.replaceFirst(insecureScheme, "https://")


    fun toFullUrl(link: String): String {
        val target = link.replaceFirst(fileScheme, "")
        return if (absoluteLink.containsMatchIn(target)) target else "$SCP_SITE_URL$target"
    }

    fun toLocalLink(requestUrl: String): String = normalizeLink(requestUrl)

    fun toApiPath(link: String): String = normalizeLink(link).removePrefix("/")

    private val siteHost = SCP_SITE_URL.substringAfter("//")
    private val webAuthority = Regex("^https?://([^/?#]+)", RegexOption.IGNORE_CASE)
    private val hostWithoutScheme = Regex("^(?:file://(?!/)|//)", RegexOption.IGNORE_CASE)
    private val insecureScheme = Regex("^(?:http://|file://(?!/)|//)", RegexOption.IGNORE_CASE)
    private val fileScheme = Regex("^file://(?=/)", RegexOption.IGNORE_CASE)
    private val absoluteLink = Regex("^(https?://|//)", RegexOption.IGNORE_CASE)
}
