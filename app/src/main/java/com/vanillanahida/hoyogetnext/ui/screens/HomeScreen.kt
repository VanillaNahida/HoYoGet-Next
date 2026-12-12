package com.vanillanahida.hoyogetnext.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.vanillanahida.hoyogetnext.net.BackendApi
import com.vanillanahida.hoyogetnext.ui.components.LinkResultDialog
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.components.openUrl
import com.vanillanahida.hoyogetnext.ui.components.ActionRow
import com.vanillanahida.hoyogetnext.ui.components.StarRailNoticeDialog
import com.vanillanahida.hoyogetnext.ui.theme.LocalAccent
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.BasicComponent
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CardDefaults
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import com.vanillanahida.hoyogetnext.ui.components.style.SuperBottomSheet
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenSettings: () -> Unit,
    onOpenWeb: (String, String) -> Unit,
    onOpenCloud: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val settings = vm.userSettings
    val defaultPage by settings.defaultPage.collectAsStateWithLifecycle()
    val showUrl by settings.showUrl.collectAsStateWithLifecycle()
    val jumpToWx by settings.jumpToWx.collectAsStateWithLifecycle()
    val showDonate by settings.showDonateTip.collectAsStateWithLifecycle()
    val getUrlCount by settings.getUrlCount.collectAsStateWithLifecycle()
    val starPromptShown by settings.starPromptShown.collectAsStateWithLifecycle()
    val starRailNoticeShown by settings.starRailNoticeShown.collectAsStateWithLifecycle()
    val link by vm.linkResult.collectAsStateWithLifecycle()
    val announcementText by vm.announcementText.collectAsStateWithLifecycle()
    val announcementLoading by vm.announcementLoading.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val selectedMid by vm.selectedMid.collectAsStateWithLifecycle()

    val currentUser = users.firstOrNull { it.mid == selectedMid }
    val greeting = remember(currentUser?.nickname, currentUser?.mid) {
        val name = currentUser?.nickname.orEmpty()
        if (currentUser != null && name.isNotBlank() && !name.startsWith("[")) {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val period = when {
                hour in 5..10 -> "早上好"
                hour in 11..12 -> "中午好"
                hour in 13..17 -> "下午好"
                else -> "晚上好"
            }
            "$period，$name"
        } else {
            "HoYoGet Next"
        }
    }

    // 冷启动时 defaultPage 的 StateFlow 可能还是默认值 0，直接用已落盘的快照决定起始页。
    val pagerStartPage = (settings.savedDefaultPage() ?: defaultPage).coerceIn(0, 2)
    val pagerState = rememberPagerState(initialPage = pagerStartPage) { 3 }
    val scope = rememberCoroutineScope()
    val showMore = remember { mutableStateOf(false) }
    val showSponsor = remember { mutableStateOf(false) }
    // 累计获取到第 5 条链接时弹一次 Star 提示（关闭开关后不再弹）
    androidx.compose.runtime.LaunchedEffect(getUrlCount, showDonate, starPromptShown) {
        if (showDonate && !starPromptShown && getUrlCount >= 5) {
            settings.setStarPromptShown(true)
            showSponsor.value = true
        }
    }
    val showAnnouncements = remember { mutableStateOf(false) }
    // 问题反馈与建议：先问去 GitHub Issue 还是 QQ 群，选 QQ 群再展开群列表。
    val showFeedback = remember { mutableStateOf(false) }
    val showFeedbackGroups = remember { mutableStateOf(false) }
    // 检测到已登录账号时弹一次「星铁取链受限」说明弹窗；确认后持久化，之后不再提示。
    val showStarRailNotice = remember { mutableStateOf(false) }
    // 本次会话内是否已弹过，避免确认与偏好落盘之间重复弹出。
    val starRailNoticeHandled = remember { mutableStateOf(false) }
    val loggedIn = currentUser != null
    androidx.compose.runtime.LaunchedEffect(loggedIn, starRailNoticeShown) {
        if (loggedIn && !starRailNoticeShown && !starRailNoticeHandled.value) {
            showStarRailNotice.value = true
        }
    }

    val tabs = listOf("账号登录获取", "ADB 获取", "云游戏获取")
    val subtitles = listOf("原神 | 绝区零", "全部米游", "原神 | 崩铁")

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                color = androidx.compose.ui.graphics.Color.Transparent,
                title = greeting,
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(MiuixIcons.Useful.Settings, contentDescription = "设置", modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = { showMore.value = true }) {
                        Icon(MiuixIcons.Useful.More, contentDescription = "更多", modifier = Modifier.size(22.dp))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                tabs.forEachIndexed { index, label ->
                    ModeCard(
                        label = label,
                        subtitle = subtitles[index],
                        selected = pagerState.currentPage == index,
                        modifier = Modifier.weight(1f),
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(0.dp),
                pageSpacing = 0.dp,
            ) { page ->
                when (page) {
                    0 -> AccountModeScreen(vm, onOpenWeb)
                    1 -> AdbModeScreen(vm, onOpenWeb)
                    else -> CloudModeScreen(vm, onOpenCloud)
                }
            }
        }
    }

    SuperBottomSheet(show = showMore, title = "更多", onDismissRequest = { showMore.value = false }, backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            MoreItem("公告与消息") {
                showMore.value = false
                vm.loadAnnouncement()
                showAnnouncements.value = true
            }
            MoreItem("关于 HoYoGet Next") {
                showMore.value = false
                context.startActivity(android.content.Intent(context, com.vanillanahida.hoyogetnext.ui.about.AboutActivity::class.java))
            }
            MoreItem("使用文档") {
                showMore.value = false
                onOpenWeb(BackendApi.DOCS_URL, "使用文档")
            }
            MoreItem("疑难解答") {
                showMore.value = false
                onOpenWeb(BackendApi.TROUBLESHOOT_URL, "疑难解答")
            }
            MoreItem("问题反馈与建议") {
                showMore.value = false
                showFeedbackGroups.value = false
                showFeedback.value = true
            }
            MoreItem("设置") {
                showMore.value = false
                onOpenSettings()
            }
            MoreItem("给我们点个 Star") {
                showMore.value = false
                showSponsor.value = true
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = showSponsor,
        title = "支持我们",
        summary = "如果这个项目帮到了你，欢迎在 GitHub 点个 Star。",
        onDismissRequest = { showSponsor.value = false },
    ) {
        Column {
            Text(
                text = "HoYoGet Next 已经为你获取 $getUrlCount 条链接啦！\n如果它帮到了你，欢迎在 GitHub 点个 Star 支持开源。",
                style = MiuixTheme.textStyles.footnote1,
            )
            Spacer(Modifier.height(12.dp))
            ActionRow(
                primary = "去点 Star",
                onPrimary = {
                    showSponsor.value = false
                    onOpenWeb(BackendApi.GITHUB_REPO, "GitHub")
                },
                secondary = "关闭",
                onSecondary = { showSponsor.value = false },
            )
        }
    }

    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = showFeedback,
        title = "问题反馈与建议",
        onDismissRequest = { showFeedback.value = false },
    ) {
        Column {
            if (!showFeedbackGroups.value) {
                Text(
                    "如果你在使用过程中遇到任何问题，欢迎你前往GitHub Issue提交反馈或前往QQ群联系我\n" +
                        "如果您没有代码开发能力，我推荐您前往QQ群向我反馈问题和提交建议，感谢配合！",
                    style = MiuixTheme.textStyles.footnote1,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(
                        text = "GitHub Issue",
                        onClick = {
                            showFeedback.value = false
                            context.openUrl(BackendApi.GITHUB_ISSUES)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "QQ 群",
                        onClick = { showFeedbackGroups.value = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Text(
                    "加入以下任意 QQ 群，在群里反馈问题或提出建议：",
                    style = MiuixTheme.textStyles.footnote1,
                )
                Spacer(Modifier.height(10.dp))
                BackendApi.QQ_GROUPS.forEach { group ->
                    TextButton(
                        text = group.name,
                        onClick = {
                            showFeedback.value = false
                            context.openUrl(group.url)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(2.dp))
                TextButton(
                    text = "返回",
                    onClick = { showFeedbackGroups.value = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    SuperBottomSheet(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = showAnnouncements,
        title = "公告与消息",
        onDismissRequest = { showAnnouncements.value = false },
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp).height(320.dp)) {
            val text = announcementText
            when {
                text.isNullOrBlank() && announcementLoading -> Box(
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
                    val document = remember(text) {
                        com.vanillanahida.hoyogetnext.ui.legal.MarkdownParser.parse(text)
                    }
                    CompositionLocalProvider(
                        com.vanillanahida.hoyogetnext.ui.legal.LocalMarkdownLinkHandler provides
                            { destination -> context.openUrl(destination) },
                    ) {
                        androidx.compose.foundation.lazy.LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(document.blocks.size) { i ->
                                com.vanillanahida.hoyogetnext.ui.legal.MarkdownBlockView(document.blocks[i])
                            }
                        }
                    }
                }
            }
        }
    }

    LinkResultDialog(
        url = link?.url,
        showUrl = showUrl,
        showJump = jumpToWx && link != null,
        gameHint = link?.gameHint.orEmpty(),
        sourceLabel = link?.source?.label.orEmpty(),
        onCopy = {
            link?.let {
                context.copyToClipboard(it.url)
                vm.toast("已复制到剪贴板")
            }
        },
        onJump = {
            if (!com.vanillanahida.hoyogetnext.core.WeChat.isInstalled(context)) {
                vm.toast("未安装微信")
            } else {
                val target = settings.jumpTarget.value
                if (!com.vanillanahida.hoyogetnext.core.WeChat.open(context, target)) {
                    vm.toast("无法打开微信")
                }
            }
        },
        onDismiss = { vm.clearLink() },
    )

    // 星铁取链受限说明：倒计时结束前不可关闭，确认后不再提示。
    StarRailNoticeDialog(
        show = { showStarRailNotice.value },
        onAcknowledge = {
            showStarRailNotice.value = false
            starRailNoticeHandled.value = true
            settings.setStarRailNoticeShown(true)
        },
    )
}

@Composable
fun ModeCard(
    label: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = LocalAccent.current
    Card(
        modifier = modifier,
        onClick = onClick,
        colors = if (selected) {
            CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.primary.copy(alpha = 0.16f),
                contentColor = MiuixTheme.colorScheme.onSurface,
            )
        } else CardDefaults.defaultColors(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                label,
                style = MiuixTheme.textStyles.footnote1,
                color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Text(
                subtitle,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MoreItem(title: String, onClick: () -> Unit) {
    BasicComponent(
        title = title,
        onClick = onClick,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    )
}