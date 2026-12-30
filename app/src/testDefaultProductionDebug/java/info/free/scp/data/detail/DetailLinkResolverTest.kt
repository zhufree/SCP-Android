package info.free.scp.data.detail

import info.free.scp.SCPConstants.SCP_SITE_URL
import org.junit.Assert.assertEquals
import org.junit.Test

class DetailLinkResolverTest {
    @Test
    fun fullUrlPrefixesLocalDocumentLink() {
        assertEquals(
            "$SCP_SITE_URL/scp-173",
            DetailLinkResolver.toFullUrl("/scp-173")
        )
    }

    @Test
    fun fullUrlKeepsAbsoluteLink() {
        val link = "https://scp-wiki-cn.wikidot.com/scp-173"

        assertEquals(link, DetailLinkResolver.toFullUrl(link))
    }

    @Test
    fun localLinkRemovesSitePrefix() {
        assertEquals(
            "/scp-173",
            DetailLinkResolver.toLocalLink("$SCP_SITE_URL/scp-173")
        )
    }

    @Test
    fun localLinkRemovesFileSchemePrefix() {
        assertEquals(
            "/scp-173",
            DetailLinkResolver.toLocalLink("file:///scp-173")
        )
    }

    @Test
    fun siteAndRelativeLinksAreArticleCandidates() {
        listOf(
            "file:///scp-173",
            "$SCP_SITE_URL/scp-173",
            "HTTPS://SCP-Wiki-CN.wikidot.com/scp-173"
        ).forEach { assertEquals(it, LinkTarget.Site, DetailLinkResolver.classify(it)) }
    }

    @Test
    fun otherHostsAreOpenedAsWebPagesEvenWithTheSamePath() {
        assertEquals(
            LinkTarget.External("https://scp-wiki.wikidot.com/kef-s-personnel-file"),
            DetailLinkResolver.classify("https://scp-wiki.wikidot.com/kef-s-personnel-file")
        )
        assertEquals(
            LinkTarget.External("https://scp-wiki-cn.wdfiles.com/billiths-proposal-ii"),
            DetailLinkResolver.classify("https://scp-wiki-cn.wdfiles.com/billiths-proposal-ii")
        )
        assertEquals(
            LinkTarget.External("https://scp-wiki-cn.wikidot.com.example.org/scp-173"),
            DetailLinkResolver.classify("http://scp-wiki-cn.wikidot.com.example.org/scp-173")
        )
    }

    @Test
    fun insecureAndProtocolRelativeExternalLinksUseHttps() {
        val expected = LinkTarget.External("https://www.wikidot.com/user:info/a")

        assertEquals(expected, DetailLinkResolver.classify("http://www.wikidot.com/user:info/a"))
        assertEquals(expected, DetailLinkResolver.classify("file://www.wikidot.com/user:info/a"))
    }

    @Test
    fun inPageAnchorsStayInTheWebView() {
        assertEquals(LinkTarget.Anchor, DetailLinkResolver.classify("file:///android_asset/#1"))
    }

    @Test
    fun otherSchemesAndBrokenRelativeLinksAreIgnored() {
        listOf("mailto:a@example.org", "tel:123", "about:blank", "file:///android_asset/btn-false")
            .forEach { assertEquals(it, LinkTarget.Unsupported, DetailLinkResolver.classify(it)) }
    }

    @Test
    fun protocolRelativeSiteLinksBecomeHttpsArticleLinks() {
        listOf("//scp-wiki-cn.wikidot.com/scp-173", "file://scp-wiki-cn.wikidot.com/scp-173").forEach {
            val url = DetailLinkResolver.toCanonicalUrl(it)

            assertEquals("https://scp-wiki-cn.wikidot.com/scp-173", url)
            assertEquals(LinkTarget.Site, DetailLinkResolver.classify(it))
            assertEquals("/scp-173", DetailLinkResolver.toLocalLink(url))
            assertEquals("scp-173", DetailLinkResolver.toApiPath(url))
            assertEquals(url, DetailLinkResolver.toWebUrl(url))
        }
    }

    @Test
    fun localFileLinksAreNotRewritten() {
        assertEquals("file:///scp-173", DetailLinkResolver.toCanonicalUrl("file:///scp-173"))
    }

    @Test
    fun webUrlPointsAtTheSiteOverHttps() {
        assertEquals(
            "https://scp-wiki-cn.wikidot.com/kef-s-personnel-file",
            DetailLinkResolver.toWebUrl("file:///kef-s-personnel-file")
        )
    }

    @Test
    fun apiPathRemovesLeadingSlash() {
        assertEquals("scp-173", DetailLinkResolver.toApiPath("/scp-173"))
    }
}
