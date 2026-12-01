package info.free.scp.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp

/**
 * 可回收列表里的“描边容器”分组行：整组看起来是一张 [GroupCard]，但每行仍是独立的 lazy item。
 * 首尾行画圆角，中间行只画左右边线；非首行顶部带左缩进 16dp 的分隔线。
 */
@Composable
internal fun LazyGroupedRow(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val radius = 12.dp
    val shape = RoundedCornerShape(
        topStart = if (isFirst) radius else 0.dp,
        topEnd = if (isFirst) radius else 0.dp,
        bottomStart = if (isLast) radius else 0.dp,
        bottomEnd = if (isLast) radius else 0.dp
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .drawWithContent {
                drawContent()
                val stroke = 1.dp.toPx()
                val corner = radius.toPx()
                // 非首/尾行把圆角矩形向外延伸后裁掉，只留下左右两条边线
                val top = if (isFirst) stroke / 2 else -corner * 2
                val bottom = if (isLast) size.height - stroke / 2 else size.height + corner * 2
                clipRect {
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(stroke / 2, top),
                        size = Size(size.width - stroke, bottom - top),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(stroke)
                    )
                    if (!isFirst) {
                        drawLine(
                            color = outline,
                            start = Offset(16.dp.toPx(), stroke / 2),
                            end = Offset(size.width, stroke / 2),
                            strokeWidth = stroke
                        )
                    }
                }
            }
    ) {
        content()
    }
}
