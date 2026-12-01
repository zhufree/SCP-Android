package info.free.scp.ui.random

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
fun RandomScreen(
    title: String,
    randomList: List<ScpItemModel>,
    onBackPressed: () -> Unit,
    onRefresh: () -> Unit,
    onAddMore: () -> Unit,
    onOpenRandom: (ScpItemModel, Int) -> Unit
) {
    Scaffold(
        topBar = {
            CommonTopBar(
                title = title,
                onBackPressed = onBackPressed
            )
        },
        bottomBar = {
            RandomActionBar(onRefresh = onRefresh, onAddMore = onAddMore)
        },
        containerColor = Color(ThemeUtil.containerBg)
    ) { padding ->
        LazyColumn(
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

/** 固定在底部的操作栏：不再浮在列表上遮挡内容。左“刷新”（换掉当前列表），右“再来一组”（追加）。 */
@Composable
private fun RandomActionBar(onRefresh: () -> Unit, onAddMore: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    RandomButtonContent(Icons.Outlined.Refresh, stringResource(R.string.random_refresh))
                }
                Button(
                    onClick = onAddMore,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    RandomButtonContent(Icons.Outlined.Add, stringResource(R.string.random_more))
                }
            }
        }
    }
}

@Composable
private fun RandomButtonContent(icon: ImageVector, text: String) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    Text(text = text, fontSize = 15.sp)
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
            onRefresh = {},
            onAddMore = {},
            onOpenRandom = { _, _ -> }
        )
    }
}
