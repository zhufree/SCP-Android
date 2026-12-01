package info.free.scp.ui.tag

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.components.CommonTopBar
import info.free.scp.ui.MainTheme
import info.free.scp.ui.common.ContainerShape
import info.free.scp.ui.common.outlinedContainerBorder
import info.free.scp.ui.common.outlinedContainerColors
import info.free.scp.util.ThemeUtil
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.launch

private const val MODE_HEAT = 0
private const val MODE_INITIAL = 1

/** 全部标签：顶部搜索 + “按热度 / 按首字母”两种浏览方式，列表是可回收的两列网格。 */
@Composable
fun AllTagsScreen(
    tagMap: Map<String, Int>,
    onOpenTag: (String) -> Unit,
    onBackPressed: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableIntStateOf(MODE_HEAT) }
    val tags = remember(tagMap) { toTagCounts(tagMap) }
    val searching = query.isNotBlank()
    // 两种浏览方式和搜索结果各自保留滚动位置
    val heatState = rememberLazyGridState()
    val initialState = rememberLazyGridState()
    val searchState = remember(query) { LazyGridState() }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(Color(ThemeUtil.toolbarBg))) {
                CommonTopBar(
                    title = stringResource(R.string.all_tags),
                    onBackPressed = onBackPressed
                )
                TagSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                )
                if (!searching) {
                    ModeTabs(selected = mode, onSelected = { mode = it })
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        // 键盘弹出时缩短列表，保证最后几项能滚到键盘上方
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .imePadding()
        when {
            tags.isEmpty() -> LoadingState(contentModifier)
            searching -> {
                val results = remember(tags, query) { searchTags(tags, query) }
                if (results.isEmpty()) {
                    Box(modifier = contentModifier, contentAlignment = Alignment.TopCenter) {
                        Text(
                            text = stringResource(R.string.tags_search_empty),
                            modifier = Modifier.padding(32.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    val label = stringResource(R.string.tags_search_result, results.size)
                    TagGrid(
                        sections = listOf(TagSection(label, results)),
                        state = searchState,
                        onOpenTag = onOpenTag,
                        showSectionCount = false,
                        modifier = contentModifier
                    )
                }
            }

            mode == MODE_HEAT -> {
                val sections = remember(tags) { sectionsByHeat(tags) }
                TagGrid(
                    sections = sections,
                    state = heatState,
                    onOpenTag = onOpenTag,
                    modifier = contentModifier
                )
            }

            else -> {
                val sections = remember(tags) {
                    val collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE)
                    sectionsByInitial(tags, { a, b -> collator.compare(a, b) }, pinyinInitialResolver())
                }
                InitialBrowser(
                    sections = sections,
                    state = initialState,
                    onOpenTag = onOpenTag,
                    modifier = contentModifier
                )
            }
        }
    }
}

@Composable
private fun TagSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.tags_search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.home_search_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTabs(selected: Int, onSelected: (Int) -> Unit) {
    val onToolbar = Color(ThemeUtil.onToolbar)
    val titles = listOf(R.string.tags_mode_heat, R.string.tags_mode_initial)
    PrimaryTabRow(
        selectedTabIndex = selected,
        containerColor = Color(ThemeUtil.toolbarBg),
        contentColor = onToolbar,
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selected, matchContentSize = true),
                width = androidx.compose.ui.unit.Dp.Unspecified,
                height = 3.dp,
                color = onToolbar
            )
        },
        divider = {}
    ) {
        titles.forEachIndexed { index, titleRes ->
            Tab(
                selected = selected == index,
                onClick = { onSelected(index) },
                selectedContentColor = onToolbar,
                unselectedContentColor = onToolbar.copy(alpha = 0.72f),
                text = { Text(text = stringResource(titleRes), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            )
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Text(
            text = stringResource(R.string.loading),
            modifier = Modifier.padding(top = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun TagGrid(
    sections: List<TagSection>,
    state: LazyGridState,
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier,
    showSectionCount: Boolean = true,
    endPadding: Int = 16
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        modifier = modifier,
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = endPadding.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sections.forEach { section ->
            item(
                key = "header-${section.label}",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "header"
            ) {
                SectionHeader(
                    label = section.label,
                    count = if (showSectionCount) section.tags.size else null
                )
            }
            items(section.tags, key = { it.name }, contentType = { "tag" }) { tag ->
                TagCell(tag = tag, onClick = { onOpenTag(tag.name) })
            }
        }
    }
}

@Composable
private fun SectionHeader(label: String, count: Int?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (count != null) {
            Text(
                text = stringResource(R.string.tags_section_count, count),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun TagCell(tag: TagCount, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = ContainerShape,
        colors = outlinedContainerColors(),
        border = outlinedContainerBorder()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tag.name,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tag.count.toString(),
                modifier = Modifier.padding(start = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

/** 首字母视图：左侧网格 + 右侧字母索引条（点按或上下滑动跳到对应分组）。 */
@Composable
private fun InitialBrowser(
    sections: List<TagSection>,
    state: LazyGridState,
    onOpenTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    // 每个分组标题在扁平列表中的下标
    val headerPositions = remember(sections) {
        sections.runningFold(0) { position, section -> position + section.tags.size + 1 }
    }
    val currentSection = headerPositions.indexOfLast { it <= state.firstVisibleItemIndex }
        .coerceIn(0, (sections.size - 1).coerceAtLeast(0))
    Row(modifier = modifier) {
        TagGrid(
            sections = sections,
            state = state,
            onOpenTag = onOpenTag,
            endPadding = 4,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        IndexBar(
            labels = sections.map { it.label },
            selected = currentSection,
            onSelect = { index -> scope.launch { state.scrollToItem(headerPositions[index]) } }
        )
    }
}

@Composable
private fun IndexBar(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val select by rememberUpdatedState(onSelect)
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = (labels.size * 22).dp)
                .fillMaxHeight()
                // 按下即跳转，滑动和抬手位置都跟随，点按与拖动走同一套处理
                .pointerInput(labels) {
                    awaitEachGesture {
                        var last = -1
                        fun jump(y: Float) {
                            val index = (y / size.height * labels.size).toInt().coerceIn(0, labels.size - 1)
                            if (index != last) {
                                last = index
                                select(index)
                            }
                        }
                        val down = awaitFirstDown()
                        down.consume()
                        jump(down.position.y)
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach {
                                jump(it.position.y)
                                it.consume()
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
            labels.forEachIndexed { index, label ->
                val active = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        // 触摸由整列处理；这里只给读屏提供可点击的语义
                        .semantics {
                            role = Role.Button
                            onClick {
                                onSelect(index)
                                true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AllTagsScreenPreview() {
    MainTheme {
        AllTagsScreen(
            tagMap = mapOf("scp" to 16141, "原创" to 13484, "euclid" to 5084, "_蛇之手" to 51),
            onOpenTag = {},
            onBackPressed = {}
        )
    }
}
