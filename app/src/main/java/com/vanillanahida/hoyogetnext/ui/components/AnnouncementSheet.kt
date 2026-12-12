package com.vanillanahida.hoyogetnext.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vanillanahida.hoyogetnext.ui.components.style.SuperBottomSheet
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.legal.LocalMarkdownLinkHandler
import com.vanillanahida.hoyogetnext.ui.legal.MarkdownBlockView
import com.vanillanahida.hoyogetnext.ui.legal.MarkdownParser
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「公告与消息」底部弹层：先显示缓存，拉到新内容后替换；正文用 Markdown 渲染。
 * 首页「更多」菜单和设置页的「公告与消息」共用这一个弹层。
 */
@Composable
fun AnnouncementSheet(
    show: MutableState<Boolean>,
    text: String?,
    loading: Boolean,
) {
    val context = LocalContext.current
    SuperBottomSheet(
        backgroundColor = MiuixTheme.colorScheme.surface,
        show = show,
        title = "公告与消息",
        onDismissRequest = { show.value = false },
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp).height(320.dp)) {
            when {
                text.isNullOrBlank() && loading -> Box(
                    Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "正在获取公告……",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                text.isNullOrBlank() -> Text(
                    "这里暂时空空如也\n去其他地方看看吧",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(16.dp),
                )
                else -> {
                    val document = remember(text) { MarkdownParser.parse(text) }
                    CompositionLocalProvider(
                        LocalMarkdownLinkHandler provides { dest -> context.openUrl(dest) },
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(document.blocks.size) { i -> MarkdownBlockView(document.blocks[i]) }
                        }
                    }
                }
            }
        }
    }
}
