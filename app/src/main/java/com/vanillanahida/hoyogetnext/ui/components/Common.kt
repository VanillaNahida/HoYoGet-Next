package com.vanillanahida.hoyogetnext.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.vanillanahida.hoyogetnext.ui.components.style.BasicComponent
import com.vanillanahida.hoyogetnext.ui.components.style.Card
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TextButton
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

fun Context.copyToClipboard(text: String, label: String = "HoYoGet Next") {
    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun Context.openUrl(url: String) {
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote2,
        // 和卡片里的设置内容同色（其余地方用 onBackgroundVariant 会偏灰）
        color = MiuixTheme.colorScheme.onSurface,
        modifier = modifier.padding(start = 28.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
fun SettingRow(
    title: String,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    right: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (right == null) {
        BasicComponent(
            title = title,
            summary = summary,
            modifier = modifier,
            onClick = onClick,
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        )
    } else {
        BasicComponent(
            title = title,
            summary = summary,
            modifier = modifier,
            onClick = onClick,
            rightActions = { right() },
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

/** 卡片统一配色：容器透明度由设置里的「卡片透明度」决定。 */
@Composable
fun appCardColors(): com.vanillanahida.hoyogetnext.ui.components.style.CardColors =
    com.vanillanahida.hoyogetnext.ui.components.style.CardDefaults.defaultColors(
        top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surfaceContainer.copy(
            alpha = com.vanillanahida.hoyogetnext.ui.theme.LocalCardAlpha.current,
        ),
        top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurface,
    )

/** 二次确认弹层：删除/清空等不可逆操作前调用。 */
@Composable
fun ConfirmDialog(
    show: MutableState<Boolean>,
    title: String,
    message: String,
    confirmText: String = "确认删除",
    onConfirm: () -> Unit,
) {
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = title,
        onDismissRequest = { show.value = false },
    ) {
        Column {
            Text(message, style = MiuixTheme.textStyles.footnote1)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "取消",
                    onClick = { show.value = false },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = confirmText,
                    onClick = {
                        show.value = false
                        onConfirm()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * 获取结果弹窗：仿原版 HoYoGet —— 只读文本框展示链接并自动复制。
 */
@Composable
fun LinkResultDialog(
    url: String?,
    showUrl: Boolean,
    showJump: Boolean,
    gameHint: String,
    sourceLabel: String,
    onCopy: () -> Unit,
    onJump: () -> Unit,
    onDismiss: () -> Unit,
    onEditTarget: () -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val show: MutableState<Boolean> = remember(url) { mutableStateOf(url != null) }
    // 自动复制到剪贴板（原版行为）
    androidx.compose.runtime.LaunchedEffect(url) {
        if (url != null && url.isNotBlank()) onCopy()
    }
    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "提示",
        onDismissRequest = {
            show.value = false
            onDismiss()
        },
    ) {
        Column {
            if (gameHint.isNotBlank()) {
                Text(gameHint, style = MiuixTheme.textStyles.title4)
            }
            if (sourceLabel.isNotBlank()) {
                Text(
                    sourceLabel,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "已获取到抽卡分析链接并复制到剪贴板\n可前往抽卡分析小程序粘贴使用",
                style = MiuixTheme.textStyles.footnote2,
            )
            Spacer(Modifier.height(10.dp))
            if (showUrl && url != null) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 190.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f),
                            androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                        )
                        .padding(10.dp),
                ) {
                    val scroll = rememberScrollState()
                    BasicTextField(
                        value = url,
                        onValueChange = {},
                        readOnly = true,
                        textStyle = MiuixTheme.textStyles.footnote2.copy(
                            color = MiuixTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scroll),
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "关闭",
                    onClick = {
                        show.value = false
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
                if (showJump) {
                    TextButton(
                        text = "前往小程序",
                        onClick = {
                            onJump()
                            show.value = false
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

object Qr {
    /** 生成二维码位图（原版用 ZXing 之外的库，这里用 ZXing 等价实现）。 */
    fun bitmap(content: String, size: Int = 512): Bitmap? = runCatching {
        val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) for (y in 0 until size) {
            bmp.setPixel(x, y, if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
        }
        bmp
    }.getOrNull()
}

@Composable
fun QrImage(content: String, size: Int = 220) {
    val ctx = LocalContext.current
    val bmp = remember(content, size) { Qr.bitmap(content, size * 3) }
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "二维码",
                modifier = Modifier.size(size.dp).padding(4.dp),
            )
        }
    }
}

@Composable
fun InfoCard(title: String, body: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MiuixTheme.textStyles.title4)
            Spacer(Modifier.height(6.dp))
            Text(
                body,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
fun ActionRow(primary: String, onPrimary: () -> Unit, secondary: String? = null, onSecondary: (() -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        TextButton(text = primary, onClick = onPrimary, modifier = Modifier.weight(1f))
        if (secondary != null && onSecondary != null) {
            TextButton(text = secondary, onClick = onSecondary, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.width(96.dp),
        )
        Text(value, style = MiuixTheme.textStyles.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}