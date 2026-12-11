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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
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
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val settings = vm.userSettings
    val interfaceStyle by settings.interfaceStyle.collectAsStateWithLifecycle()
    val theme by settings.theme.collectAsStateWithLifecycle()
    val accent by settings.accentColor.collectAsStateWithLifecycle()
    val alphaNormal by settings.cardAlphaNormal.collectAsStateWithLifecycle()
    val alphaBg by settings.cardAlphaBgimg.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var stack by rememberSaveable(stateSaver = RouteSaver) {
        mutableStateOf(listOf<Route>(Route.Main))
    }
    val current = stack.last()

    LaunchedEffect(Unit) {
        vm.toast.collect { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
    }
    // 每次启动刷新一次账号资料（头像/头像框/昵称/UID）
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1200)
        vm.refreshProfile(force = true)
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
    val ignoreVersion by settings.ignoreAppver.collectAsStateWithLifecycle()

    val bgDark by settings.bgImgDark.collectAsStateWithLifecycle()
    val bgColor by settings.bgImgColor.collectAsStateWithLifecycle()
    val bgVersion by settings.bgImageVersion.collectAsStateWithLifecycle()
    val requestedThemeMode = com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.of(theme)
    val accentSource by settings.accentSource.collectAsStateWithLifecycle()
    val accentOverride = when (accentSource) {
        // 0 = 应用内背景图取色（默认）
        0 -> if (bgColor != 0L) androidx.compose.ui.graphics.Color(bgColor) else null
        // 1 = 系统壁纸取色
        1 -> com.vanillanahida.hoyogetnext.ui.theme.WallpaperColor.accent(context)
        else -> null
    }
    val bgBitmap = remember(bgVersion, theme) {
        if (requestedThemeMode == com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background) {
            com.vanillanahida.hoyogetnext.ui.util.BackgroundImage.load(context)
        } else null
    }
    val missingBackground = requestedThemeMode == com.vanillanahida.hoyogetnext.ui.theme.ThemeMode.Background && bgBitmap == null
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
            if (bgBitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bgBitmap.asImageBitmap(),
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
        if (aigis != null) {
            com.vanillanahida.hoyogetnext.ui.screens.GeetestDialog(
                challenge = aigis!!,
                onValidate = { json -> vm.submitAigis(json) },
                onCancel = { vm.cancelAigis() },
            )
        }

        val agreed by settings.privacyAgreed.collectAsStateWithLifecycle()
        if (!agreed) {
            val showAgree = remember { mutableStateOf(true) }
            com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog(
                backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
                show = showAgree,
                title = "用户协议与隐私政策",
                summary = "欢迎使用 HoYoGet Next",
                onDismissRequest = { },
            ) {
                Column {
                    com.vanillanahida.hoyogetnext.ui.components.style.Text(
                        "在使用 HoYoGet Next 前，请阅读并同意《用户协议》与《隐私政策》。\n" +
                            "HoYoGet Next 仅在本机保存账号凭证，不会上传你的链接或账号数据。",
                        style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.footnote2,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        com.vanillanahida.hoyogetnext.ui.components.style.TextButton(
                            text = "拒绝并退出",
                            onClick = { android.os.Process.killProcess(android.os.Process.myPid()) },
                            modifier = Modifier.weight(1f),
                        )
                        com.vanillanahida.hoyogetnext.ui.components.style.TextButton(
                            text = "同意并继续",
                            onClick = { settings.setPrivacyAgreed(true) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        if (update != null && update!!.versionCode != ignoreVersion) {
            val info = update!!
            val showDialog = remember(info.versionCode) { mutableStateOf(true) }
            com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog(
                backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
                show = showDialog,
                title = "发现新版本",
                summary = "版本 " + info.versionName,
                onDismissRequest = {
                    showDialog.value = false
                    vm.dismissUpdate(false)
                },
            ) {
                Column {
                    com.vanillanahida.hoyogetnext.ui.components.style.Text(
                        info.changelog.ifBlank { "修复已知问题并提升稳定性。" },
                        style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.footnote1,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        com.vanillanahida.hoyogetnext.ui.components.style.TextButton(
                            text = "下载新版本",
                            onClick = {
                                showDialog.value = false
                                vm.dismissUpdate(false)
                                context.openUrl(BackendApi.UPDATE_CHECK_URL)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        com.vanillanahida.hoyogetnext.ui.components.style.TextButton(
                            text = "忽略此版本",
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
                Route.Settings -> SettingsScreen(vm = vm, onBack = pop)
                Route.WebLogin -> com.vanillanahida.hoyogetnext.ui.web.WebLoginScreen(
                    onBack = pop,
                    onCookies = { cookies, raw ->
                        vm.loginFromWebCookies(cookies, raw)
                        pop()
                    },
                )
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

private val RouteSaver = androidx.compose.runtime.saveable.Saver<List<Route>, String>(
    save = { list ->
        list.joinToString("\u0001") {
            when (it) {
                Route.Main -> "main"
                Route.Settings -> "settings"
                Route.WebLogin -> "weblogin"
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
                it.startsWith("web\u0002") -> {
                    val parts = it.removePrefix("web\u0002").split("\u0002")
                    Route.Web(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
                }
                else -> Route.Main
            }
        }
    },
)
