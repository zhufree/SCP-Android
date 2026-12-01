package info.free.scp.view.tag

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.bean.ScpModel
import info.free.scp.components.CommonTopBar
import info.free.scp.ui.common.LazyGroupedRow
import info.free.scp.ui.common.SectionTitleRow
import info.free.scp.ui.common.numberedTitle
import info.free.scp.ui.tag.otherTagsLine

@Composable
fun TagResultScreen(
    tagViewModel: TagViewModel,
    tagName: String,
    navigateToDetail: (link: String) -> Unit,
    tagTextProvider: (link: String) -> String? = { link -> tagViewModel.getTagText(link) },
    onBackPressed: () -> Unit
) {
    val scpResult by tagViewModel.tagScpList.observeAsState()
    Scaffold(
        topBar = {
            CommonTopBar(stringResource(R.string.tag_detail_title, tagName)) {
                onBackPressed()
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        val scpList = scpResult.orEmpty()
        if (scpList.isEmpty()) {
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
                        title = stringResource(R.string.list_total_count, scpList.size),
                        tag = stringResource(R.string.tag_detail_en)
                    )
                }
                itemsIndexed(scpList) { index, scp ->
                    LazyGroupedRow(
                        isFirst = index == 0,
                        isLast = index == scpList.lastIndex,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        TagScpRow(
                            scp = scp,
                            tagName = tagName,
                            tagTextProvider = tagTextProvider,
                            onClick = { navigateToDetail(scp.link) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagScpRow(
    scp: ScpModel,
    tagName: String,
    tagTextProvider: (link: String) -> String?,
    onClick: () -> Unit
) {
    // 按链接缓存，避免每次重组都查一次本地库
    val otherTags = remember(scp.link, tagName) { otherTagsLine(tagTextProvider(scp.link), tagName) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = numberedTitle(scp.title),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (otherTags.isNotEmpty()) {
            Text(
                text = otherTags,
                modifier = Modifier.padding(top = 2.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
