package info.free.scp.ui.random

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.util.normalizeLink
import info.free.scp.R
import info.free.scp.bean.ScpItemModel
import info.free.scp.components.CommonTopBar
import info.free.scp.ui.MainTheme
import info.free.scp.util.ThemeUtil
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

@Composable
fun RandomScreen(
    title: String,
    randomList: List<ScpItemModel>,
    onBackPressed: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenRandom: (ScpItemModel, Int) -> Unit
) {
    val listState = rememberLazyListState()
    val itemCount by rememberUpdatedState(randomList.size)
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState) {
        // 总数和末项取自同一轮布局；布局还没跟上数据时不算到底
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            total.takeIf { it > 0 && it == itemCount && info.visibleItemsInfo.lastOrNull()?.index == it - 1 }
        }
            .filterNotNull()
            .distinctUntilChanged() // 每个总数只触发一次
            .collect { loadMore() }
    }
    Scaffold(
        topBar = {
            CommonTopBar(
                title = title,
                onBackPressed = onBackPressed
            )
        },
        containerColor = Color(ThemeUtil.containerBg)
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(vertical = 3.dp),
            content = {
                itemsIndexed(randomList, key = { _, item -> normalizeLink(item.link) }) { index, item ->
                    RandomListItem(
                        item = item,
                        onClick = { onOpenRandom(item, index) }
                    )
                }
            }
        )
    }
}

@Composable
private fun RandomListItem(
    item: ScpItemModel,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = Color(ThemeUtil.itemBg)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                painter = painterResource(R.drawable.outline_note_black_24dp),
                tint = Color(ThemeUtil.darkText),
                contentDescription = null
            )
            Spacer(Modifier.width(13.dp))
            Text(
                text = item.title,
                color = Color(ThemeUtil.darkText),
                fontSize = 18.sp,
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RandomScreenPreview() {
    MainTheme {
        RandomScreen(
            title = "随机",
            randomList = listOf(
                ScpItemModel().apply {
                    link = "/scp-173"
                    title = "SCP-173 - The Sculpture"
                },
                ScpItemModel().apply {
                    link = "/scp-682"
                    title = "SCP-682 - Hard-to-Destroy Reptile"
                }
            ),
            onBackPressed = {},
            onLoadMore = {},
            onOpenRandom = { _, _ -> }
        )
    }
}
