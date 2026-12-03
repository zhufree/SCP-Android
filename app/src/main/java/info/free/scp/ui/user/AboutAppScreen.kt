package info.free.scp.ui.user

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.components.CommonTopBar
import info.free.scp.ui.MainTheme
import info.free.scp.ui.common.ContainerShape
import info.free.scp.ui.common.GroupCard
import info.free.scp.ui.common.RowDivider
import info.free.scp.ui.common.SectionTitleRow
import info.free.scp.ui.common.outlinedContainerBorder
import info.free.scp.ui.common.outlinedContainerColors
import info.free.scp.util.ThemeUtil

@Composable
fun AboutAppScreen(
    notice: String,
    versionName: String,
    onBackPressed: () -> Unit,
    onOpenSite: () -> Unit,
    onOpenQqGroup: () -> Unit,
    onOpenQqChannel: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenCopyrightLink: (String) -> Unit,
    hasCrashLog: Boolean = false,
    onCopyCrashLog: () -> Unit = {},
    onShareCrashLog: () -> Unit = {}
) {
    var showCopyright by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            CommonTopBar(
                title = stringResource(R.string.instructions),
                onBackPressed = onBackPressed
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp, bottom = 24.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                AppCard(versionName = versionName)
                Spacer(Modifier.height(16.dp))
                NoticeCard(notice = notice)
            }
            Spacer(Modifier.height(8.dp))
            SectionTitleRow(
                title = stringResource(R.string.about_links),
                tag = stringResource(R.string.about_links_en)
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GroupCard {
                    LinkRow(Icons.Outlined.Language, stringResource(R.string.scp_wiki_site), true, onOpenSite)
                    RowDivider()
                    LinkRow(Icons.Outlined.Groups, stringResource(R.string.contact_qq_group), true, onOpenQqGroup)
                    RowDivider()
                    LinkRow(Icons.Outlined.Forum, stringResource(R.string.scp_channel), true, onOpenQqChannel)
                }
            }
            Spacer(Modifier.height(8.dp))
            SectionTitleRow(
                title = stringResource(R.string.about_intro),
                tag = stringResource(R.string.about_intro_en)
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GroupCard {
                    // 字符串资源里的换行后带缩进空格，逐行去掉
                    Text(
                        text = stringResource(R.string.user_notice).lines().joinToString("\n") { it.trim() },
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SectionTitleRow(
                title = stringResource(R.string.about_legal),
                tag = stringResource(R.string.about_legal_en)
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GroupCard {
                    LinkRow(Icons.Outlined.Copyright, stringResource(R.string.copyright), false) {
                        showCopyright = true
                    }
                    RowDivider()
                    LinkRow(
                        Icons.Outlined.PrivacyTip,
                        stringResource(R.string.privacy_agreement),
                        false,
                        onOpenPrivacy
                    )
                }
            }
            if (hasCrashLog) {
                Spacer(Modifier.height(8.dp))
                SectionTitleRow(
                    title = stringResource(R.string.about_diagnostics),
                    tag = stringResource(R.string.about_diagnostics_en)
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    GroupCard {
                        LinkRow(Icons.Outlined.ContentCopy, stringResource(R.string.about_crash_copy), false, onCopyCrashLog)
                        RowDivider()
                        LinkRow(Icons.Outlined.Share, stringResource(R.string.about_crash_share), false, onShareCrashLog)
                    }
                }
            }
        }
    }

    if (showCopyright) {
        CopyrightDialog(
            onDismiss = { showCopyright = false },
            onOpenLink = onOpenCopyrightLink
        )
    }
}

/** 应用卡片：抬头条放口号，下面是图标、名称和版本号。 */
@Composable
private fun AppCard(versionName: String) {
    val scheme = MaterialTheme.colorScheme
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = outlinedContainerColors(),
        border = outlinedContainerBorder()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(scheme.surfaceContainer)
                .height(32.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = stringResource(R.string.me_profile_motto),
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.2.sp
            )
        }
        HorizontalDivider(color = scheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 与首页入口图标相同的底衬：深色线条的位图在夜间也清晰
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (ThemeUtil.currentTheme == ThemeUtil.NIGHT_THEME) scheme.onPrimaryContainer
                        else scheme.primaryContainer
                    )
                    .padding(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.scp_logo),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = scheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.about_version, versionName),
                    modifier = Modifier.padding(top = 4.dp),
                    color = scheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun NoticeCard(notice: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ContainerShape,
        color = scheme.secondaryContainer
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = scheme.onSecondaryContainer
            )
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    text = stringResource(R.string.about_latest_notice),
                    color = scheme.onSecondaryContainer,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = notice.ifBlank { stringResource(R.string.about_no_notice) },
                    modifier = Modifier.padding(top = 4.dp),
                    color = scheme.onSecondaryContainer,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

/** 列表行：[external] 为 true 时表示跳到应用外，尾部用外链图标。 */
@Composable
private fun LinkRow(icon: ImageVector, title: String, external: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = scheme.primary)
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            color = scheme.onSurface,
            fontSize = 16.sp
        )
        Icon(
            imageVector = if (external) Icons.AutoMirrored.Outlined.OpenInNew else Icons.Default.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(if (external) 20.dp else 24.dp),
            tint = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CopyrightDialog(
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit
) {
    val link1 = "http://scp-wiki-cn.wikidot.com/"
    val link2 = "https://creativecommons.org/licenses/by-sa/3.0/deed.zh"
    val link3 = "http://scp-wiki-cn.wikidot.com/licensing-guide"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.copyright)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                CopyrightLine(
                    text = stringResource(R.string.copyright_notice_1),
                    url = link1,
                    onOpenLink = onOpenLink
                )
                Spacer(Modifier.height(12.dp))
                CopyrightLine(
                    text = stringResource(R.string.copyright_notice_2),
                    url = link2,
                    onOpenLink = onOpenLink
                )
                Spacer(Modifier.height(12.dp))
                CopyrightLine(
                    text = stringResource(R.string.copyright_notice_3),
                    url = link3,
                    onOpenLink = onOpenLink
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
}

/** 一段版权说明：[text] 里的 [url] 直接作为行内链接。 */
@Composable
private fun CopyrightLine(
    text: String,
    url: String,
    onOpenLink: (String) -> Unit
) {
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
    )
    Text(
        text = buildAnnotatedString {
            append(text.substringBefore(url))
            withLink(LinkAnnotation.Url(url, linkStyles) { onOpenLink(url) }) { append(url) }
            append(text.substringAfter(url, ""))
        },
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
}

@Preview(showBackground = true)
@Composable
private fun AboutAppScreenPreview() {
    MainTheme {
        AboutAppScreen(
            notice = "欢迎来到 SCP 基金会中国分部移动端阅读工具。",
            versionName = "0.3.6",
            onBackPressed = {},
            onOpenSite = {},
            onOpenQqGroup = {},
            onOpenQqChannel = {},
            onOpenPrivacy = {},
            onOpenCopyrightLink = {}
        )
    }
}
