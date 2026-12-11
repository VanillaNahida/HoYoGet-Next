package com.vanillanahida.hoyogetnext.ui.components.style

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vanillanahida.hoyogetnext.ui.theme.InterfaceStyle
import com.vanillanahida.hoyogetnext.ui.theme.LocalInterfaceStyle
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A stable upper anchor for forms. IME changes constrain scrolling instead of recentering. */
@Composable
fun LoginInputDialog(
    show: MutableState<Boolean>,
    title: String,
    summary: String,
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!show.value) return
    val material = LocalInterfaceStyle.current == InterfaceStyle.Material3
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val systemBars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        val ime = WindowInsets.ime
        Layout(
            modifier = Modifier.fillMaxSize().pointerInput(onDismissRequest) {
                detectTapGestures { onDismissRequest() }
            },
            content = {
                Surface(
                    modifier = Modifier.pointerInput(Unit) { detectTapGestures { /* Inside the dialog. */ } },
                    shape = if (material) MaterialTheme.shapes.extraLarge else RoundedCornerShape(32.dp),
                    color = backgroundColor,
                    contentColor = MiuixTheme.colorScheme.onSurface,
                ) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(title, style = MiuixTheme.textStyles.title3)
                        Text(summary, style = MiuixTheme.textStyles.footnote1)
                        content()
                    }
                }
            },
        ) { measurables, constraints ->
            // Read animated insets in measurement, not composition. Do not add a second spring
            // animation or imePadding: either would make the form chase the keyboard twice.
            val edge = 16.dp.roundToPx()
            val safeTop = systemBars.getTop(this) + edge
            val safeBottom = systemBars.getBottom(this) + edge
            val bounds = loginDialogBounds(
                height = constraints.maxHeight,
                safeTop = safeTop,
                safeBottom = safeBottom,
                imeBottom = ime.getBottom(this).let { if (it > 0) it + edge else 0 },
                preferredOffset = 64.dp.roundToPx(),
                maxLift = 32.dp.roundToPx(),
            )
            val sideInsets = systemBars.getLeft(this, layoutDirection) + systemBars.getRight(this, layoutDirection)
            val width = minOf(
                (if (material) 360.dp else 420.dp).roundToPx(),
                (constraints.maxWidth - sideInsets - 48.dp.roundToPx()).coerceAtLeast(0),
            )
            val panel = measurables.single().measure(Constraints(
                minWidth = width, maxWidth = width, maxHeight = bounds.maxHeight,
            ))
            layout(constraints.maxWidth, constraints.maxHeight) {
                val left = systemBars.getLeft(this@Layout, layoutDirection)
                panel.place(left + (constraints.maxWidth - sideInsets - panel.width) / 2, bounds.topFor(panel.height))
            }
        }
    }
}

internal data class LoginDialogBounds(val anchor: Int, val minimumTop: Int, val bottom: Int) {
    val maxHeight: Int get() = (bottom - minimumTop).coerceAtLeast(0)
    fun topFor(contentHeight: Int): Int = (bottom - contentHeight).coerceIn(minimumTop, anchor)
}

internal fun loginDialogBounds(
    height: Int, safeTop: Int, safeBottom: Int, imeBottom: Int, preferredOffset: Int, maxLift: Int,
): LoginDialogBounds {
    val top = safeTop.coerceIn(0, height)
    val usableHeight = (height - top - safeBottom).coerceAtLeast(0)
    // This anchor never depends on keyboard height or the measured form height.
    val anchor = top + minOf(preferredOffset, usableHeight / 4)
    val minimumTop = maxOf(top, anchor - maxLift)
    val bottom = (height - maxOf(safeBottom, imeBottom)).coerceAtLeast(minimumTop)
    return LoginDialogBounds(anchor, minimumTop, bottom)
}
