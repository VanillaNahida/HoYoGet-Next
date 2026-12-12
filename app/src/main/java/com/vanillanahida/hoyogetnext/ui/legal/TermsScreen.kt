package com.vanillanahida.hoyogetnext.ui.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.vanillanahida.hoyogetnext.ui.components.appCardColors
import com.vanillanahida.hoyogetnext.ui.components.openUrl
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.InfiniteProgressIndicator
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back

/**
 * 只读的内置用户协议与隐私政策。
 *
 * 正文来自安装包内 assets/terms/TERMS_AND_PRIVACY.md，也就是当前版本随包发布的协议文本；
 * 与首次启动的阅读页共用同一个 Markdown 渲染器，但不计时、也不要求同意。
 */
@Composable
fun TermsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var document by remember { mutableStateOf<MarkdownDocument?>(null) }
    var loadError by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loadError = false
        document = null
        withContext(Dispatchers.IO) { runCatching { MarkdownParser.parse(TermsAssets.read(context)) } }
            .onSuccess { document = it }
            .onFailure { loadError = true }
    }

    val doc = document
    val onLink: (String) -> Unit = { destination ->
        if (destination.startsWith("#")) {
            // 文档内目录：滚动到对应标题，不交给系统浏览器。
            val blockIndex = doc?.anchors?.get(MarkdownParser.normalizeAnchor(destination))
            if (blockIndex != null) scope.launch { listState.animateScrollToItem(blockIndex) }
        } else {
            // 外部链接一律交给系统默认处理方式。
            context.openUrl(destination)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                color = Color.Transparent,
                title = "用户协议与隐私政策",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Useful.Back, contentDescription = "返回", modifier = Modifier.size(22.dp))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                loadError -> LoadError(onRetry = { reloadKey++ })
                doc == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    InfiniteProgressIndicator()
                }
                else -> CompositionLocalProvider(LocalMarkdownLinkHandler provides onLink) {
                    // 正文放在与设置页同款的卡片遮罩上：遮罩透明度跟随「卡片透明度」设置，
                    // 设成跟随背景图片时正文也不会糊在照片上。
                    Card(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
                        colors = appCardColors(),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(doc.blocks) { _, block -> MarkdownBlockView(block) }
                        }
                    }
                }
            }
        }
    }
}
