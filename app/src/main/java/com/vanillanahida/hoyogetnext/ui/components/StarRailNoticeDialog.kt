package com.vanillanahida.hoyogetnext.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 星铁取链受限说明弹窗。
 *
 * 需求：检测到已登录账号后弹出，说明「账号登录方式拿不到星铁链接」；倒计时结束前弹窗不可关闭，
 * 倒计时结束后可点击确认按钮关闭；关闭后由调用方持久化「已确认」，之后不再提示。
 *
 * 不可关闭的实现：对话框的 onDismissRequest 传空实现，点击空白处与返回手势都不会关闭弹窗，
 * 只有倒计时归零后的确认按钮能把它关掉。
 */
@Composable
fun StarRailNoticeDialog(
    show: () -> Boolean,
    countdownSeconds: Int = 10,
    onAcknowledge: () -> Unit,
) {
    if (!show()) return

    var remaining by remember { mutableIntStateOf(countdownSeconds) }

    // 弹窗显示期间开始倒计时；倒计时结束前确认按钮不可用。
    LaunchedEffect(countdownSeconds) {
        remaining = countdownSeconds
        while (remaining > 0) {
            delay(1000)
            remaining -= 1
        }
    }

    SuperDialog(
        backgroundColor = MiuixTheme.colorScheme.surface,
        show = remember { mutableStateOf(true) },
        title = "提示",
        // 空实现：屏蔽点击空白处与返回手势，倒计时结束前无法关闭。
        onDismissRequest = {},
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "请注意：由于米哈游官方对相关网络请求的限制，无法通过账号登录方法获取星铁的链接，请使用右上角的云游戏或ADB方法获取。",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(20.dp))
            TextButton(
                text = if (remaining > 0) "我已知晓并不再提示（" + remaining + "s）" else "我已知晓并不再提示",
                onClick = {
                    if (remaining <= 0) onAcknowledge()
                },
                enabled = remaining <= 0,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
