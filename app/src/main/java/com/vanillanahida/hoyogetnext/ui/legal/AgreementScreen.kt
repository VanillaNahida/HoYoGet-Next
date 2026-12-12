package com.vanillanahida.hoyogetnext.ui.legal

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.vanillanahida.hoyogetnext.ui.components.openUrl
import com.vanillanahida.hoyogetnext.ui.components.style.Button
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CardDefaults
import com.vanillanahida.hoyogetnext.ui.components.style.InfiniteProgressIndicator
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle
import com.vanillanahida.hoyogetnext.ui.theme.LocalInterfaceStyle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Info
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 首次启动强制阅读的秒数。 */
private const val READ_SECONDS = 30
private const val READ_MILLIS = READ_SECONDS * 1000L

/** 需要用户逐字复述的协议要点 */
private const val RETELL_SUMMARY = "本软件仅本机保存账号凭证，不向维护者上传数据，也不向第三方提供账号信息，数据也仅保存在本地。"
private const val RETELL_MAX_LENGTH = 30

/**
 * 首次启动的用户协议 / 隐私政策阅读页。
 *
 * 只有同时满足「滚动到正文末尾」与「阅读满 30 秒」后，底部同意按钮才会启用。
 * 正文由编译期打包进 assets 的 TERMS_AND_PRIVACY.md 经 Markdown 渲染器绘制。
 */
@Composable
fun AgreementScreen(
    onAgreed: () -> Unit,
    onReject: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val showRetell = remember { mutableStateOf(false) }

    var document by remember { mutableStateOf<MarkdownDocument?>(null) }
    var loadError by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loadError = false
        document = null
        val result = withContext(Dispatchers.IO) {
            runCatching { MarkdownParser.parse(TermsAssets.read(context)) }
        }
        result.onSuccess { document = it }.onFailure { loadError = true }
    }

    val startedAt = rememberSaveable { SystemClock.elapsedRealtime() }
    var remainingSeconds by remember { mutableIntStateOf(READ_SECONDS) }
    LaunchedEffect(startedAt) {
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            val remaining = ((READ_MILLIS - elapsed + 999L) / 1000L).coerceAtLeast(0L)
            remainingSeconds = remaining.toInt()
            if (remaining <= 0L) break
            delay(100L)
        }
    }

    var reachedBottom by rememberSaveable { mutableStateOf(false) }
    val atBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            // 同时要求最后一项已进入视野，避免首帧尚未完成测量时误判为“已到底”。
            val lastVisible = info.visibleItemsInfo.lastOrNull()
            info.totalItemsCount > 0 &&
                lastVisible != null &&
                lastVisible.index == info.totalItemsCount - 1 &&
                !listState.canScrollForward
        }
    }
    LaunchedEffect(atBottom) {
        if (atBottom) reachedBottom = true
    }

    val progress by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            when {
                info.totalItemsCount == 0 -> 0f
                !listState.canScrollForward &&
                    info.visibleItemsInfo.lastOrNull()?.index == info.totalItemsCount - 1 -> 1f
                else -> {
                    val lastVisible = info.visibleItemsInfo.lastOrNull()
                    if (lastVisible == null) 0f
                    else ((lastVisible.index + 1).toFloat() / info.totalItemsCount).coerceIn(0f, 1f)
                }
            }
        }
    }

    val doc = document
    val blocks = doc?.blocks.orEmpty()
    val dropLeadingTitle = blocks.firstOrNull().let { it is MdBlock.Heading && it.level <= 1 }
    val droppedCount = if (dropLeadingTitle) 1 else 0
    val visibleBlocks = if (dropLeadingTitle) blocks.drop(1) else blocks

    val onLink: (String) -> Unit = { destination ->
        if (destination.startsWith("#")) {
            // 文档内目录：滚动到对应标题，不交给系统浏览器。
            val blockIndex = doc?.anchors?.get(MarkdownParser.normalizeAnchor(destination))
            if (blockIndex != null) {
                val itemIndex = (blockIndex - droppedCount + 1).coerceAtLeast(0)
                scope.launch { listState.animateScrollToItem(itemIndex) }
            }
        } else {
            // 外部链接（http / https / mailto 等）一律交给系统默认处理方式。
            context.openUrl(destination)
        }
    }

    val canAgree = remainingSeconds == 0 && reachedBottom
    val buttonLabel = if (remainingSeconds > 0) {
        "我已阅读并同意（${remainingSeconds}s）"
    } else {
        "我已阅读并同意"
    }
    val status = when {
        !reachedBottom && remainingSeconds > 0 -> "请从头阅读至协议末尾（还需 ${remainingSeconds} 秒）"
        !reachedBottom -> "请继续滑动，阅读至协议末尾"
        remainingSeconds > 0 -> "已阅读至末尾，请再等待 ${remainingSeconds} 秒"
        else -> "已完整阅读，可以继续使用"
    }

    BackHandler {
        if (showRetell.value) {
            showRetell.value = false
        } else {
            onReject()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface),
        ) {
            AgreementHeader()
            ReadingProgress(progress)

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    loadError -> LoadError(onRetry = { reloadKey++ })
                    doc == null -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        InfiniteProgressIndicator()
                    }
                    else -> CompositionLocalProvider(LocalMarkdownLinkHandler provides onLink) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item { IntroCard() }
                            itemsIndexed(visibleBlocks) { _, block ->
                                MarkdownBlockView(block)
                            }
                        }
                    }
                }
            }

            BottomActions(
                status = status,
                buttonLabel = buttonLabel,
                canAgree = canAgree,
                onExit = onReject,
                onAgree = { showRetell.value = true },
                onBlocked = {
                    Toast.makeText(context, "请先完整阅读协议再继续！", Toast.LENGTH_SHORT).show()
                },
            )
        }

        if (showRetell.value) {
            RetellOverlay(
                onCancel = { showRetell.value = false },
                onConfirmed = {
                    showRetell.value = false
                    onAgreed()
                },
            )
        }
    }
}

@Composable
private fun AgreementHeader() {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "用户协议与隐私政策",
            style = MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun ReadingProgress(progress: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(3.dp)
                .background(MiuixTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun IntroCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(MiuixTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.Top,
        ) {
            androidx.compose.material3.Icon(
                imageVector = MiuixIcons.Useful.Info,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "在使用 HoYoGet Next（以下简称“本软件”）前，请您仔细阅读并充分理解本协议。" +
                    "请滑动至正文末尾并阅读满 30 秒；点击“同意”后还需复述协议要点，如不想继续可点击“退出”。",
                style = MiuixTheme.textStyles.body1.copy(lineHeight = 1.55.em),
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun BottomActions(
    status: String,
    buttonLabel: String,
    canAgree: Boolean,
    onExit: () -> Unit,
    onAgree: () -> Unit,
    onBlocked: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = status,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            textAlign = TextAlign.Center,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onExit,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "退出",
                    style = MiuixTheme.textStyles.button,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
            AgreeActionButton(
                ready = canAgree,
                onClick = { if (canAgree) onAgree() else onBlocked() },
                modifier = Modifier.weight(1.7f),
            ) {
                Text(
                    text = buttonLabel,
                    style = MiuixTheme.textStyles.button.copy(fontSize = 15.sp, lineHeight = 18.sp),
                    color = if (canAgree) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

/**
 * 同意按钮在未满足阅读条件时呈灰色，但仍可点击——点击后由调用方提示用户先读完全文。
 * 因此这里不用 `enabled = false`，而是手动切换容器颜色。
 */
@Composable
private fun AgreeActionButton(
    ready: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val container = if (ready) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainerHigh
    if (LocalInterfaceStyle.current == InterfaceStyle.Material3) {
        androidx.compose.material3.Button(
            onClick = onClick,
            modifier = modifier,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = if (ready) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            ),
        ) {
            content()
        }
    } else {
        top.yukonga.miuix.kmp.basic.Button(
            onClick = onClick,
            modifier = modifier,
            colors = top.yukonga.miuix.kmp.basic.ButtonColors(
                color = container,
                disabledColor = MiuixTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            content()
        }
    }
}

@Composable
private fun RetellOverlay(
    onCancel: () -> Unit,
    onConfirmed: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val matched = normalizeRetell(input) == normalizeRetell(RETELL_SUMMARY)
    val scrimInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.windowDimming)
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onCancel,
                ),
        )
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .imePadding()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val maxCardHeight = maxHeight
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer)
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                ) {
                    Text(
                        text = "复述声明",
                        style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "为确认你已知悉，请在下方输入框中完整复述以下声明：",
                        style = MiuixTheme.textStyles.body1.copy(lineHeight = 1.5.em),
                    )
                    Spacer(Modifier.height(12.dp))
                    // 声明文本可长按选择 / 复制，方便逐字复述。
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .padding(16.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                text = RETELL_SUMMARY,
                                style = MiuixTheme.textStyles.body1.copy(lineHeight = 1.6.em),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it.take(RETELL_MAX_LENGTH) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 92.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .padding(14.dp),
                        textStyle = MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box {
                                if (input.isEmpty()) {
                                    Text(
                                        text = "在此输入上述声明",
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "需与上方声明一致（可忽略标点）",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${input.length}/$RETELL_MAX_LENGTH",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(
                            text = "取消",
                            onClick = onCancel,
                            modifier = Modifier.weight(1f),
                        )
                        AgreeActionButton(
                            ready = matched,
                            onClick = { if (matched) onConfirmed() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "确定",
                                style = MiuixTheme.textStyles.button,
                                color = if (matched) {
                                    MiuixTheme.colorScheme.onPrimary
                                } else {
                                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 忽略空白与标点后比较，避免中文标点差异导致无法提交。 */
private fun normalizeRetell(text: String): String =
    text.lowercase().filter { it.isLetterOrDigit() }

@Composable
internal fun LoadError(onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("协议内容加载失败", style = MiuixTheme.textStyles.title4)
        Spacer(Modifier.height(8.dp))
        Text(
            "安装包可能不完整，请重试或重新安装。",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        TextButton(text = "重试", onClick = onRetry)
    }
}
