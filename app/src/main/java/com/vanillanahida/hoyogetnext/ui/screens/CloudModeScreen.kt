package com.vanillanahida.hoyogetnext.ui.screens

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.core.Games
import com.vanillanahida.hoyogetnext.net.BackendApi
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.theme.LocalAccent
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.Button
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CardDefaults
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun CloudModeScreen(vm: AppViewModel, onOpenCloud: (String, String) -> Unit) {
    val context = LocalContext.current
    var selected by remember { mutableIntStateOf(0) }
    val cloud = Games.clouds[selected]
    val accent = LocalAccent.current
    val link by vm.linkResult.collectAsStateWithLifecycle()
    val showExit = remember { mutableStateOf(false) }
    var showSteps by remember { mutableStateOf(true) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
            Column(Modifier.padding(18.dp)) {
                Text("选择云游戏", style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(4.dp))
                Text(
                    "进入云游戏后，打开抽卡历史记录页面，即可获取到链接",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Games.clouds.forEachIndexed { index, game ->
                        val selectedCard = index == selected
                        Card(
                            modifier = Modifier.weight(1f),
                            onClick = { selected = index },
                            colors = if (selectedCard) {
                                CardDefaults.defaultColors(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f), MiuixTheme.colorScheme.onSurface)
                            } else CardDefaults.defaultColors(),
                        ) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                Text(
                                    game.name,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (selectedCard) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = { onOpenCloud(cloud.url, cloud.name) }, modifier = Modifier.fillMaxWidth()) {
                    Text("进入" + cloud.name, style = MiuixTheme.textStyles.button)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(text = "退出云游戏获取", onClick = { showExit.value = true }, modifier = Modifier.fillMaxWidth())
            }
        }

        Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors(), onClick = { showSteps = !showSteps }) {
            Column(Modifier.padding(16.dp)) {
                Text("操作步骤", style = MiuixTheme.textStyles.title4)
                AnimatedVisibility(visible = showSteps) {
                    Column {
                        Spacer(Modifier.height(6.dp))
                        StepItem("1.进入抽卡界面，打开历史记录")
                        Text(
                            "原神：抽卡页面左下方点击「历史记录」按钮\n崩铁：抽卡页面左下方点击「查看详情」按钮",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(8.dp))
                        StepItem("2.程序会自动获取到链接，并复制到剪贴板")
                        StepItem("3.如果打开页面后没有提示，可以尝试多翻几页历史记录")
                    }
                }
            }
        }

        if (link != null) {
            Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors()) {
                Column(Modifier.padding(16.dp)) {
                    Text("已获取到链接", style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        link!!.url,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 3,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = {
                        context.copyToClipboard(link!!.url)
                        vm.toast("已复制到剪贴板")
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("复制链接", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth(), colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors(), onClick = {
            vm.openWeb(BackendApi.TROUBLESHOOT_URL, "无法获取到链接？")
        }) {
            Column(Modifier.padding(16.dp)) {
                Text("无法获取到链接？", style = MiuixTheme.textStyles.title4)
                Text(
                    "云游戏获取依赖网页中的抽卡历史记录请求，可以尝试多翻几页或更换云游戏。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }

    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = showExit,
        title = "退出云游戏获取",
        summary = "退出后，若要再次进入游戏，需要重新排队\n确定要退出吗？",
        onDismissRequest = { showExit.value = false },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = {
                showExit.value = false
                vm.toast("已退出云游戏获取")
            }, modifier = Modifier.weight(1f)) {
                Text("确认", style = MiuixTheme.textStyles.button)
            }
            TextButton(text = "取消", onClick = { showExit.value = false }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StepItem(text: String) {
    Text(text, style = MiuixTheme.textStyles.footnote1)
}