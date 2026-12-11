package com.vanillanahida.hoyogetnext.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.core.GameRole
import com.vanillanahida.hoyogetnext.ui.components.copyToClipboard
import com.vanillanahida.hoyogetnext.ui.components.NetImage
import com.vanillanahida.hoyogetnext.ui.theme.LocalAccent
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.BasicComponent
import com.vanillanahida.hoyogetnext.ui.components.style.Button
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.CardDefaults
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AccountModeScreen(vm: AppViewModel, onOpenWeb: (String, String) -> Unit) {
    val context = LocalContext.current
    val users by vm.users.collectAsStateWithLifecycle()
    val roles by vm.roles.collectAsStateWithLifecycle()
    val selectedMid by vm.selectedMid.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val needVerify by vm.deviceVerifyNeeded.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val accent = LocalAccent.current

    val current = users.firstOrNull { it.mid == selectedMid }

    var showLoginSheet by remember { mutableStateOf(false) }
    var loginMode by remember { mutableStateOf<LoginMode?>(null) }
    var showUserSheet by remember { mutableStateOf(false) }
    var exportCookies by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = com.vanillanahida.hoyogetnext.ui.theme.LocalCardAlpha.current))) {
            Column(Modifier.padding(18.dp)) {
                if (current == null) {
                    Text("未登录米游社", style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "登录后即可查询绑定的原神/绝区零角色，并直接生成抽卡记录链接。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(colors = com.vanillanahida.hoyogetnext.ui.components.style.ButtonDefaults.buttonColorsPrimary(), onClick = { showLoginSheet = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("使用米游社账号登录", style = MiuixTheme.textStyles.button)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                            com.vanillanahida.hoyogetnext.ui.components.NetImage(
                                url = current.avatar,
                                size = 46.dp,
                                fallbackText = if (current.nickname.startsWith("[")) "米" else current.nickname.take(1),
                                background = MiuixTheme.colorScheme.primary.copy(alpha = 0.22f),
                                fallbackColor = MiuixTheme.colorScheme.primary,
                            )
                            if (current.pendant.isNotBlank()) {
                                com.vanillanahida.hoyogetnext.ui.components.NetImage(
                                    url = current.pendant,
                                    size = 58.dp,
                                    fallbackText = "",
                                    background = androidx.compose.ui.graphics.Color.Transparent,
                                    fallbackColor = androidx.compose.ui.graphics.Color.Transparent,
                                )
                            }
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(current.nickname, style = MiuixTheme.textStyles.title4, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (current.mysUid.isBlank()) "米游社 UID 未知" else "UID " + current.mysUid,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        TextButton(text = "用户管理", onClick = { showUserSheet = true })
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(text = "刷新数据", onClick = { vm.refreshRoles() }, modifier = Modifier.weight(1f))
                        TextButton(text = "导出Cookies", onClick = { exportCookies = true }, modifier = Modifier.weight(1f))
                    }
                }
                if (busy && status.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(status, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            }
        }

        if (current != null && needVerify) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = com.vanillanahida.hoyogetnext.ui.theme.LocalCardAlpha.current))) {
                Column(Modifier.padding(16.dp)) {
                    Text("新设备登录验证", style = MiuixTheme.textStyles.title4)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "账号需要在米哈游完成新设备验证后，才能读取昵称与米游社 UID。\n" +
                            "抽卡链接不受影响，仍可正常获取。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton("前往验证", onClick = {
                            onOpenWeb("https://user.mihoyo.com/", "新设备登录验证")
                        }, modifier = Modifier.weight(1f))
                        TextButton("重新检查", onClick = { vm.refreshRoles() }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (current != null) {
            if (roles.isEmpty()) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = com.vanillanahida.hoyogetnext.ui.theme.LocalCardAlpha.current))) {
                    Column(Modifier.padding(16.dp)) {
                        Text("没有查询到游戏账号", style = MiuixTheme.textStyles.title4)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "账号登录获取仅适用于原神和绝区零；请确认该米游社账号已绑定角色。",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = com.vanillanahida.hoyogetnext.ui.theme.LocalCardAlpha.current))) {
                    Column {
                        roles.forEachIndexed { index, role ->
                            RoleRow(role = role, busy = busy, onClick = { vm.fetchLinkByAccount(role) })
                            if (index != roles.lastIndex) {
                                com.vanillanahida.hoyogetnext.ui.components.style.HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = com.vanillanahida.hoyogetnext.ui.components.appCardColors(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("提示：", style = MiuixTheme.textStyles.title4, color = MiuixTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "由于米哈游官方对相关网络请求的限制，无法通过此方法获取星铁的链接，请使用云游戏或ADB方法获取",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurface,
                )
            }
        }

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = com.vanillanahida.hoyogetnext.ui.theme.LocalCardAlpha.current)), onClick = {
            onOpenWeb("https://www.wyylkjs.com/HoYoGet/docs/site/troubleshooting/", "使用帮助")
        }) {
            Column(Modifier.padding(16.dp)) {
                Text("使用帮助", style = MiuixTheme.textStyles.title4)
                Text(
                    "查看账号登录、Cookies 导出与链接使用说明。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }

    if (showLoginSheet) {
        LoginMethodSheet(
            onDismiss = { showLoginSheet = false },
            onChoose = { mode ->
                showLoginSheet = false
                loginMode = mode
            },
            onWebLogin = {
                showLoginSheet = false
                vm.openWebLogin()
            },
        )
    }
    when (loginMode) {
        LoginMode.QR -> QrLoginDialog(vm, onDismiss = { loginMode = null })
        LoginMode.SMS -> SmsLoginDialog(vm, onDismiss = { loginMode = null })
        LoginMode.PASSWORD -> PasswordLoginDialog(vm, onDismiss = { loginMode = null })
        LoginMode.COOKIES -> CookiesLoginDialog(vm, onDismiss = { loginMode = null })
        null -> Unit
    }

    if (showUserSheet) {
        UserManagerSheet(
            vm = vm,
            users = users,
            selectedMid = selectedMid,
            onDismiss = { showUserSheet = false },
            onAdd = {
                showUserSheet = false
                showLoginSheet = true
            },
        )
    }

    if (exportCookies && current != null) {
        CookiesExportDialog(
            user = current,
            onDismiss = { exportCookies = false },
            onCopy = {
                context.copyToClipboard("mid=${current.mid};stoken=${current.stoken};", "HoYoGet Next")
                vm.toast("Cookies已复制到剪贴板")
            },
        )
    }
}

@Composable
private fun RoleRow(role: GameRole, busy: Boolean, onClick: () -> Unit) {
    BasicComponent(
        title = role.nickname.ifBlank { role.gameType } + " · " + role.displayGame,
        summary = "${role.gameType} | ${role.regionName} | Lv.${role.level}",
        onClick = onClick,
        rightActions = {
            Text(
                if (busy) "正在获取" else "获取链接",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
            )
        },
        insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    )
}
