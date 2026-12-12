package com.vanillanahida.hoyogetnext.ui.about

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.BuildConfig
import com.vanillanahida.hoyogetnext.R
import com.vanillanahida.hoyogetnext.core.AppGraph
import com.vanillanahida.hoyogetnext.core.UserSettings
import com.vanillanahida.hoyogetnext.net.BackendApi
import com.vanillanahida.hoyogetnext.ui.components.CachedNetImage
import com.vanillanahida.hoyogetnext.ui.theme.AccentColor
import com.vanillanahida.hoyogetnext.ui.theme.HoYoGetTheme
import com.vanillanahida.hoyogetnext.ui.theme.ThemeMode
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.MenuPopup
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MAINTAINER_AVATAR = "https://q1.qlogo.cn/g?b=qq&nk=3051979160&s=640"
private const val MAINTAINER_NAME = "香草味的纳西妲喵"
private const val MAINTAINER_BIO = "珍贵的东西绝不会消失 ，因为奇迹与爱一直停留"

/** 独立的「关于」页面：维护者信息、版本、链接与版权说明。 */
class AboutActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = remember { UserSettings(AppGraph.prefs, AppGraph.accounts) }
            val interfaceStyle by settings.interfaceStyle.collectAsStateWithLifecycle()
            val theme by settings.theme.collectAsStateWithLifecycle()
            val accent by settings.accentColor.collectAsStateWithLifecycle()
            val alphaNormal by settings.cardAlphaNormal.collectAsStateWithLifecycle()
            val alphaBg by settings.cardAlphaBgimg.collectAsStateWithLifecycle()
            HoYoGetTheme(
                interfaceStyle = com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle.of(interfaceStyle),
                mode = ThemeMode.of(theme),
                accent = AccentColor.of(accent),
                cardAlpha = if (theme == 3) 1f - alphaBg else 1f - alphaNormal,
            ) {
                AboutScreen(onBack = { finish() })
            }
        }
    }

    private fun openUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    @Composable
    private fun AboutScreen(onBack: () -> Unit) {
        val showGroups = remember { mutableStateOf(false) }
        val context = this
        Scaffold(
            containerColor = MiuixTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = "关于本应用",
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(MiuixIcons.Useful.Back, contentDescription = "返回", modifier = Modifier.size(22.dp))
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(18.dp))
                // 维护者头像（复用应用图标），带主题色圆环
                Box(
                    Modifier
                        .size(128.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(30.dp))
                        .border(
                            3.dp,
                            MiuixTheme.colorScheme.primary,
                            androidx.compose.foundation.shape.RoundedCornerShape(30.dp),
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val iconBmp = remember {
                        runCatching {
                            ctx.packageManager.getApplicationIcon(ctx.packageName).toBitmap()
                        }.getOrNull()
                    }
                    if (iconBmp != null) {
                        Image(
                            bitmap = iconBmp.asImageBitmap(),
                            contentDescription = "维护者头像",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)),
                        )
                    } else {
                        Box(Modifier.fillMaxSize().clip(CircleShape), contentAlignment = Alignment.Center) {
                            Text("米", style = MiuixTheme.textStyles.title1)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("HoYoGet Next", style = MiuixTheme.textStyles.title1, textAlign = TextAlign.Center)
                Text(
                    "版本号 ${BuildConfig.VERSION_NAME}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "By VanillaNahida（香草味的纳西妲喵）",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "基于 HoYoGet 重写",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))

                // 入口
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EntryCard("GitHub 仓库", Modifier.weight(1f)) {
                        context.openUrl(BackendApi.GITHUB_REPO)
                    }
                    EntryCard("作者的B站主页", Modifier.weight(1f)) {
                        context.openUrl(BackendApi.BILIBILI_SPACE)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EntryCard("问题反馈", Modifier.weight(1f)) {
                        context.openUrl(BackendApi.GITHUB_ISSUES)
                    }
                    // 菜单以这个 Box 为锚点，展开后右对齐到卡片右缘。
                    Box(Modifier.weight(1f)) {
                        EntryCard("加入QQ群", Modifier.fillMaxWidth()) { showGroups.value = true }
                        MenuPopup(
                            expanded = showGroups,
                            items = BackendApi.QQ_GROUPS.map { it.name },
                            onSelectedIndexChange = { context.openUrl(BackendApi.QQ_GROUPS[it].url) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                MaintainerCard()
                Spacer(Modifier.height(18.dp))

                InfoCard(
                    title = "这是什么？",
                    body = "HoYoGet Next 是一个快捷获取米家游戏抽卡分析链接的工具，支持账号登录、ADB 抓取与云游戏三种方式。",
                )
                Spacer(Modifier.height(10.dp))
                InfoCard(
                    title = "与原版的关系",
                    body = "本项目是基于原版 HoYoGet 的界面与流程重写（Kotlin + Compose Multiplatform + miuix）得到的，" +
                        "并非原作者的官方版本。\n\n原版 HoYoGet 作者：masm611、TRIM5829。\n" +
                        "本fork版维护者：VanillaNahida（对重写代码与后续维护负责）。\n" +
                        "请尊重原作者的许可协议。",
                )
                Spacer(Modifier.height(10.dp))
                InfoCard(
                    title = "版权声明",
                    body = "© 2024–2026 masm611 & TRIM5829（原版 HoYoGet）\n" +
                        "© 2026 VanillaNahida（本fork版重写作者）\n" +
                        "游戏素材与商标归 miHoYo 所有，本应用与米哈游无隶属关系。",
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "如果你喜欢这个项目，欢迎给这个项目点个Star支持一下！",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    @Composable
    private fun EntryCard(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
        Card(modifier = modifier, onClick = onClick) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = MiuixTheme.textStyles.body1, textAlign = TextAlign.Center)
            }
        }
    }

    /** 维护者名片：QQ 头像走磁盘缓存（7 天内不重复联网），加载完成前显示昵称首字。 */
    @Composable
    private fun MaintainerCard() {
        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CachedNetImage(
                    url = MAINTAINER_AVATAR,
                    size = 56.dp,
                    contentDescription = MAINTAINER_NAME + "的头像",
                    fallbackText = MAINTAINER_NAME.take(1),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(MAINTAINER_NAME, style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        MAINTAINER_BIO,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }

    @Composable
    private fun InfoCard(title: String, body: String) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(title, style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(8.dp))
                Text(body, style = MiuixTheme.textStyles.footnote1)
            }
        }
    }
}