@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vanillanahida.hoyogetnext.ui.components.style

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle
import com.vanillanahida.hoyogetnext.ui.theme.LocalInterfaceStyle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Confirm
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val material: Boolean
    @Composable get() = LocalInterfaceStyle.current == InterfaceStyle.Material3

// Keep the screen API small: each branch delegates behavior and accessibility to its library.
@Composable
fun Text(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
         style: TextStyle = MiuixTheme.textStyles.main, textAlign: TextAlign? = null,
         maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip) {
    if (material) {
        val typography = MaterialTheme.typography
        val mapped = when (style) {
            MiuixTheme.textStyles.title1 -> typography.headlineLarge
            MiuixTheme.textStyles.title2 -> typography.headlineMedium
            MiuixTheme.textStyles.title3 -> typography.headlineSmall
            MiuixTheme.textStyles.title4 -> typography.titleLarge
            MiuixTheme.textStyles.body1 -> typography.bodyLarge
            MiuixTheme.textStyles.body2 -> typography.bodyMedium
            MiuixTheme.textStyles.footnote1 -> typography.bodyMedium
            MiuixTheme.textStyles.footnote2 -> typography.bodySmall
            MiuixTheme.textStyles.button -> typography.labelLarge
            MiuixTheme.textStyles.main -> typography.bodyLarge
            else -> style
        }
        androidx.compose.material3.Text(text, modifier, color, style = mapped,
            textAlign = textAlign, maxLines = maxLines, overflow = overflow)
    } else top.yukonga.miuix.kmp.basic.Text(text, modifier = modifier, color = color,
        style = style, textAlign = textAlign, maxLines = maxLines, overflow = overflow)
}

data class CardColors(val container: Color, val content: Color)
object CardDefaults {
    @Composable
    fun defaultColors(color: Color = MiuixTheme.colorScheme.surfaceContainer,
                      contentColor: Color = MiuixTheme.colorScheme.onSurface) = CardColors(color, contentColor)
}

@Composable
fun Card(modifier: Modifier = Modifier, colors: CardColors = CardDefaults.defaultColors(),
         onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    if (material) {
        val palette = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colors.container, contentColor = colors.content)
        if (onClick == null) androidx.compose.material3.Card(modifier = modifier, colors = palette, content = content)
        else androidx.compose.material3.Card(onClick = onClick, modifier = modifier, colors = palette, content = content)
    } else top.yukonga.miuix.kmp.basic.Card(modifier = modifier,
        colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(colors.container, colors.content),
        onClick = onClick, content = { Column(content = content) })
}

enum class ButtonColors { Default, Primary }
object ButtonDefaults {
    fun buttonColorsPrimary() = ButtonColors.Primary
}

@Composable
fun Button(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
           colors: ButtonColors = ButtonColors.Default, content: @Composable RowScope.() -> Unit) {
    if (material) {
        if (colors == ButtonColors.Primary) androidx.compose.material3.Button(onClick, modifier, enabled, content = content)
        else androidx.compose.material3.FilledTonalButton(onClick, modifier, enabled, content = content)
    } else top.yukonga.miuix.kmp.basic.Button(onClick = onClick, modifier = modifier, enabled = enabled,
        colors = if (colors == ButtonColors.Primary) top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary()
            else top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(), content = content)
}

@Composable
fun TextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    if (material) androidx.compose.material3.TextButton(onClick, modifier, enabled) { androidx.compose.material3.Text(text) }
    else top.yukonga.miuix.kmp.basic.TextButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)
}

@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    if (material) {
        if (tint == Color.Unspecified) {
            androidx.compose.material3.Icon(imageVector, contentDescription, modifier)
        } else {
            androidx.compose.material3.Icon(imageVector, contentDescription, modifier, tint = tint)
        }
    } else {
        if (tint == Color.Unspecified) {
            top.yukonga.miuix.kmp.basic.Icon(imageVector, contentDescription, modifier)
        } else {
            top.yukonga.miuix.kmp.basic.Icon(imageVector, contentDescription, modifier, tint = tint)
        }
    }
}

/** 对勾图标：Miuix 使用 Confirm，Material3 使用 Check。 */
@Composable
fun CheckIcon(modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    if (material) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = modifier, tint = tint)
    } else {
        Icon(MiuixIcons.Useful.Confirm, contentDescription = null, modifier = modifier, tint = tint)
    }
}

@Composable
fun IconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (material) androidx.compose.material3.IconButton(onClick, modifier, content = content)
    else top.yukonga.miuix.kmp.basic.IconButton(onClick = onClick, modifier = modifier, content = content)
}

/**
 * 菜单按钮：点击后下拉一组操作。
 * [disabledIndices] 中的项置灰且不可点。
 */
@Composable
fun MenuButton(
    items: List<String>,
    contentDescription: String,
    icon: ImageVector,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    disabledIndices: Set<Int> = emptySet(),
) {
    val expanded = remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded.value = true }) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(22.dp))
        }
        MenuPopup(expanded, items, onSelectedIndexChange, disabledIndices)
    }
}

/**
 * 下拉菜单本体：和触发控件放在同一个容器里，展开状态由调用方持有。
 * 弹出位置以所在容器为锚点；Miuix 用 ListPopup，Material3 用 DropdownMenu。
 */
@Composable
fun MenuPopup(
    expanded: MutableState<Boolean>,
    items: List<String>,
    onSelectedIndexChange: (Int) -> Unit,
    disabledIndices: Set<Int> = emptySet(),
) {
    if (material) {
        androidx.compose.material3.DropdownMenu(
            expanded = expanded.value,
            onDismissRequest = { expanded.value = false },
        ) {
            items.forEachIndexed { index, item ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { androidx.compose.material3.Text(item) },
                    enabled = index !in disabledIndices,
                    onClick = {
                        expanded.value = false
                        onSelectedIndexChange(index)
                    },
                )
            }
        }
    } else {
        top.yukonga.miuix.kmp.basic.ListPopup(
            show = expanded,
            alignment = top.yukonga.miuix.kmp.basic.PopupPositionProvider.Align.Right,
            onDismissRequest = { expanded.value = false },
        ) {
            top.yukonga.miuix.kmp.basic.ListPopupColumn {
                items.forEachIndexed { index, item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = index !in disabledIndices) {
                                expanded.value = false
                                onSelectedIndexChange(index)
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            item,
                            modifier = Modifier.weight(1f),
                            color = if (index in disabledIndices) MiuixTheme.colorScheme.disabledOnSecondaryVariant
                            else MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Scaffold(modifier: Modifier = Modifier, containerColor: Color = MiuixTheme.colorScheme.background,
             topBar: @Composable () -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    if (material) androidx.compose.material3.Scaffold(modifier = modifier, containerColor = containerColor,
        topBar = topBar, content = content)
    else top.yukonga.miuix.kmp.basic.Scaffold(modifier = modifier, containerColor = containerColor,
        topBar = topBar, content = content)
}

@Composable
fun TopAppBar(title: String, color: Color = MiuixTheme.colorScheme.background,
              navigationIcon: @Composable () -> Unit = {}, actions: @Composable RowScope.() -> Unit = {}) {
    if (material) androidx.compose.material3.TopAppBar(title = { androidx.compose.material3.Text(title) },
        navigationIcon = navigationIcon, actions = actions,
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = color))
    // 用 miuix 的小标题栏：返回按钮与标题同一行，高度也更紧凑
    else top.yukonga.miuix.kmp.basic.SmallTopAppBar(title = title, color = color,
        navigationIcon = navigationIcon, actions = { Row(content = actions) })
}

@Composable
fun Switch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    if (material) androidx.compose.material3.Switch(checked, onCheckedChange, modifier)
    else top.yukonga.miuix.kmp.basic.Switch(checked, onCheckedChange, modifier)
}

@Composable
fun Slider(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
           valueRange: ClosedFloatingPointRange<Float> = 0f..1f) {
    if (material) androidx.compose.material3.Slider(value, onValueChange, modifier, valueRange = valueRange)
    else top.yukonga.miuix.kmp.basic.Slider(value = value, onValueChange = onValueChange, modifier = modifier, valueRange = valueRange)
}

@Composable
fun HorizontalDivider(modifier: Modifier = Modifier) {
    if (material) androidx.compose.material3.HorizontalDivider(modifier)
    else top.yukonga.miuix.kmp.basic.HorizontalDivider(modifier)
}

@Composable
fun InfiniteProgressIndicator() {
    if (material) androidx.compose.material3.CircularProgressIndicator()
    else top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator()
}

@Composable
fun TextField(value: String, onValueChange: (String) -> Unit, label: String,
              modifier: Modifier = Modifier, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
              visualTransformation: VisualTransformation = VisualTransformation.None,
              trailingIcon: (@Composable () -> Unit)? = null) {
    if (material) androidx.compose.material3.OutlinedTextField(value, onValueChange, modifier,
        label = { androidx.compose.material3.Text(label) }, keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation, trailingIcon = trailingIcon)
    else top.yukonga.miuix.kmp.basic.TextField(value = value, onValueChange = onValueChange,
        label = label, modifier = modifier, keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation, trailingIcon = trailingIcon)
}

@Composable
fun BasicComponent(title: String, summary: String? = null, modifier: Modifier = Modifier,
                   onClick: (() -> Unit)? = null, insideMargin: PaddingValues = PaddingValues(16.dp),
                   rightActions: @Composable RowScope.() -> Unit = {}) {
    if (material) {
        // 不用 ListItem：摘要是多行时 ListItem 会按 three-line 处理，把右侧内容顶对齐；
        // 这里自己排一行，右侧内容始终垂直居中。
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
                .padding(insideMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                androidx.compose.material3.Text(title, style = MaterialTheme.typography.bodyLarge)
                if (summary != null) {
                    androidx.compose.material3.Text(
                        summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, content = rightActions)
        }
    } else top.yukonga.miuix.kmp.basic.BasicComponent(title = title, summary = summary, modifier = modifier,
        onClick = onClick, insideMargin = insideMargin, rightActions = rightActions)
}

@Composable
fun SuperDropdown(items: List<String>, selectedIndex: Int, title: String, summary: String? = null,
                  disabledIndices: Set<Int> = emptySet(),
                  onSelectedIndexChange: (Int) -> Unit) {
    if (material) {
        var expanded by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth()) {
            BasicComponent(title, summary, onClick = { expanded = true }, rightActions = {
                androidx.compose.material3.Text(items.getOrElse(selectedIndex) { "" }, color = MaterialTheme.colorScheme.primary)
            })
            // Anchor at the trailing inset, not at the start of the full-width settings row.
            // DropdownMenu still handles screen edges and opening above when space is limited.
            Box(Modifier.align(Alignment.BottomEnd).offset(x = (-16).dp)) {
                androidx.compose.material3.DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                    items.forEachIndexed { index, item ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    androidx.compose.material3.RadioButton(selectedIndex == index, onClick = null,
                                        enabled = index !in disabledIndices)
                                    androidx.compose.material3.Text(
                                        item,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            lineHeightStyle = LineHeightStyle(
                                                alignment = LineHeightStyle.Alignment.Center,
                                                trim = LineHeightStyle.Trim.None,
                                            ),
                                        ),
                                    )
                                }
                            },
                            enabled = index !in disabledIndices,
                            onClick = { if (index !in disabledIndices) { expanded = false; onSelectedIndexChange(index) } },
                        )
                    }
                }
            }
        }
    } else if (disabledIndices.isNotEmpty()) {
        // Miuix 0.7.2 only supports disabling the entire dropdown; render disabled rows explicitly.
        val expanded = remember { mutableStateOf(false) }
        BasicComponent(title, summary, onClick = { expanded.value = true }, rightActions = {
            Text(items.getOrElse(selectedIndex) { "" }, color = MiuixTheme.colorScheme.primary)
            top.yukonga.miuix.kmp.basic.ListPopup(
                show = expanded,
                alignment = top.yukonga.miuix.kmp.basic.PopupPositionProvider.Align.Right,
                onDismissRequest = { expanded.value = false },
            ) {
                top.yukonga.miuix.kmp.basic.ListPopupColumn {
                    items.forEachIndexed { index, item ->
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = index !in disabledIndices) {
                                expanded.value = false
                                onSelectedIndexChange(index)
                            }.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(item, modifier = Modifier.weight(1f), color =
                                if (index in disabledIndices) MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                else MiuixTheme.colorScheme.onSurface)
                            if (selectedIndex == index) {
                                CheckIcon(
                                    modifier = Modifier.size(18.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        })
    } else top.yukonga.miuix.kmp.extra.SuperDropdown(items = items, selectedIndex = selectedIndex,
        title = title, summary = summary, onSelectedIndexChange = onSelectedIndexChange)
}

@Composable
fun SuperDialog(show: MutableState<Boolean>, title: String, summary: String? = null,
                backgroundColor: Color = MiuixTheme.colorScheme.surface,
                onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    if (material) {
        if (show.value) androidx.compose.material3.BasicAlertDialog(onDismissRequest = onDismissRequest) {
            androidx.compose.material3.Surface(shape = MaterialTheme.shapes.extraLarge, color = backgroundColor) {
                Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    androidx.compose.material3.Text(title, style = MaterialTheme.typography.headlineSmall)
                    summary?.let { androidx.compose.material3.Text(it, style = MaterialTheme.typography.bodyMedium) }
                    content()
                }
            }
        }
    } else top.yukonga.miuix.kmp.extra.SuperDialog(show = show, title = title, summary = summary,
        backgroundColor = backgroundColor, onDismissRequest = onDismissRequest, content = content)
}

@Composable
fun SuperBottomSheet(show: MutableState<Boolean>, title: String,
                     backgroundColor: Color = MiuixTheme.colorScheme.surface,
                     onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    if (material) {
        if (show.value) androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismissRequest,
            containerColor = backgroundColor, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                androidx.compose.material3.Text(title, style = MaterialTheme.typography.headlineSmall)
                content()
                Spacer(Modifier.height(24.dp))
            }
        }
    } else top.yukonga.miuix.kmp.extra.SuperBottomSheet(show = show, title = title,
        backgroundColor = backgroundColor, onDismissRequest = onDismissRequest, content = content)
}
