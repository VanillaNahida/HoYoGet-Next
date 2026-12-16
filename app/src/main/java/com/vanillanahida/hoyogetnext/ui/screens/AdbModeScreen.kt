package com.vanillanahida.hoyogetnext.ui.screens

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.vanillanahida.hoyogetnext.adb.AdbCaptureService
import com.vanillanahida.hoyogetnext.adb.CaptureState
import com.vanillanahida.hoyogetnext.adb.Shell
import com.vanillanahida.hoyogetnext.net.BackendApi
import com.vanillanahida.hoyogetnext.ui.components.InfoCard
import com.vanillanahida.hoyogetnext.ui.components.SettingRow
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.components.openUrl
import com.vanillanahida.hoyogetnext.ui.theme.LocalAccent
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.Button
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.Switch
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AdbModeScreen(vm: AppViewModel, onOpenWeb: (String, String) -> Unit) {
    val context = LocalContext.current
    val settings = vm.userSettings
    val status by CaptureState.status.collectAsStateWithLifecycle()
    val running by CaptureState.running.collectAsStateWithLifecycle()
    val link by CaptureState.link.collectAsStateWithLifecycle()
    val error by CaptureState.error.collectAsStateWithLifecycle()
    val method by settings.adbExecMethod.collectAsStateWithLifecycle()
    val compat by settings.adbExecMode.collectAsStateWithLifecycle()

    val pm = context.packageManager
    val manager = remember(method) { if (method == 1) "Root" else Shell.managerLabel(pm) }
    val version = remember(method) { if (method == 1) "" else Shell.managerVersion(pm) }
    val accent = LocalAccent.current
    var showWhy by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showInstallGuide by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
            Column(Modifier.padding(18.dp)) {
                Text(statusTitle(status, manager), style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = statusSummary(status, manager, version),
                    style = MiuixTheme.textStyles.footnote1,
                    color = if (status == 3 || status == 5) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error!!, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.error)
                }
                Spacer(Modifier.height(14.dp))
                when {
                    running -> Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = {
                        AdbCaptureService.stop(context)
                        CaptureState.running.value = false
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("停止获取", style = MiuixTheme.textStyles.button)
                    }
                    method == 1 -> Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = { startRoot(context, compat == 1) }, modifier = Modifier.fillMaxWidth()) {
                        Text("开始获取", style = MiuixTheme.textStyles.button)
                    }
                    status == 3 -> Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = { startShizuku(context, compat == 1) }, modifier = Modifier.fillMaxWidth()) {
                        Text("开始获取", style = MiuixTheme.textStyles.button)
                    }
                    status == 2 -> Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = { Shell.requestPermission() }, modifier = Modifier.fillMaxWidth()) {
                        Text("授权", style = MiuixTheme.textStyles.button)
                    }
                    status == 1 -> Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = { openManager(context, pm, manager) }, modifier = Modifier.fillMaxWidth()) {
                        Text("前往 $manager", style = MiuixTheme.textStyles.button)
                    }
                    else -> Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = {
                        showInstallGuide = true
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("安装Shizuku", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }

        if (status == 0) {
            Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column(Modifier.padding(16.dp)) {
                    Text("下载 $manager", style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$manager 应用内提供了操作步骤及指南，请跟随 $manager 的分步骤指南及通知中的提示操作。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(text = "安装 Shizuku", onClick = {
                            showInstallGuide = true
                        }, modifier = Modifier.weight(1f))
                        TextButton(text = "查看图文教程", onClick = {
                            onOpenWeb(BackendApi.TROUBLESHOOT_URL, "图文教程")
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (Build.VERSION.SDK_INT < 30) {
            InfoCard(
                "兼容性提示",
                "此设备安卓版本低于 11，无法直接通过无线调试启动 $manager。\n如果要在此设备上启动 $manager，需要连接电脑。",
            )
        }

        if (link != null) {
            Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column(Modifier.padding(16.dp)) {
                    Text("已获取到链接", style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        link!!,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 3,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = {
                        context.copyToClipboard(link!!)
                        vm.toast("已复制到剪贴板")
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("复制链接", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
            Column {
                SettingRow(
                    title = "获取方式",
                    summary = if (method == 1) "Root（su）" else "Shizuku / Stellar",
                    right = {
                        TextButton(
                            text = "切换模式",
                            onClick = {
                                val next = if (method == 1) 0 else 1
                                settings.setAdbExecMethod(next)
                                CaptureState.status.value = if (next == 1) 3 else Shell.status(pm)
                            },
                        )
                    },
                )
                SettingRow(
                    title = "兼容模式",
                    summary = "若使用ADB获取模式，无法正常获取到链接，可开启此选项。",
                    right = {
                        Switch(checked = compat == 1, onCheckedChange = { on ->
                            settings.setAdbExecMode(if (on) 1 else 0)
                            if (running) vm.toast("ADB获取正在运行，更改将在下次获取时生效")
                        })
                    },
                )
                SettingRow(
                    title = "安装 Shizuku 原版",
                    summary = "官方安装包已同步到 CNB 镜像，方便国内下载",
                    onClick = { showInstallGuide = true },
                )
                SettingRow(
                    title = "安装 Shizuku（thedjchi 分支）",
                    summary = "前往 GitHub 发布页，与原版使用相同包名",
                    onClick = { context.openUrl("https://github.com/thedjchi/Shizuku/releases") },
                )
                com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                SettingRow(
                    title = "为什么需要 $manager",
                    onClick = { showWhy = !showWhy },
                )
                AnimatedVisibility(visible = showWhy) {
                    Text(
                        WHY_TEXT,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
            Column(Modifier.padding(16.dp)) {
                Text("操作步骤", style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(6.dp))
                Text(
                    "1.进入抽卡界面，打开历史记录\n" +
                        "2.需要先点击「开始获取」，再打开游戏的历史记录页面并等待加载完成，最后回到 HoYoGet Next 点击「停止获取」。\n" +
                        "注意：仅在历史记录页面内翻页是无法获取到链接的",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors(), onClick = { showHelp = !showHelp }) {
            Column(Modifier.padding(16.dp)) {
                Text(if (status == 5 || link == null) "没有获取到链接" else "一些可能有用的帮助：", style = MiuixTheme.textStyles.title4)
                if (!showHelp) {
                    Text(
                        "点击展开常见问题排查步骤。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                AnimatedVisibility(visible = showHelp) {
                    Column {
                        HelpItem("1. 确认操作顺序", "需要先点击「开始获取」，再打开游戏的历史记录页面并等待加载完成，最后回到 HoYoGet Next 点击「停止获取」。注意：仅在历史记录页面内翻页是无法获取到链接的")
                        HelpItem("2. 防止系统限制进程", "某些系统的「游戏加速」等功能可能会限制其他应用的运行，可以尝试使用分屏或小窗模式，将 HoYoGet Next 与游戏同时运行")
                        if (compat == 0) {
                            HelpItem("3. 尝试兼容模式", "如果依然无法获取，可以在设置中开启「兼容模式」后重试")
                        } else {
                            HelpItem("3. 尝试更换模式", "可以在设置中关闭「兼容模式」后重试")
                        }
                        HelpItem("4. 向我们反馈", "ADB 获取依赖于系统日志功能，由于设备系统和厂商优化的差异，部分机型可能无法成功获取。如果遇到无法解决的问题，欢迎向我们反馈")
                    }
                }
            }
        }
    }

    if (showInstallGuide) {
        ShizukuInstallDialog(
            onDismiss = { showInstallGuide = false },
            onDownload = {
                showInstallGuide = false
                // 先取最新 Release 的 tag，拿到 Shizuku 安装包直链；取不到就回退到下载页
                scope.launch {
                    val tag = runCatching {
                        BackendApi.latestReleaseTag(com.vanillanahida.hoyogetnext.core.UpdateSource.CNB)
                    }.getOrNull()
                    val url = if (tag != null) BackendApi.shizukuApkUrl(tag) else BackendApi.SHIZUKU_DOWNLOAD
                    context.openUrl(url)
                }
            },
        )
    }
}

/** 未安装 Shizuku 时的安装指引：说明镜像来源，确认后跳转到 CNB 镜像的下载页。 */
@Composable
private fun ShizukuInstallDialog(onDismiss: () -> Unit, onDownload: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    SuperDialog(
        backgroundColor = MiuixTheme.colorScheme.surface,
        show = show,
        title = "您尚未安装Shizuku，要去安装吗？",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            Text(
                "Shizuku官方仓库托管在GitHub上，为了方便国内用户访问下载，我们会把原版Shizuku同步到国内镜像仓库里。\n" +
                    "如果您知悉，请点击去下载按钮跳转到下载页面下载Shizuku",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(text = "取消", onClick = {
                    show.value = false
                    onDismiss()
                }, modifier = Modifier.weight(1f))
                TextButton(text = "去下载", onClick = {
                    show.value = false
                    onDownload()
                }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HelpItem(title: String, body: String) {
    Column(Modifier.padding(top = 10.dp)) {
        Text(title, style = MiuixTheme.textStyles.footnote1)
        Text(body, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

private const val WHY_TEXT = "HoYoGet Next 需要读取游戏日志并提取链接，而这通常需要用到 ADB（安卓提供的调试工具）\n" +
    "如果采用传统方式，就必须把手机连接到电脑运行命令，操作繁琐\n" +
    "Shizuku 是一个开源工具，它允许应用直接调用系统提供的接口，让 HoYoGet Next 无需电脑也能完成这些操作\n" +
    "Shizuku 的源代码在 GitHub 上公开，可以放心使用"

private fun startShizuku(context: Context, compat: Boolean) {
    CaptureState.reset()
    CaptureState.status.value = 5
    AdbCaptureService.start(context, useRoot = false, compatibility = compat)
}

private fun startRoot(context: Context, compat: Boolean) {
    CaptureState.reset()
    AdbCaptureService.start(context, useRoot = true, compatibility = compat)
}

private fun openManager(context: Context, pm: android.content.pm.PackageManager, label: String) {
    val pkg = Shell.managerPackage(pm)
    val intent = pkg?.let { pm.getLaunchIntentForPackage(it) }
    if (intent != null) {
        context.startActivity(intent)
    } else {
        android.widget.Toast.makeText(context, "无法打开$label", android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun statusTitle(status: Int, manager: String): String = when (status) {
    0 -> "未检测到 $manager"
    1 -> "$manager 未启动"
    2 -> "$manager 未授权"
    3, 4 -> "$manager 已就绪"
    5 -> "正在运行"
    else -> ""
}

private fun statusSummary(status: Int, manager: String, version: String): String {
    val ver = if (version.isBlank()) "" else "版本 $version\n"
    return when (status) {
        0 -> "请安装并启动 $manager。若已隐藏管理器，请先确认服务已启动且允许本应用访问。"
        1 -> ver + "你需要在 $manager 中启动服务"
        2 -> ver + "需要授权以继续"
        3 -> ver + "可以开始获取了"
        4 -> ver + "正在连接 $manager 服务，请稍等……"
        5 -> ver + "到游戏中打开抽卡历史记录页面，再回到 HoYoGet Next 中点击「停止获取」，即可获取到链接"
        else -> ""
    }
}
