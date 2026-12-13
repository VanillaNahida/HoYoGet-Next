package com.vanillanahida.hoyogetnext.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanillanahida.hoyogetnext.R
import com.vanillanahida.hoyogetnext.core.UserAccount
import com.vanillanahida.hoyogetnext.ui.components.QrImage
import com.vanillanahida.hoyogetnext.vm.AppViewModel
import com.vanillanahida.hoyogetnext.ui.components.style.BasicComponent
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import com.vanillanahida.hoyogetnext.ui.components.style.TextField
import com.vanillanahida.hoyogetnext.ui.components.style.SuperBottomSheet
import com.vanillanahida.hoyogetnext.ui.components.style.LoginInputDialog
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class LoginMode(val label: String) {
    QR("扫码登录"),
    SMS("短信登录"),
    PASSWORD("密码登录"),
    COOKIES("Cookies登录"),
}

@Composable
fun LoginMethodSheet(
    onDismiss: () -> Unit,
    onChoose: (LoginMode) -> Unit,
    onWebLogin: () -> Unit = {},
) {
    val show = remember { mutableStateOf(true) }
    SuperBottomSheet(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "账号登录获取",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            LoginMode.entries.forEach { mode ->
                BasicComponent(
                    title = mode.label,
                    onClick = {
                        show.value = false
                        onChoose(mode)
                    },
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun QrLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    val ticket by vm.qrTicket.collectAsStateWithLifecycle()
    val state by vm.qrState.collectAsStateWithLifecycle()
    val message by vm.qrMessage.collectAsStateWithLifecycle()

    // 每次打开都重新申请二维码（避免复用上一次的旧码）
    androidx.compose.runtime.LaunchedEffect(Unit) {
        vm.startQrLogin()
    }
    // 登录成功后自动关闭弹层
    androidx.compose.runtime.LaunchedEffect(state) {
        if (state == com.vanillanahida.hoyogetnext.net.PassportApi.QrState.CONFIRMED) {
            show.value = false
            onDismiss()
        }
    }

    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "扫码登录",
        summary = "使用米游社APP扫码登录",
        onDismissRequest = {
            vm.stopQrLogin()
            show.value = false
            onDismiss()
        },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            val url = ticket?.url
            if (url != null) {
                QrImage(url, size = 210)
            } else {
                com.vanillanahida.hoyogetnext.ui.components.style.InfiniteProgressIndicator()
            }
            Spacer(Modifier.height(8.dp))
            Text(
                message.ifBlank { "请使用米游社APP扫码登录" },
                style = MiuixTheme.textStyles.footnote2,
                color = if (state == com.vanillanahida.hoyogetnext.net.PassportApi.QrState.EXPIRED) {
                    MiuixTheme.colorScheme.error
                } else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(text = "刷新二维码", onClick = {
                    vm.stopQrLogin()
                    vm.startQrLogin()
                }, modifier = Modifier.weight(1f))
                TextButton(text = "取消登录", onClick = {
                    vm.stopQrLogin()
                    show.value = false
                    onDismiss()
                }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun SmsLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    var mobile by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var countdown by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val smsSignal by vm.smsSentSignal.collectAsStateWithLifecycle()
    val phoneFocus = remember { FocusRequester() }

    // 发送成功后从 60 秒开始倒计时
    androidx.compose.runtime.LaunchedEffect(smsSignal) {
        if (smsSignal > 0L) {
            sent = true
            sending = false
            countdown = 60
        }
    }
    androidx.compose.runtime.LaunchedEffect(countdown) {
        if (countdown > 0) {
            kotlinx.coroutines.delay(1000)
            countdown -= 1
        }
    }

    LoginInputDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "短信登录",
        summary = "手机短信登录",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
        autoFocusRequester = phoneFocus,
    ) {
        Column {
            TextField(value = mobile, onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(11) }, label = "手机号", modifier = Modifier.focusRequester(phoneFocus), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Phone))
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                TextField(value = code, onValueChange = { code = it.filter { c -> c.isDigit() }.take(6) }, label = "验证码", modifier = Modifier.weight(1f), keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number))
                TextButton(
                    text = when {
                        countdown > 0 -> countdown.toString() + "s"
                        sending -> "发送中…"
                        sent -> "重新获取"
                        else -> "获取验证码"
                    },
                    enabled = countdown == 0 && !sending,
                    onClick = {
                        if (countdown > 0 || sending) return@TextButton
                        sending = true
                        vm.requestSmsCaptcha(mobile) { ok ->
                            sending = false
                            if (!ok) {
                                // 失败或需要人机验证：立即恢复按钮
                                countdown = 0
                            }
                        }
                    },
                )
            }
            Spacer(Modifier.height(12.dp))
            TextButton(text = "登录", onClick = {
                if (code.length != 6) vm.toast("需要六位数验证码") else {
                    vm.loginBySms(mobile, code)
                    show.value = false
                    onDismiss()
                }
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun PasswordLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var cool by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val aigis by vm.aigisChallenge.collectAsStateWithLifecycle()
    val accountFocus = remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(aigis) {
        // 触发人机验证时关闭密码弹层，验证完成后由 ViewModel 继续登录
        if (aigis != null) {
            submitting = false
            show.value = false
            onDismiss()
        }
    }
    androidx.compose.runtime.LaunchedEffect(cool) {
        if (cool > 0) {
            kotlinx.coroutines.delay(1000)
            cool -= 1
        }
    }

    LoginInputDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "密码登录",
        summary = "使用米游社账号登录",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
        autoFocusRequester = accountFocus,
    ) {
        Column {
            TextField(value = account, onValueChange = { account = it }, label = "手机号/邮箱", modifier = Modifier.focusRequester(accountFocus))
            Spacer(Modifier.height(8.dp))
            TextField(
                value = password,
                onValueChange = { password = it },
                label = "密码",
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None
                    else PasswordVisualTransformation(),
                // 小眼睛按钮（Material Symbols 的 visibility / visibility_off）
                trailingIcon = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.focusProperties { canFocus = false },
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                            ),
                            contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                },
            )
            Spacer(Modifier.height(12.dp))
            TextButton(
                text = when {
                    submitting -> "登录中…"
                    cool > 0 -> "请稍后再试（${cool}s）"
                    else -> "登录"
                },
                enabled = !submitting && cool == 0,
                onClick = {
                    if (account.isBlank() || password.isBlank()) {
                        vm.toast("请输入账号和密码")
                    } else {
                        submitting = true
                        vm.loginByPassword(account, password) { ok ->
                            submitting = false
                            if (ok) {
                                show.value = false
                                onDismiss()
                            } else {
                                // 失败后冷却 30 秒，避免触发 -3006 请求过于频繁
                                cool = 30
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun CookiesLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    var cookies by remember { mutableStateOf("") }
    val cookiesFocus = remember { FocusRequester() }

    LoginInputDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "Cookies登录",
        summary = "输入含 mid 与 stoken 的 Cookies",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
        autoFocusRequester = cookiesFocus,
    ) {
        Column {
            TextField(value = cookies, onValueChange = { cookies = it }, label = "输入Cookies", modifier = Modifier.focusRequester(cookiesFocus))
            Spacer(Modifier.height(8.dp))
            Text(
                "示例：mid=xxxx;stoken=yyyy;",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(12.dp))
            TextButton(text = "提交并登录", onClick = {
                if (cookies.isBlank()) vm.toast("请输入Cookies") else {
                    vm.loginByCookies(cookies)
                    show.value = false
                    onDismiss()
                }
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun UserManagerSheet(
    vm: AppViewModel,
    users: List<UserAccount>,
    selectedMid: String,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
) {
    val show = remember { mutableStateOf(true) }
    val confirmUser = remember { mutableStateOf<com.vanillanahida.hoyogetnext.core.UserAccount?>(null) }
    confirmUser.value?.let { target ->
        com.vanillanahida.hoyogetnext.ui.components.ConfirmDialog(
            show = remember { mutableStateOf(true) },
            title = "删除账号",
            message = "确定要删除「${target.nickname}」吗？该账号的登录凭证、角色与获取记录都会被移除，且无法恢复。",
            confirmText = "确认删除",
            onConfirm = {
                vm.logout(target.mid)
                confirmUser.value = null
            },
        )
    }
    SuperBottomSheet(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "米游社用户管理",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        // The Material sheet owns scrolling; Miuix keeps the existing inner scroll container.
        val scrollModifier = if (com.vanillanahida.hoyogetnext.ui.theme.LocalInterfaceStyle.current ==
            com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle.Miuix) {
            Modifier.verticalScroll(rememberScrollState())
        } else Modifier
        Column(scrollModifier.padding(bottom = 16.dp)) {
            users.forEach { user ->
                BasicComponent(
                    title = user.nickname,
                    summary = "UID ${user.mysUid}" + if (user.mid == selectedMid) " · 当前账号" else "",
                    onClick = {
                        vm.selectUser(user)
                        show.value = false
                        onDismiss()
                    },
                    rightActions = {
                        TextButton(text = "删除此账号", onClick = {
                            confirmUser.value = user
                        })
                    },
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(text = "添加新用户", onClick = {
                show.value = false
                onAdd()
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun CookiesExportDialog(user: UserAccount, onDismiss: () -> Unit, onCopy: () -> Unit) {
    val show = remember { mutableStateOf(true) }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "导出Cookies",
        summary = "可复制到其它设备或工具使用",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            Text(
                "mid=${user.mid};stoken=${user.stoken};",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(12.dp))
            TextButton(text = "复制", onClick = onCopy, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    com.vanillanahida.hoyogetnext.ui.components.style.TextButton(text = text, onClick = onClick, modifier = modifier)
}
