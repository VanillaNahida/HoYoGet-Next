package com.vanillanahida.hoyogetnext.ui.screens

import android.webkit.CookieManager
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import com.vanillanahida.hoyogetnext.ui.util.Wallpaper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.vanillanahida.hoyogetnext.BuildConfig
import com.vanillanahida.hoyogetnext.core.PrefKeys
import com.vanillanahida.hoyogetnext.net.BackendApi
import com.vanillanahida.hoyogetnext.ui.components.SectionTitle
import com.vanillanahida.hoyogetnext.ui.components.SettingRow
import com.vanillanahida.hoyogetnext.ui.theme.AccentColor
import com.vanillanahida.hoyogetnext.ui.theme.LocalAccent
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode
import com.vanillanahida.hoyogetnext.ui.util.BackgroundImage
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.BasicComponent
import com.vanillanahida.hoyogetnext.ui.components.style.Button
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CheckIcon
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.Slider
import com.vanillanahida.hoyogetnext.ui.components.style.Switch
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextField
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import com.vanillanahida.hoyogetnext.ui.components.style.SuperBottomSheet
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDropdown
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit, onOpenTerms: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = vm.userSettings
    val interfaceStyle by s.interfaceStyle.collectAsStateWithLifecycle()
    val theme by s.theme.collectAsStateWithLifecycle()
    val bgVersion by s.bgImageVersion.collectAsStateWithLifecycle()
    val imageSource by s.imageSource.collectAsStateWithLifecycle()
    val hasBackgroundImage = remember(context, bgVersion, theme, imageSource) {
        if (com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource) == com.vanillanahida.hoyogetnext.core.ImageSource.Custom) {
            BackgroundImage.hasImage(context)
        } else {
            Wallpaper.hasImage(context)
        }
    }
    var savingWallpaper by remember { mutableStateOf(false) }
    fun saveWallpaper() {
        if (savingWallpaper) return
        savingWallpaper = true
        scope.launch {
            try {
                vm.toast(if (Wallpaper.saveToAlbum(context)) "壁纸已保存至相册" else "壁纸保存失败，请重试")
            } finally {
                savingWallpaper = false
            }
        }
    }
    val requestStorage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) saveWallpaper() else vm.toast("需要存储权限才能保存壁纸")
    }
    val accentValue by s.accentColor.collectAsStateWithLifecycle()
    val accentSource by s.accentSource.collectAsStateWithLifecycle()
    val accentMode by s.accentColorMode.collectAsStateWithLifecycle()
    val alphaNormal by s.cardAlphaNormal.collectAsStateWithLifecycle()
    val alphaBg by s.cardAlphaBgimg.collectAsStateWithLifecycle()
    val rgbSpeed by s.rgbSpeed.collectAsStateWithLifecycle()
    val showUrl by s.showUrl.collectAsStateWithLifecycle()
    val jump by s.jumpToWx.collectAsStateWithLifecycle()
    val donateTip by s.showDonateTip.collectAsStateWithLifecycle()
    val updateSource by s.updateSource.collectAsStateWithLifecycle()
    val defaultPage by s.defaultPage.collectAsStateWithLifecycle()
    val announcementText by vm.announcementText.collectAsStateWithLifecycle()
    val announcementLoading by vm.announcementLoading.collectAsStateWithLifecycle()
    val adbMethod by s.adbExecMethod.collectAsStateWithLifecycle()
    val adbCompat by s.adbExecMode.collectAsStateWithLifecycle()
    val accent = LocalAccent.current

    var showAbout by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var cacheSizeText by remember {
        mutableStateOf("当前 " + com.vanillanahida.hoyogetnext.core.CacheManager.format(com.vanillanahida.hoyogetnext.core.CacheManager.size(context)))
    }
    val showClearCookies = remember { mutableStateOf(false) }
    var showColor by remember { mutableStateOf(false) }
    var showCustomUrl by remember { mutableStateOf(false) }
    var showJumpTarget by remember { mutableStateOf(false) }
    val showAnnouncements = remember { mutableStateOf(false) }
    var updateText by remember { mutableStateOf("") }

    val rootView = androidx.compose.ui.platform.LocalView.current.rootView
    var applyingBackground by remember { mutableStateOf(false) }
    val cropImage = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { response ->
        val croppedUri = response.data?.let { com.yalantis.ucrop.UCrop.getOutput(it) }
        if (response.resultCode == android.app.Activity.RESULT_OK && croppedUri != null) {
            applyingBackground = true
            // Finish an accepted crop even if Settings leaves composition while saving.
            com.vanillanahida.hoyogetnext.core.AppGraph.scope.launch {
                val appContext = context.applicationContext
                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        BackgroundImage.save(appContext, croppedUri)
                    } finally {
                        com.vanillanahida.hoyogetnext.ui.util.BackgroundCrop.output(appContext).delete()
                    }
                }
                if (result != null) {
                    s.setBgImgDark(result.dark)
                    s.setBgImgColor(result.color)
                    s.setAccentColorMode(4)
                    s.setBgImageVersion(s.bgImageVersion.value + 1)
                    s.setTheme(3)
                    Toast.makeText(appContext, "背景图片已裁剪并应用", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(appContext, "保存失败，原背景未更改", Toast.LENGTH_SHORT).show()
                }
                applyingBackground = false
            }
        } else {
            com.vanillanahida.hoyogetnext.ui.util.BackgroundCrop.output(context).delete()
            if (response.resultCode != android.app.Activity.RESULT_CANCELED) {
                Toast.makeText(context, "无法裁剪图片，请重新选择", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val metrics = context.resources.displayMetrics
                cropImage.launch(com.vanillanahida.hoyogetnext.ui.util.BackgroundCrop.intent(
                    context, uri,
                    rootView.width.takeIf { it > 0 } ?: metrics.widthPixels,
                    rootView.height.takeIf { it > 0 } ?: metrics.heightPixels,
                ))
            }.onFailure {
                Toast.makeText(context, "无法打开裁剪器，请重新选择图片", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                color = androidx.compose.ui.graphics.Color.Transparent,
                title = "设置",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Useful.Back, contentDescription = "返回", modifier = Modifier.size(22.dp))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            SectionTitle("主题")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SuperDropdown(
                        items = com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle.entries.map { it.label },
                        selectedIndex = com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle.of(interfaceStyle).ordinal,
                        title = "界面风格",
                        summary = "立即切换并自动保存",
                        onSelectedIndexChange = { s.setInterfaceStyle(com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle.entries[it].value) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SuperDropdown(
                        items = ThemeMode.entries.map { it.label },
                        selectedIndex = theme.coerceIn(0, 3),
                        title = "外观",
                        summary = "当前为「" + ThemeMode.of(theme).label + "」" +
                            if (hasBackgroundImage || imageSource != 1) "" else " · 请先选择背景图片",
                        disabledIndices = if (imageSource == 1 && !hasBackgroundImage) setOf(ThemeMode.Background.ordinal) else emptySet(),
                        onSelectedIndexChange = {
                            if (it != ThemeMode.Background.ordinal || hasBackgroundImage) s.setTheme(it)
                        },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SuperDropdown(
                        items = com.vanillanahida.hoyogetnext.core.ImageSource.entries.map { it.label },
                        selectedIndex = com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource).ordinal,
                        title = "图片源",
                        summary = if (com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource) ==
                            com.vanillanahida.hoyogetnext.core.ImageSource.Custom
                        ) {
                            "使用你自己选择的图片"
                        } else {
                            "每天自动更换一张随机壁纸"
                        },
                        onSelectedIndexChange = {
                            s.setImageSource(it)
                            vm.ensureWallpaper()
                        },
                    )
                    // 仅内置随机背景图支持刷新和保存。
                    if (com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource) ==
                        com.vanillanahida.hoyogetnext.core.ImageSource.BuiltIn
                    ) {
                        com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingRow(
                            title = "刷新背景图",
                            summary = "换一张随机壁纸",
                            onClick = { vm.ensureWallpaper(force = true) },
                        )
                        com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingRow(
                            title = "将当前壁纸原图保存至相册",
                            onClick = {
                                val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
                                when {
                                    !hasBackgroundImage -> vm.toast("暂无壁纸，请先刷新背景图")
                                    Build.VERSION.SDK_INT < 29 &&
                                        context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED ->
                                        requestStorage.launch(permission)
                                    else -> saveWallpaper()
                                }
                            },
                        )
                    }
                    // 只有图片源是「自定义图片」时才显示选择图片
                    if (com.vanillanahida.hoyogetnext.core.ImageSource.of(imageSource) ==
                        com.vanillanahida.hoyogetnext.core.ImageSource.Custom
                    ) {
                        com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingRow(
                            title = "选择图片",
                            summary = if (applyingBackground) "正在保存裁剪后的图片…"
                                else if (theme == 3) "当前使用自定义背景图片，重新选择可裁剪替换"
                                else "选择图片并确认裁剪后，切换到「跟随背景图片」",
                            onClick = {
                                if (!applyingBackground) pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        )
                    }
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "主题色",
                        summary = when (accentSource) {
                            0 -> "应用内背景取色"
                            1 -> "系统壁纸取色"
                            else -> "自定义 · " + AccentColor.of(accentValue).label
                        },
                        onClick = { showColor = true },
                        right = { Box(Modifier.size(22.dp).clip(CircleShape).background(MiuixTheme.colorScheme.primary)) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (theme == 3) "卡片透明度（背景图）" else "卡片透明度",
                                style = MiuixTheme.textStyles.body1,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                String.format("%.2f", 1f - if (theme == 3) alphaBg else alphaNormal),
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        Slider(
                            value = if (theme == 3) alphaBg else alphaNormal,
                            onValueChange = { if (theme == 3) s.setCardAlphaBgimg(it) else s.setCardAlphaNormal(it) },
                            valueRange = 0f..1f,
                        )
                    }
                }
            }

            SectionTitle("全局设置")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SettingRow(
                        title = "显示获取到的链接",
                        summary = "获取成功后，在弹窗中显示结果，无法自动复制到剪贴板的用户可开启，便于手动复制。",
                        right = { Switch(checked = showUrl, onCheckedChange = { s.setShowUrl(it) }) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "显示跳转按钮",
                        summary = "获取成功后，在弹窗中显示跳转按钮，点击后可快速跳转至微信或小程序。具体跳转目标可在下方设置。",
                        right = { Switch(checked = jump, onCheckedChange = { s.setJumpToWx(it) }) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "设置跳转目标",
                        summary = "设置在获取成功的弹窗中点击跳转按钮，会跳转到哪里。",
                        onClick = { showJumpTarget = true },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SuperDropdown(
                        items = listOf("账号登录获取", "ADB 获取", "云游戏获取"),
                        selectedIndex = defaultPage.coerceIn(0, 2),
                        title = "默认页面",
                        summary = "开启应用时的初始页面，当前为「" + listOf("账号登录获取", "ADB 获取", "云游戏获取")[defaultPage.coerceIn(0, 2)] + "」",
                        onSelectedIndexChange = { s.setDefaultPage(it) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "显示星标提示",
                        summary = "累计获取链接达到一定次数后，在结果窗口中提示给项目点个 Star；关闭后不再显示。",
                        right = { Switch(checked = donateTip, onCheckedChange = { s.setShowDonateTip(it) }) },
                    )
                }
            }

            SectionTitle("ADB获取")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SuperDropdown(
                        items = listOf("Shizuku / Stellar", "Root（su）"),
                        selectedIndex = adbMethod.coerceIn(0, 1),
                        title = "获取方式",
                        summary = if (adbMethod == 1) "Root（su）" else "Shizuku / Stellar",
                        onSelectedIndexChange = { s.setAdbExecMethod(it) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "兼容模式",
                        summary = "若使用ADB获取模式，无法正常获取到链接，可开启此选项。",
                        right = {
                            Switch(checked = adbCompat == 1, onCheckedChange = { s.setAdbExecMode(if (it) 1 else 0) })
                        },
                    )
                }
            }

            SectionTitle("清除数据")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SettingRow(
                        title = "清除WebView的Cookies",
                        summary = "清除所有WebView的Cookies，这将使你从绝大多数网页退出登录。用户Cookies的导出不受此影响。",
                        onClick = { showClearCookies.value = true },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "清理缓存",
                        summary = cacheSizeText,
                        onClick = {
                            com.vanillanahida.hoyogetnext.core.CacheManager.clear(context)
                            cacheSizeText = "已清理 · 当前 " + com.vanillanahida.hoyogetnext.core.CacheManager.format(
                                com.vanillanahida.hoyogetnext.core.CacheManager.size(context),
                            )
                            Toast.makeText(context, "缓存已清理", Toast.LENGTH_SHORT).show()
                        },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(
                        title = "重置应用",
                        summary = "删除一切用户数据，并将应用恢复到初始状态，重置完成后，应用将重新启动。",
                        onClick = { showReset = true },
                    )
                }
            }

            SectionTitle("其他")
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column {
                    SettingRow(title = "关于", onClick = {
                        context.startActivity(android.content.Intent(context, com.vanillanahida.hoyogetnext.ui.about.AboutActivity::class.java))
                    })
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "检查更新", summary = "当前版本 " + BuildConfig.VERSION_NAME, onClick = {
                        vm.checkUpdate(manual = true)
                    })
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "公告与消息", onClick = {
                        vm.loadAnnouncement()
                        showAnnouncements.value = true
                    })
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SuperDropdown(
                        items = com.vanillanahida.hoyogetnext.core.UpdateSource.entries.map { it.label },
                        selectedIndex = com.vanillanahida.hoyogetnext.core.UpdateSource.of(updateSource).ordinal,
                        title = "源地址",
                        summary = "这将影响软件公告列表、更新源，国内用户推荐选择CNB源",
                        onSelectedIndexChange = { s.setUpdateSource(it) },
                    )
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "使用自定义页面", summary = "输入 URL 后在内置浏览器中打开", onClick = { showCustomUrl = true })
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "帮助与反馈", onClick = { vm.openWeb(BackendApi.TROUBLESHOOT_URL, "帮助") })
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "用户协议与隐私政策", onClick = onOpenTerms)
                    com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingRow(title = "给我们点个Star！", onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(BackendApi.GITHUB_REPO),
                                ),
                            )
                        }
                    })
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false }, onOpenWeb = { vm.openWeb(it, "关于") })
    }
    if (showReset) {
        ResetDialog(
            onDismiss = { showReset = false },
            onConfirm = {
                showReset = false
                BackgroundImage.file(context).delete()
                vm.resetAll { vm.toast("重置成功，请重启 HoYoGet Next") }
            },
        )
    }
    if (showColor) {
        ColorPickerDialog(
            current = accentValue,
            source = accentSource,
            onDismiss = { showColor = false },
            onSource = { s.setAccentSource(it) },
            onPick = {
                s.setAccentSource(2)
                s.setAccentColor(it)
                s.setAccentColorMode(1)
                showColor = false
            },
        )
    }
    if (showClearCookies.value) {
        ClearCookiesDialog(
            onDismiss = { showClearCookies.value = false },
            onConfirm = {
                showClearCookies.value = false
                runCatching {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                }
                vm.toast("清除成功")
            },
        )
    }
    if (showCustomUrl) {
        CustomUrlDialog(onDismiss = { showCustomUrl = false }, onOpen = { url -> vm.openWeb(url, "自定义页面") })
    }
    if (showJumpTarget) {
        JumpTargetSheet(vm = vm, onDismiss = { showJumpTarget = false })
    }
    com.vanillanahida.hoyogetnext.ui.components.AnnouncementSheet(
        show = showAnnouncements,
        text = announcementText,
        loading = announcementLoading,
    )
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit, onOpenWeb: (String) -> Unit) {
    val show = remember { mutableStateOf(true) }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "关于 HoYoGet Next",
        summary = "版本 " + BuildConfig.VERSION_NAME,
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            Text(
                "利用有限的课余时间，我们制作出了 HoYoGet Next。尽管它还不够完美，但我们始终在努力改进！\n" +
                    "如果你喜欢 HoYoGet Next，可以通过赞助支持我们。你的赞助将用于维持服务器的运行！\n\n" +
                    "感谢为 HoYoGet Next 提供反馈与建议的用户们，他们让 HoYoGet Next 变得更好！",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(10.dp))
            Text("开发者  |  masm611  TRIM5829", style = MiuixTheme.textStyles.footnote1)
            Text("© 2024–2026 masm611 & TRIM5829", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton("官方网站", onClick = { onOpenWeb(BackendApi.HOME_URL) }, modifier = Modifier.weight(1f))
                TextButton("去点 Star", onClick = { onOpenWeb(BackendApi.GITHUB_REPO) }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton("用户协议", onClick = { onOpenWeb(BackendApi.AGREEMENT_URL) }, modifier = Modifier.weight(1f))
                TextButton("隐私政策", onClick = { onOpenWeb(BackendApi.PRIVACY_URL) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ResetDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "重置应用",
        summary = "确认要清除本地数据并重置到初始状态吗？注意，清除后将无法恢复！",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = onConfirm, modifier = Modifier.weight(1f)) {
                Text("确定", style = MiuixTheme.textStyles.button)
            }
            TextButton("取消", onClick = {
                show.value = false
                onDismiss()
            }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CustomUrlDialog(onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val show = remember { mutableStateOf(true) }
    var url by remember { mutableStateOf("") }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "使用自定义页面",
        summary = "输入 URL",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            TextField(value = url, onValueChange = { url = it }, label = "输入 URL")
            Spacer(Modifier.height(10.dp))
            Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = {
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    show.value = false
                    onDismiss()
                    onOpen(url)
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("进入", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun JumpTargetSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    val targets by vm.jumpTargets.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.loadJumpTargets() }
    SuperBottomSheet(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "选择跳转目标",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            if (targets.isEmpty()) {
                Text(
                    "正在加载列表……",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                targets.forEach { t ->
                    BasicComponent(
                        title = t.name,
                        onClick = {
                            vm.setJumpTarget(t.path)
                            show.value = false
                            onDismiss()
                        },
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
            Text(
                "目前仅支持部分小程序，我们正积极与其他小程序沟通对接",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun ColorPickerDialog(
    current: Long,
    source: Int,
    onDismiss: () -> Unit,
    onSource: (Int) -> Unit,
    onPick: (Long) -> Unit,
) {
    val show = remember { mutableStateOf(true) }
    val base = androidx.compose.ui.graphics.Color(current)
    var r by remember { mutableStateOf(base.red) }
    var g by remember { mutableStateOf(base.green) }
    var b by remember { mutableStateOf(base.blue) }
    val custom = androidx.compose.ui.graphics.Color(r, g, b)
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "主题色",
        summary = "选择主题色来源",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            // 两种自动取色来源
            listOf(
                0 to ("应用内背景取色" to "从自定义背景图片提取主题色（默认）"),
                1 to ("系统壁纸取色" to "从系统壁纸提取主题色（Android 12+）"),
            ).forEach { (value, texts) ->
                Row(
                    Modifier.fillMaxWidth().clickable { onSource(value) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(22.dp).clip(CircleShape).background(MiuixTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        if (source == value) {
                            CheckIcon(
                                modifier = Modifier.size(16.dp),
                                tint = androidx.compose.ui.graphics.Color.White,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(texts.first, style = MiuixTheme.textStyles.body1)
                        Text(
                            texts.second,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Text("预设颜色", style = MiuixTheme.textStyles.body1)
            AccentColor.entries.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        Column(
                            Modifier.weight(1f).clickable { onPick(item.argb) }.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(item.color),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.argb == current && source == 2) {
                                    CheckIcon(
                                        modifier = Modifier.size(16.dp),
                                        tint = androidx.compose.ui.graphics.Color.White,
                                    )
                                }
                            }
                            Text(item.label, style = MiuixTheme.textStyles.footnote2, maxLines = 1)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(10.dp))
            com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Text("自定义颜色", style = MiuixTheme.textStyles.body1)
            listOf("R" to r, "G" to g, "B" to b).forEach { (label, value) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    Slider(
                        value = value,
                        onValueChange = { v ->
                            when (label) { "R" -> r = v; "G" -> g = v; else -> b = v }
                        },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    Text(
                        (value * 255).toInt().toString(),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(custom))
                Spacer(Modifier.width(12.dp))
                Text(String.format("#%02X%02X%02X", (r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt()), style = MiuixTheme.textStyles.footnote1)
                Spacer(Modifier.weight(1f))
                com.vanillanahida.hoyogetnext.ui.components.style.TextButton(text = "使用此颜色", onClick = {
                    onPick(
                        (0xFFL shl 24) or
                            ((r * 255).toInt().toLong() shl 16) or
                            ((g * 255).toInt().toLong() shl 8) or
                            (b * 255).toInt().toLong(),
                    )
                })
            }
            Spacer(Modifier.height(6.dp))
            TextButton("关闭", onClick = {
                show.value = false
                onDismiss()
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    com.vanillanahida.hoyogetnext.ui.components.style.TextButton(text = text, onClick = onClick, modifier = modifier)
}
@Composable
private fun ClearCookiesDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "清除Cookies",
        summary = "清除所有WebView的Cookies，这将使你从绝大多数网页退出登录。用户Cookies的导出不受此影响。确定要清除吗？",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(),
                onClick = {
                    show.value = false
                    onConfirm()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("确定", style = MiuixTheme.textStyles.button)
            }
            TextButton("取消", onClick = {
                show.value = false
                onDismiss()
            }, modifier = Modifier.weight(1f))
        }
    }
}
