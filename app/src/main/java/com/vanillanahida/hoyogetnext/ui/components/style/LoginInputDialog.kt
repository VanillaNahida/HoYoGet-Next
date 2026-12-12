package com.vanillanahida.hoyogetnext.ui.components.style

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle
import com.vanillanahida.hoyogetnext.ui.theme.LocalInterfaceStyle
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 登录输入弹层：底部卡片随输入法上移，打开后自动聚焦首个输入框并呼出键盘。
 *
 * 使用 [imePadding] 而不是自己测量 IME，确保不同设备上的窗口 inset 都能驱动卡片移动。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LoginInputDialog(
    show: MutableState<Boolean>,
    title: String,
    summary: String,
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
    onDismissRequest: () -> Unit,
    autoFocusRequester: FocusRequester? = null,
    content: @Composable () -> Unit,
) {
    if (!show.value) return
    val material = LocalInterfaceStyle.current == InterfaceStyle.Material3
    val keyboard = LocalSoftwareKeyboardController.current
    val scrimInteraction = remember { MutableInteractionSource() }

    val dismiss = {
        keyboard?.hide()
        onDismissRequest()
    }

    LaunchedEffect(autoFocusRequester) {
        if (autoFocusRequester != null) {
            // 等 Dialog 窗口挂载并完成首帧布局，否则 requestFocus 可能找不到焦点目标。
            delay(180)
            runCatching { autoFocusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.windowDimming)
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = dismiss,
                ),
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val maxPanelHeight = maxHeight
                Surface(
                    modifier = Modifier
                        .widthIn(max = if (material) 420.dp else 480.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxPanelHeight)
                        .pointerInput(Unit) { detectTapGestures { /* 消费卡片内的点击 */ } },
                    shape = if (material) MaterialTheme.shapes.extraLarge else RoundedCornerShape(28.dp),
                    color = backgroundColor,
                    contentColor = MiuixTheme.colorScheme.onSurface,
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(title, style = MiuixTheme.textStyles.title3)
                        Text(summary, style = MiuixTheme.textStyles.footnote1)
                        content()
                    }
                }
            }
        }
    }
}
