package info.free.scp.ui.tag

/** 全部标签页的纯数据整理：热度分档、首字母分组、搜索，以及单个标签页的“其他标签”文字。 */
internal data class TagCount(val name: String, val count: Int)

internal data class TagSection(val label: String, val tags: List<TagCount>)

/** 不属于任何字母的分组（数字、假名等），固定排在最后。 */
internal const val OTHER_INITIAL = "#"

private val heatBands = listOf(
    1000 to "1000 篇以上",
    500 to "500 – 999 篇",
    100 to "100 – 499 篇",
    50 to "50 – 99 篇",
    10 to "10 – 49 篇",
    Int.MIN_VALUE to "10 篇以下"
)

private val byHeat = compareByDescending<TagCount> { it.count }.thenBy { it.name }

internal fun toTagCounts(tags: Map<String, Int>): List<TagCount> =
    tags.map { TagCount(it.key, it.value) }.sortedWith(byHeat)

/** 按篇数分档，档内从多到少；空档不返回。 */
internal fun sectionsByHeat(tags: List<TagCount>): List<TagSection> {
    val grouped = tags.sortedWith(byHeat).groupBy { tag ->
        heatBands.first { tag.count >= it.first }.second
    }
    return heatBands.mapNotNull { (_, label) -> grouped[label]?.let { TagSection(label, it) } }
}

/**
 * 按首字母分组。开头的下划线等符号不参与取首字母（`_蛇之手` 归入 S）。
 * ASCII 字母直接取大写，数字归入 [OTHER_INITIAL]，其余（汉字等）交给 [initialOfNonAscii]。
 */
internal fun sectionsByInitial(
    tags: List<TagCount>,
    nameOrder: Comparator<String>,
    initialOfNonAscii: (String) -> String
): List<TagSection> {
    val grouped = tags.groupBy { tagInitial(it.name, initialOfNonAscii) }
    return grouped.keys
        .sortedWith(compareBy<String> { it == OTHER_INITIAL }.thenBy { it })
        .map { initial ->
            TagSection(
                initial,
                grouped.getValue(initial).sortedWith { a, b ->
                    nameOrder.compare(sortName(a.name), sortName(b.name))
                }
            )
        }
}

private fun sortName(name: String): String = name.dropWhile { !it.isLetterOrDigit() }

internal fun tagInitial(name: String, initialOfNonAscii: (String) -> String): String {
    val body = sortName(name)
    val first = body.firstOrNull() ?: return OTHER_INITIAL
    return when {
        first in 'a'..'z' || first in 'A'..'Z' -> first.uppercaseChar().toString()
        first.isDigit() -> OTHER_INITIAL
        else -> initialOfNonAscii(body)
    }
}

/** 忽略大小写的包含匹配：完全相同排最前，其次前缀匹配，同级按篇数从多到少。 */
internal fun searchTags(tags: List<TagCount>, query: String): List<TagCount> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return emptyList()
    return tags.filter { it.name.contains(keyword, ignoreCase = true) }
        .sortedWith(
            compareBy<TagCount> {
                when {
                    it.name.equals(keyword, ignoreCase = true) -> 0
                    it.name.startsWith(keyword, ignoreCase = true) -> 1
                    else -> 2
                }
            }.then(byHeat)
        )
}

/** `euclid,scp,原创` → `scp · 原创`（去掉当前正在浏览的标签）。 */
internal fun otherTagsLine(tagText: String?, currentTag: String): String =
    tagText.orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != currentTag }
        .joinToString(" · ")
