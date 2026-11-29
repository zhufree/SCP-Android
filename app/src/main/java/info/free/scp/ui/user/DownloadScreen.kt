package info.free.scp.ui.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.data.update.DataUpdateState
import info.free.scp.ui.MainTheme
import info.free.scp.ui.common.GroupCard
import info.free.scp.ui.common.GroupLabel
import info.free.scp.ui.common.RowDivider
import info.free.scp.ui.common.SwitchRow

// “数据更新”标题是列表第一项
private const val DATA_UPDATE_HEADING_INDEX = 0

@Composable
internal fun DownloadScreen(
    updateState: DataUpdateState,
    onCheckUpdate: () -> Unit,
    wifiOnly: Boolean,
    onWifiOnlyChange: (Boolean) -> Unit,
    onInstallPart: (String) -> Unit,
    onInstallAllParts: () -> Unit,
    onCancelDownload: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val transferKind = updateState.transfer?.kind
    LaunchedEffect(transferKind) {
        if (transferKind != null) listState.animateScrollToItem(DATA_UPDATE_HEADING_INDEX)
    }
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 24.dp)
    ) {
        item { GroupLabel(stringResource(R.string.settings_group_data_update)) }
        item {
            GroupCard {
                UpdateRow(state = updateState, onCheck = onCheckUpdate, onCancel = onCancelDownload)
                RowDivider()
                SwitchRow(
                    title = stringResource(R.string.settings_wifi_only),
                    summary = stringResource(R.string.settings_wifi_only_summary),
                    checked = wifiOnly,
                    onCheckedChange = onWifiOnlyChange
                )
            }
        }
        item {
            GroupLabel(
                text = stringResource(R.string.settings_group_detail_parts),
                trailing = if (updateState.parts.isNotEmpty()) {
                    stringResource(
                        R.string.settings_parts_installed_count,
                        installedPartCount(updateState),
                        updateState.parts.size
                    )
                } else null
            )
        }
        item { GroupCaption(stringResource(R.string.local_parts_summary)) }
        item {
            GroupCard {
                partsBanners(updateState).forEach { banner ->
                    PartsBannerRow(banner)
                    RowDivider()
                }
                if (updateState.parts.isEmpty()) {
                    EmptyParts()
                } else {
                    PartBatchRow(updateState, onInstallAllParts)
                }
            }
        }
        if (updateState.parts.isNotEmpty()) {
            // 分块列表单独成块，避免 LazyColumn 里一个超高 item
            item {
                Spacer(Modifier.height(8.dp))
                GroupCard {
                    updateState.parts.forEachIndexed { index, part ->
                        if (index > 0) RowDivider()
                        PartRow(
                            state = updateState,
                            part = part,
                            onInstall = { onInstallPart(part.id) }
                        )
                    }
                }
            }
        }
        item { GroupLabel(stringResource(R.string.local_group_backup)) }
        item {
            GroupCard {
                LinkRow(
                    title = stringResource(R.string.local_backup_create),
                    summary = stringResource(R.string.local_backup_create_summary),
                    onClick = onBackup
                )
                RowDivider()
                LinkRow(
                    title = stringResource(R.string.local_backup_restore),
                    summary = stringResource(R.string.local_backup_restore_summary),
                    onClick = onRestore
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.settings_parts_source),
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

/** 分组标题下的一行说明。 */
@Composable
private fun GroupCaption(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
}

/** 整行可点击、右侧带箭头的列表行。 */
@Composable
private fun LinkRow(title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
            Text(
                text = summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier.padding(start = 12.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DownloadScreenPreview() {
    MainTheme {
        DownloadScreen(
            updateState = DataUpdateState(),
            onCheckUpdate = {},
            wifiOnly = true,
            onWifiOnlyChange = {},
            onInstallPart = {},
            onInstallAllParts = {},
            onCancelDownload = {},
            onBackup = {},
            onRestore = {}
        )
    }
}
