package info.free.scp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.SCPConstants
import info.free.scp.data.settings.DETAIL_TEXT_SIZES
import info.free.scp.ui.common.GroupCard
import info.free.scp.ui.common.GroupLabel
import info.free.scp.ui.common.RowDivider
import info.free.scp.ui.common.SwitchRow

@Composable
internal fun SettingsScreen(
    hideFinished: Boolean,
    onHideFinishedChange: (Boolean) -> Unit,
    textSize: Int,
    onTextSizeChange: (Int) -> Unit,
    onTextSizeChangeFinished: (Int) -> Unit,
    hanzType: Int,
    onHanzTypeChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item { GroupLabel(stringResource(R.string.category_settings)) }
        item {
            GroupCard {
                SwitchRow(
                    title = stringResource(R.string.hide_finished_article),
                    summary = stringResource(R.string.settings_hide_finished_summary),
                    checked = hideFinished,
                    onCheckedChange = onHideFinishedChange
                )
            }
        }
        item { GroupLabel(stringResource(R.string.settings_group_reading)) }
        item {
            GroupCard {
                FontSizeRow(
                    textSize = textSize,
                    onChange = onTextSizeChange,
                    onChangeFinished = onTextSizeChangeFinished
                )
                RowDivider()
                HanzRow(hanzType = hanzType, onChange = onHanzTypeChange)
            }
        }
    }
}

@Composable
private fun FontSizeRow(textSize: Int, onChange: (Int) -> Unit, onChangeFinished: (Int) -> Unit) {
    val lastIndex = DETAIL_TEXT_SIZES.lastIndex
    val selectedIndex = DETAIL_TEXT_SIZES.indexOf(textSize).coerceAtLeast(0)
    // 有 steps 时 Slider 只会给出档位上的值，所以直接以档位下标作为 value
    val shownIndex = selectedIndex
    // onValueChangeFinished 在重组之前触发（点按时紧接着 onValueChange），不能读取重组后的 textSize，
    // 否则会把上一档写进偏好；这里同步记录最新选择。
    var latestSize by remember { mutableIntStateOf(textSize) }
    Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.font_size_setting),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = stringResource(R.string.settings_font_size_value, DETAIL_TEXT_SIZES[shownIndex]),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Slider(
            value = shownIndex.toFloat(),
            onValueChange = {
                latestSize = DETAIL_TEXT_SIZES[Math.round(it).coerceIn(0, lastIndex)]
                onChange(latestSize)
            },
            onValueChangeFinished = { onChangeFinished(latestSize) },
            valueRange = 0f..lastIndex.toFloat(),
            steps = lastIndex - 1
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DETAIL_TEXT_SIZES.forEachIndexed { index, size ->
                val current = index == shownIndex
                Text(
                    text = size.toString(),
                    color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun HanzRow(hanzType: Int, onChange: (Int) -> Unit) {
    val options = listOf(
        SCPConstants.SIMPLE to stringResource(R.string.settings_hanz_simplified),
        SCPConstants.TRADITIONAL to stringResource(R.string.settings_hanz_traditional)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.traditional_setting),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp
        )
        SingleChoiceSegmentedButtonRow {
            options.forEachIndexed { index, (type, label) ->
                SegmentedButton(
                    selected = hanzType == type,
                    onClick = { onChange(type) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size)
                ) {
                    Text(text = label, fontSize = 14.sp)
                }
            }
        }
    }
}
