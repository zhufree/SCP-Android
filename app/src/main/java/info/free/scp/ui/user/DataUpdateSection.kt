package info.free.scp.ui.user

import android.os.SystemClock
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.data.update.DataUpdateState
import info.free.scp.data.update.DetailPart
import info.free.scp.data.update.MIB
import info.free.scp.data.update.PartAction
import info.free.scp.data.update.TransferKind
import info.free.scp.data.update.TransferPhase
import info.free.scp.data.update.TransferProgress
import info.free.scp.data.update.catalogDate
import info.free.scp.data.update.pendingPartDownloads
import kotlinx.coroutines.delay

@Composable
internal fun UpdateRow(state: DataUpdateState, onCheck: () -> Unit, onCancel: () -> Unit) {
    val mono = FontFamily.Monospace
    val legacyDate = stringResource(R.string.settings_catalog_date_legacy)
    val catalogLine = state.catalog?.let {
        stringResource(R.string.settings_catalog_version, catalogDate(it) ?: legacyDate)
    } ?: stringResource(R.string.settings_catalog_unknown)
    val pendingLine = state.stagedCatalog?.let {
        stringResource(R.string.settings_catalog_pending, catalogDate(it) ?: legacyDate)
    }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(enabled = !state.busy, role = Role.Button, onClick = onCheck)
                .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_check_update),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )
                Text(
                    text = catalogLine,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontFamily = mono
                )
                if (pendingLine != null) {
                    Text(
                        text = pendingLine,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontFamily = mono
                    )
                }
                if (state.transfer == null && state.status.isNotEmpty()) {
                    Text(
                        text = state.status,
                        color = if (state.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            Box(modifier = Modifier.padding(start = 12.dp), contentAlignment = Alignment.Center) {
                if (state.busy) {
                    if (state.transfer == null) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                } else {
                    FilledTonalButton(onClick = onCheck) {
                        Text(
                            text = stringResource(
                                if (state.failed &&
                                    (state.lastTransferKind == null || state.lastTransferKind == TransferKind.CATALOG)
                                ) {
                                    R.string.settings_check_retry
                                } else R.string.settings_check_action
                            )
                        )
                    }
                }
            }
        }
        val transfer = state.transfer
        if (transfer != null) {
            UpdateTransferRow(transfer, state.cancellingDownload, onCancel)
        } else if (state.busy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
internal fun UpdateTransferRow(progress: TransferProgress, cancelling: Boolean, onCancel: () -> Unit) {
    val context = LocalContext.current
    val phaseLabel = when {
        cancelling && progress.phase == TransferPhase.MERGING -> R.string.settings_transfer_cancel_after_merge
        cancelling -> R.string.settings_transfer_cancelling
        progress.switchingSource -> R.string.settings_transfer_switching
        progress.phase == TransferPhase.MERGING -> R.string.settings_transfer_merging
        progress.phase == TransferPhase.VERIFYING -> R.string.settings_transfer_verifying
        else -> R.string.settings_transfer_downloading
    }
    val showActivity = cancelling || progress.switchingSource || progress.phase != TransferPhase.DOWNLOADING
    val sampleTime = progress.rateSampleElapsedMillis
    val rateIsCurrent by produceState(initialValue = false, key1 = sampleTime) {
        val remaining = sampleTime?.let { 3_000 - (SystemClock.elapsedRealtime() - it) } ?: 0
        value = remaining > 0
        if (remaining > 0) {
            delay(remaining)
            value = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (progress.kind == TransferKind.CATALOG) {
                    stringResource(R.string.settings_transfer_catalog)
                } else {
                    stringResource(
                        R.string.settings_parts_batch_progress,
                        progress.partIndex, progress.partCount, progress.partLabel
                    )
                },
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            FilledTonalButton(onClick = onCancel, enabled = !cancelling) {
                Text(stringResource(R.string.settings_parts_batch_cancel))
            }
        }
        LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
        Text(
            text = stringResource(
                R.string.settings_transfer_bytes, progress.percent,
                progress.receivedBytes.toDouble() / MIB,
                progress.totalBytes.toDouble() / MIB
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showActivity) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
            }
            Text(stringResource(phaseLabel), fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (!cancelling && rateIsCurrent) {
            progress.bytesPerSecond?.let { speed ->
                val rate = Formatter.formatFileSize(context, speed)
                val eta = progress.remainingSeconds
                Text(
                    text = if (eta == null) stringResource(R.string.settings_transfer_rate, rate)
                    else stringResource(R.string.settings_transfer_rate_eta, rate, DateUtils.formatElapsedTime(eta)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
internal fun PartsBannerRow(banner: PartsBanner) {
    val (icon: ImageVector, textRes) = when (banner) {
        PartsBanner.INVENTORY_UNAVAILABLE -> Icons.Outlined.Warning to R.string.settings_parts_banner_inventory_unavailable
        PartsBanner.REBUILD_DETAIL -> Icons.Outlined.Warning to R.string.settings_parts_banner_rebuild_detail
        PartsBanner.FULL_IMPORT -> Icons.Outlined.Info to R.string.settings_parts_banner_full_import
        PartsBanner.LEGACY_PENDING -> Icons.Outlined.Info to R.string.settings_parts_banner_legacy_pending
        PartsBanner.REINSTALL -> Icons.Outlined.Warning to R.string.settings_parts_banner_reinstall
        PartsBanner.OBSOLETE -> Icons.Outlined.Warning to R.string.settings_parts_banner_obsolete
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(textRes),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
internal fun EmptyParts() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_parts_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
internal fun PartBatchRow(state: DataUpdateState, onInstall: () -> Unit) {
    val pending = pendingPartDownloads(state.parts, state.partActions)
    val skipped = state.partActions.values.count { it == PartAction.TOO_LARGE }
    val downloadBytes = state.transfer?.takeIf { it.kind == TransferKind.ALL_PARTS }?.totalBytes
        ?: pending.sumOf { it.file.size }
    val retry = state.failed && state.lastTransferKind == TransferKind.ALL_PARTS

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 按钮自带 48dp 触控高度，上下各 4dp 即设计稿的 56dp 行高
            .padding(start = 16.dp, top = 4.dp, end = 12.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.settings_parts_batch_size, downloadBytes.toDouble() / MIB),
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Button(onClick = onInstall, enabled = canInstallParts(state) && pending.isNotEmpty()) {
                Text(stringResource(if (retry) R.string.settings_transfer_retry else R.string.settings_parts_batch_download))
            }
        }
        if (skipped > 0) {
            Text(
                text = stringResource(R.string.settings_parts_batch_oversized, skipped),
                modifier = Modifier.padding(bottom = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
internal fun PartRow(state: DataUpdateState, part: DetailPart, onInstall: () -> Unit) {
    val status = partRowStatus(state, part.id)
    val enabled = isPartActionEnabled(state, part.id)
    val statusLabel = when (status) {
        PartRowStatus.UNKNOWN -> stringResource(R.string.settings_part_unknown)
        PartRowStatus.INSTALLED -> stringResource(R.string.settings_part_installed)
        PartRowStatus.UPDATE -> stringResource(R.string.settings_part_update_available)
        PartRowStatus.NOT_INSTALLED -> stringResource(R.string.settings_part_not_installed)
        PartRowStatus.TOO_LARGE -> stringResource(R.string.settings_part_too_large)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onInstall)
            .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = part.label, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
            Text(
                text = stringResource(R.string.detail_part_summary, part.file.size.toDouble() / MIB, statusLabel),
                color = if (status == PartRowStatus.UPDATE) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Box(modifier = Modifier.padding(start = 12.dp), contentAlignment = Alignment.Center) {
            when (status) {
                PartRowStatus.INSTALLED -> Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.settings_part_installed),
                    modifier = Modifier.padding(8.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                PartRowStatus.UPDATE -> Button(onClick = onInstall, enabled = enabled) {
                    Text(stringResource(R.string.settings_part_action_update))
                }
                PartRowStatus.TOO_LARGE -> Unit
                else -> FilledTonalButton(onClick = onInstall, enabled = enabled) {
                    Text(stringResource(R.string.settings_part_action_install))
                }
            }
        }
    }
}
