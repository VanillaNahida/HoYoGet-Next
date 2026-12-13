package com.vanillanahida.hoyogetnext.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.net.BackendApi
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.components.openUrl
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import com.vanillanahida.hoyogetnext.ui.legal.LocalMarkdownLinkHandler
import com.vanillanahida.hoyogetnext.ui.legal.MarkdownBlockView
import com.vanillanahida.hoyogetnext.ui.legal.MarkdownParser
import com.vanillanahida.hoyogetnext.ui.screens.HomeScreen
import com.vanillanahida.hoyogetnext.ui.screens.SettingsScreen
import com.vanillanahida.hoyogetnext.ui.theme.HoYoGetTheme
import com.vanillanahida.hoyogetnext.ui.web.WebScreen
import com.vanillanahida.hoyogetnext.vm.AppViewModel

sealed interface Route {
    data object Main : Route
    data object Settings : Route
    data class Web(val url: String, val title: String, val cloud: Boolean = false) : Route
    data object WebLogin : Route
    data object Terms : Route
}

@Composable
fun AppRoot(vm: AppViewModel, onAppReady: () -> Unit = {}) {
    val settings = vm.userSettings
    val interfaceStyle by settings.interfaceStyle.collectAsStateWithLifecycle()
    val theme by settings.theme.collectAsStateWithLifecycle()
    val accent by settings.accentColor.collectAsStateWithLifecycle()
    val alphaNormal by settings.cardAlphaNormal.collectAsStateWithLifecycle()
    val alphaBg by settings.cardAlphaBgimg.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefsLoaded by settings.prefsLoaded.collectAsStateWithLifecycle()
    val agreed by settings.privacyAgreed.collectAsStateWithLifecycle()
    var acceptedInSession by rememberSaveable { mutableStateOf(false) }
    var startupTasksStarted by remember { mutableStateOf(false) }
    // 冷启动时 privacyAgreed 的 StateFlow 可能还没收到首个值（此时还是默认 false），
    // 只看它会导致协议页闪一下；改为优先读已落盘的快照。
    val showAgreement = prefsLoaded && !agreed && settings.savedPrivacyAgreed() != true && !acceptedInSession

    var stack by rememberSaveable(stateSaver = RouteSaver) {
        mutableStateOf(listOf<Route>(Route.Main))
    }
    val current = stack.last()

    LaunchedEffect(Unit) {
        vm.toast.collect { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
    }
    // 同意协议后再检查更新并刷新账号资料，避免在用户同意前发起网络请求。
    LaunchedEffect(prefsLoaded, showAgreement) {
        if (prefsLoaded && !showAgreement && !startupTasksStarted) {
            startupTasksStarted = true
            onAppReady()
            vm.checkUpdate()
            vm.checkAnnouncement()
            vm.ensureWallpaper()
            kotlinx.coroutines.delay(1200)
            vm.refreshProfile(force = true)
        }
    }
    LaunchedEffect(Unit) {
        vm.navigate.collect { target ->
            when (target) {
                is AppViewModel.NavTarget.Web -> stack = stack + Route.Web(target.url, target.title)
                AppViewModel.NavTarget.Settings -> stack = stack + Route.Settings
                AppViewModel.NavTarget.WebLogin -> stack = stack + Route.WebLogin
            }
        }
    }

    val push: (Route) -> Unit = { r -> stack = stack + r }
    val pop: () -> Unit = { if (stack.size > 1) stack = stack.dropLast(1) }
    BackHandler(enabled = stack.size > 1) { pop() }

    val aigis by vm.aigisChallenge.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val updateDismissedAt by settings.updateDismissedAt.collectAsStateWithLifecycle()

    val bgDark by settings.bgImgDark.collectAsStateWithLifecycle()
    val bgColor by settings.bgImgColor.collectAsStateWithLifecycle()
    val bgVersion by settings.bgImageVersion.collectAsStateWithLifecycle()
    val imageSource by settings.imageSource.collectAsStateWithLifecycle()
    val requestedThemeMode = com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.of(theme)
    val accentSource by settings.accentSource.collectAsStateWithLifecycle()
    val accentOverride = when (accentSource) {
        // 0 = 应用内背景图取色（默认）
        0 -> if (bgColor != 0L) androidx.compose.ui.graphics.Color(bgColor) else null
        // 1 = 系统壁纸取色
        1 -> com.vanillanahida.hoyogetnext.ui.theme.WallpaperColor.accent(context)
        else -> null
    }
    // 背景图按「图片源」取：内置随机壁纸读缓存文件，自定义图片读用户选的图。
    // 大图解码放到 IO 线程，避免主线程解码造成卡顿/掉帧。
    val hasBackgroundFile = remember(bgVersion, imageSource) {
        if (com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource) ==
            com.vanillanahida.hoyogetnext.core.ImageSource.Custom
        ) {
            com.vanillanahida.hoyogetnext.ui.util.BackgroundImage.hasImage(context)
        } else {
            com.vanillanahida.hoyogetnext.ui.util.Wallpaper.hasImage(context)
        }
    }
    val bgBitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = null,
        bgVersion, theme, imageSource,
    ) {
        value = if (requestedThemeMode == com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource) ==
                    com.vanillanahida.hoyogetnext.core.ImageSource.Custom
                ) {
                    com.vanillanahida.hoyogetnext.ui.util.BackgroundImage.load(context)
                } else {
                    com.vanillanahida.hoyogetnext.ui.util.Wallpaper.load(context)
                }
            }
        } else null
    }
    // 只有「自定义图片」没选图时才回退系统外观；内置壁纸还没下到时保持设置，等下载完成
    val missingBackground = requestedThemeMode == com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background &&
        com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource) == com.vanillanahida.hoyogetnext.core.ImageSource.Custom &&
        !hasBackgroundFile
    val themeMode = if (missingBackground) com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.System else requestedThemeMode
    val effectiveAlpha = if (themeMode == com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background) 1f - alphaBg else 1f - alphaNormal
    LaunchedEffect(theme, bgVersion, missingBackground) {
        if (missingBackground) settings.setTheme(com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.System.ordinal)
    }
    HoYoGetTheme(
        interfaceStyle = com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle.of(interfaceStyle),
        mode = themeMode,
        accent = com.vanillanahida.hoyogetnext.ui.theme.AccentColor.of(accent),
        cardAlpha = effectiveAlpha,
        darkOverride = if (themeMode == com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background) bgDark else null,
        accentOverride = accentOverride,
        backgroundImage = themeMode == com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background && bgBitmap != null,
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().background(top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.background),
        ) {
            val background = bgBitmap
            if (background != null) {
                androidx.compose.foundation.Image(
                    bitmap = background.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(
                        if (bgDark) androidx.compose.ui.graphics.Color(0x66000000)
                        else androidx.compose.ui.graphics.Color(0x55FFFFFF),
                    ),
                )
            }
        if (!prefsLoaded) {
            // 等待本地偏好读取完成，避免已有用户看到协议页闪现。
        } else if (showAgreement) {
            com.vanillanahida.hoyogetnext.ui.legal.AgreementScreen(
                onAgreed = {
                    acceptedInSession = true
                    settings.setPrivacyAgreed(true)
                },
                onReject = { android.os.Process.killProcess(android.os.Process.myPid()) },
            )
        } else {
        if (aigis != null) {
            com.vanillanahida.hoyogetnext.ui.screens.GeetestDialog(
                challenge = aigis!!,
                onValidate = { json -> vm.submitAigis(json) },
                onCancel = { vm.cancelAigis() },
            )
        }

        val announcement by vm.announcementDialog.collectAsStateWithLifecycle()
        if (announcement != null) {
            val text = announcement!!
            val showAnnouncement = remember(text) { mutableStateOf(true) }
            val document = remember(text) { MarkdownParser.parse(text) }
            com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog(
                backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
                show = showAnnouncement,
                title = "公告",
                onDismissRequest = {
                    showAnnouncement.value = false
                    vm.dismissAnnouncement()
                },
            ) {
                Column {
                    CompositionLocalProvider(LocalMarkdownLinkHandler provides { dest -> context.openUrl(dest) }) {
                        document.blocks.forEach { block -> MarkdownBlockView(block) }
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        text = "知道了",
                        onClick = {
                            showAnnouncement.value = false
                            vm.dismissAnnouncement()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 点过「取消」后当天内不再自动提示，跨天恢复
        if (update != null && !com.vanillanahida.hoyogetnext.core.isSameDay(updateDismissedAt, System.currentTimeMillis())) {
            val info = update!!
            val showDialog = remember(info.versionName) { mutableStateOf(true) }
            // 更新内容来自 Release 里的 CHANGELOG.md，按 Markdown 渲染。
            val changelogDoc = remember(info.versionName, info.changelog) {
                MarkdownParser.parse(info.changelog.ifBlank { "修复已知问题并提升稳定性。" })
            }
            com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog(
                backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
                show = showDialog,
                title = "发现新版本 " + info.versionName,
                summary = "请前往更新！",
                onDismissRequest = {
                    showDialog.value = false
                    vm.dismissUpdate(false)
                },
            ) {
                Column {
                    // 更新内容可能很长，限制高度并允许滚动，保证底部按钮始终可点
                    Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                        CompositionLocalProvider(LocalMarkdownLinkHandler provides { dest -> context.openUrl(dest) }) {
                            changelogDoc.blocks.forEach { block -> MarkdownBlockView(block) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(
                            text = "前往更新",
                            onClick = {
                                showDialog.value = false
                                vm.dismissUpdate(false)
                                context.openUrl(info.downloadUrl)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "取消",
                            onClick = {
                                showDialog.value = false
                                vm.dismissUpdate(true)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

            AnimatedContent(
            targetState = current,
            transitionSpec = {
                val forward = stack.size >= 1
                if (forward) {
                    (slideInHorizontally { it / 6 } + fadeIn(tween(220))) togetherWith
                        (fadeOut(tween(160)))
                } else {
                    fadeIn(tween(200)) togetherWith (slideOutHorizontally { it / 6 } + fadeOut(tween(200)))
                }
            },
            label = "route",
        ) { route ->
            when (route) {
                Route.Main -> HomeScreen(
                    vm = vm,
                    onOpenSettings = { push(Route.Settings) },
                    onOpenWeb = { url, title -> push(Route.Web(url, title)) },
                    onOpenCloud = { url, title -> push(Route.Web(url, title, cloud = true)) },
                )
                Route.Settings -> SettingsScreen(vm = vm, onBack = pop, onOpenTerms = { push(Route.Terms) })
                Route.WebLogin -> com.vanillanahida.hoyogetnext.ui.web.WebLoginScreen(
                    onBack = pop,
                    onCookies = { cookies, raw ->
                        vm.loginFromWebCookies(cookies, raw)
                        pop()
                    },
                )
                Route.Terms -> com.vanillanahida.hoyogetnext.ui.legal.TermsScreen(onBack = pop)
                is Route.Web -> WebScreen(
                    url = route.url,
                    title = route.title,
                    onBack = pop,
                    onCaptured = if (route.cloud) {
                        { link ->
                            vm.onCapturedLink(link.url, link.source, link.gameHint)
                            context.copyToClipboard(link.url)
                            vm.toast("已复制到剪贴板")
                        }
                    } else null,
                )
            }
        }
        }
        }
    }
}

private val RouteSaver = androidx.compose.runtime.saveable.Saver<List<Route>, String>(
    save = { list ->
        list.joinToString("\u0001") {
            when (it) {
                Route.Main -> "main"
                Route.Settings -> "settings"
                Route.WebLogin -> "weblogin"
                Route.Terms -> "terms"
                is Route.Web -> "web\u0002${it.url}\u0002${it.title}"
            }
        }
    },
    restore = { s ->
        s.split("\u0001").map {
            when {
                it == "main" -> Route.Main
                it == "settings" -> Route.Settings
                it == "weblogin" -> Route.WebLogin
                it == "terms" -> Route.Terms
                it.startsWith("web\u0002") -> {
                    val parts = it.removePrefix("web\u0002").split("\u0002")
                    Route.Web(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
                }
                else -> Route.Main
            }
        }
    },
)
