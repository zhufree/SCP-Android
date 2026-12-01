package info.free.scp.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.bean.FeedModel
import info.free.scp.components.CommonTopBar
import info.free.scp.ui.MainTheme
import info.free.scp.ui.common.LazyGroupedRow
import info.free.scp.ui.common.SectionTitleRow
import info.free.scp.ui.common.numberedTitle
import info.free.scp.ui.home.isPositiveRank

/** 单个评分榜：带名次的分组列表，右侧显示评分。 */
@Composable
fun TopRatedFeedScreen(
    title: String,
    feedList: List<FeedModel>,
    onBackPressed: () -> Unit,
    onOpenFeed: (FeedModel) -> Unit
) {
    Scaffold(
        topBar = {
            CommonTopBar(
                title = title,
                onBackPressed = onBackPressed
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (feedList.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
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
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    SectionTitleRow(
                        title = stringResource(R.string.list_total_count, feedList.size),
                        tag = stringResource(R.string.top_rated_section_en)
                    )
                }
                itemsIndexed(feedList, key = { _, feed -> feed.link }) { index, feed ->
                    LazyGroupedRow(
                        isFirst = index == 0,
                        isLast = index == feedList.lastIndex,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        RankedRow(position = index + 1, feed = feed, onClick = { onOpenFeed(feed) })
                    }
                }
            }
        }
    }
}

@Composable
private fun RankedRow(position: Int, feed: FeedModel, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val positionLabel = stringResource(R.string.top_rated_rank_position, position)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(start = 8.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                // 前三名用底色突出
                .background(if (position <= 3) scheme.primaryContainer else Color.Transparent)
                .semantics { contentDescription = positionLabel },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = position.toString(),
                color = if (position <= 3) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                fontSize = if (position < 1000) 13.sp else 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = numberedTitle(feed.title),
                color = scheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (feed.createdTime.isNotBlank()) {
                Text(
                    text = feed.createdTime,
                    modifier = Modifier.padding(top = 2.dp),
                    color = scheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        Text(
            text = feed.rank,
            color = if (isPositiveRank(feed.rank)) scheme.primary else scheme.onSurfaceVariant,
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TopRatedFeedScreenPreview() {
    MainTheme {
        TopRatedFeedScreen(
            title = "最受欢迎的原创SCP",
            feedList = listOf(
                FeedModel("SCP-CN-001 - 示例", "/scp-cn-001", "2026-06-23", "+512"),
                FeedModel("一个很长很长的标题，用来检查两行换行时名次与评分是否仍然对齐", "/example", "2026-06-22", "+42")
            ),
            onBackPressed = {},
            onOpenFeed = {}
        )
    }
}
