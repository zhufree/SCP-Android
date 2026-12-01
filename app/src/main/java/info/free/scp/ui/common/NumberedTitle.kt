package info.free.scp.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import info.free.scp.ui.home.scpNumberLength

/** 标题开头的 SCP 编号套用等宽字，与首页列表一致。 */
@Composable
internal fun numberedTitle(title: String): AnnotatedString = remember(title) {
    val numberLength = scpNumberLength(title)
    buildAnnotatedString {
        if (numberLength > 0) {
            withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                append(title.substring(0, numberLength))
            }
        }
        append(title.substring(numberLength))
    }
}
