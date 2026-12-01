package info.free.scp.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.SCPConstants
import info.free.scp.components.CommonTopBar
import info.free.scp.ui.MainTheme
import info.free.scp.ui.common.GroupCard
import info.free.scp.ui.common.RowDivider
import info.free.scp.ui.common.SectionTitleRow

private data class TopRatedEntry(
    val feedType: Int,
    val titleRes: Int,
    val icon: ImageVector
)

private val topRatedEntries = listOf(
    TopRatedEntry(SCPConstants.TOP_RATED_ALL, R.string.top_rated_all_entry, Icons.Outlined.EmojiEvents),
    TopRatedEntry(SCPConstants.TOP_RATED_SCP, R.string.top_rated_scp, Icons.Outlined.Description),
    TopRatedEntry(SCPConstants.TOP_RATED_TALES, R.string.top_rated_tale, Icons.Outlined.AutoStories),
    TopRatedEntry(SCPConstants.TOP_RATED_GOI, R.string.top_rated_goi, Icons.Outlined.Groups),
    TopRatedEntry(SCPConstants.TOP_RATED_WANDERS, R.string.top_rated_wanderer, Icons.Outlined.LocalLibrary)
)

@Composable
fun TopRatedMenuScreen(
    showTopBar: Boolean,
    onBackPressed: () -> Unit,
    onOpenFeedType: (Int) -> Unit
) {
    Scaffold(
        topBar = {
            if (showTopBar) {
                CommonTopBar(
                    title = stringResource(R.string.top_rated_all),
                    onBackPressed = onBackPressed
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            SectionTitleRow(
                title = stringResource(R.string.top_rated_section),
                tag = stringResource(R.string.top_rated_section_en)
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GroupCard {
                    topRatedEntries.forEachIndexed { index, entry ->
                        if (index > 0) RowDivider()
                        TopRatedEntryRow(entry = entry, onClick = { onOpenFeedType(entry.feedType) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TopRatedEntryRow(entry: TopRatedEntry, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = entry.icon, contentDescription = null, tint = scheme.onPrimaryContainer)
        }
        Text(
            text = stringResource(entry.titleRes),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            color = scheme.onSurface,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = scheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TopRatedMenuScreenPreview() {
    MainTheme {
        TopRatedMenuScreen(
            showTopBar = true,
            onBackPressed = {},
            onOpenFeedType = {}
        )
    }
}
