package info.free.scp.ui.tag

import org.junit.Assert.assertEquals
import org.junit.Test

class TagIndexTest {
    private val tags = toTagCounts(
        mapOf(
            "scp" to 1200,
            "原创" to 1000,
            "safe" to 999,
            "_蛇之手" to 51,
            "Sarkic" to 10,
            "2020愚人节" to 9,
            "safety" to 1
        )
    )

    private val initials: (String) -> String = { name ->
        mapOf('原' to "Y", '蛇' to "S")[name.first()] ?: OTHER_INITIAL
    }

    @Test
    fun heatSectionsSplitAtBandEdgesAndSkipEmptyBands() {
        val sections = sectionsByHeat(tags)

        assertEquals(
            listOf("1000 篇以上", "500 – 999 篇", "50 – 99 篇", "10 – 49 篇", "10 篇以下"),
            sections.map { it.label }
        )
        assertEquals(listOf("scp", "原创"), sections.first().tags.map { it.name })
        assertEquals(listOf("2020愚人节", "safety"), sections.last().tags.map { it.name })
        assertEquals(tags.size, sections.sumOf { it.tags.size })
    }

    @Test
    fun initialSectionsIgnoreLeadingSymbolsAndPutOthersLast() {
        val sections = sectionsByInitial(tags, String.CASE_INSENSITIVE_ORDER, initials)

        assertEquals(listOf("S", "Y", OTHER_INITIAL), sections.map { it.label })
        assertEquals(
            listOf("safe", "safety", "Sarkic", "scp", "_蛇之手"),
            sections.first().tags.map { it.name }
        )
        assertEquals(listOf("2020愚人节"), sections.last().tags.map { it.name })
    }

    @Test
    fun symbolOnlyTagFallsIntoOtherSection() {
        assertEquals(OTHER_INITIAL, tagInitial("__", initials))
    }

    @Test
    fun searchRanksExactThenPrefixThenContains() {
        assertEquals(listOf("safe", "safety"), searchTags(tags, " SAFE ").map { it.name })
        assertEquals(listOf("scp", "safe", "Sarkic", "safety"), searchTags(tags, "s").map { it.name })
        assertEquals(listOf("_蛇之手"), searchTags(tags, "蛇").map { it.name })
        assertEquals(emptyList<TagCount>(), searchTags(tags, "  "))
    }

    @Test
    fun otherTagsLineDropsCurrentTagAndBlanks() {
        assertEquals("scp · 原创", otherTagsLine("euclid, scp,,原创", "euclid"))
        assertEquals("", otherTagsLine("euclid", "euclid"))
        assertEquals("", otherTagsLine(null, "euclid"))
    }
}
