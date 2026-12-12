package com.vanillanahida.hoyogetnext.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MARKDOWN_LINK_TAG = "markdown-link"

/** 点击 Markdown 链接时由宿主决定打开方式（外部链接走系统默认浏览器）。 */
val LocalMarkdownLinkHandler = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
fun MarkdownBlockView(block: MdBlock) {
    when (block) {
        is MdBlock.Heading -> HeadingBlock(block)
        is MdBlock.Paragraph -> MarkdownInlineText(
            spans = block.spans,
            style = bodyStyle(),
            modifier = Modifier.fillMaxWidth(),
        )
        is MdBlock.Quote -> QuoteBlock(block.spans)
        is MdBlock.ListBlock -> ListBlockView(block)
        is MdBlock.CodeBlock -> CodeBlockView(block)
        is MdBlock.Table -> TableView(block)
        MdBlock.Rule -> Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .height(1.dp)
                .background(MiuixTheme.colorScheme.dividerLine),
        )
    }
}

@Composable
private fun bodyStyle(): TextStyle =
    MiuixTheme.textStyles.body1.copy(lineHeight = 1.65.em)

@Composable
private fun HeadingBlock(block: MdBlock.Heading) {
    when {
        block.level <= 1 -> Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, bottom = 2.dp),
        ) {
            MarkdownInlineText(
                spans = block.spans,
                style = MiuixTheme.textStyles.title3.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 1.35.em,
                ),
            )
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .width(36.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MiuixTheme.colorScheme.primary),
            )
        }

        block.level == 2 -> Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (block.number != null) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    top.yukonga.miuix.kmp.basic.Text(
                        text = block.number,
                        style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Bold),
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(10.dp))
            }
            MarkdownInlineText(
                spans = block.spans,
                style = MiuixTheme.textStyles.title4.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 1.3.em,
                ),
            )
        }

        else -> MarkdownInlineText(
            spans = block.spans,
            style = bodyStyle().copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )
    }
}

@Composable
private fun QuoteBlock(spans: List<MdSpan>) {
    val lineColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.45f)
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(color = lineColor, size = Size(3.dp.toPx(), size.height))
            },
    ) {
        Spacer(Modifier.width(3.dp))
        MarkdownInlineText(
            spans = spans,
            style = bodyStyle().copy(lineHeight = 1.55.em),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun ListBlockView(block: MdBlock.ListBlock) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        block.items.forEach { item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = (item.depth * 18).dp),
                verticalAlignment = Alignment.Top,
            ) {
                top.yukonga.miuix.kmp.basic.Text(
                    text = item.marker,
                    style = bodyStyle(),
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.width(24.dp),
                )
                MarkdownInlineText(
                    spans = item.spans,
                    style = bodyStyle(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CodeBlockView(block: MdBlock.CodeBlock) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .horizontalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        BasicText(
            text = block.text,
            style = MiuixTheme.textStyles.footnote1.copy(
                fontFamily = FontFamily.Monospace,
                color = MiuixTheme.colorScheme.onSurface,
            ),
        )
    }
}

@Composable
private fun TableView(block: MdBlock.Table) {
    val columns = maxOf(block.header.size, block.rows.maxOfOrNull { it.size } ?: 0)
    if (columns == 0) return
    val widths = List(columns) { column ->
        val longest = (listOf(block.header.getOrNull(column)) + block.rows.map { it.getOrNull(column) })
            .filterNotNull()
            .maxOfOrNull { cell -> cell.spans.sumOf { it.text.length } }
            ?: 1
        longest.coerceIn(4, 24).toFloat()
    }
    val shape = RoundedCornerShape(14.dp)
    val border = MiuixTheme.colorScheme.dividerLine
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, border, shape),
    ) {
        TableRowView(block.header, widths, columns, header = true)
        block.rows.forEach { row ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(border),
            )
            TableRowView(row, widths, columns, header = false)
        }
    }
}

@Composable
private fun TableRowView(
    cells: List<MdCell>,
    widths: List<Float>,
    columns: Int,
    header: Boolean,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (header) MiuixTheme.colorScheme.surfaceContainerHigh else Color.Transparent),
        verticalAlignment = Alignment.Top,
    ) {
        for (column in 0 until columns) {
            val cell = cells.getOrNull(column)
            val textAlign = when (cell?.alignment ?: MdAlignment.Start) {
                MdAlignment.Start -> TextAlign.Start
                MdAlignment.Center -> TextAlign.Center
                MdAlignment.End -> TextAlign.End
            }
            Box(
                Modifier
                    .weight(widths[column])
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                if (cell != null) {
                    MarkdownInlineText(
                        spans = cell.spans,
                        style = MiuixTheme.textStyles.footnote1.copy(
                            fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
                            lineHeight = 1.4.em,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = textAlign,
                    )
                }
            }
        }
    }
}

@Composable
fun MarkdownInlineText(
    spans: List<MdSpan>,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.onSurface,
    textAlign: TextAlign = TextAlign.Start,
) {
    val linkColor = MiuixTheme.colorScheme.primary
    val codeBackground = MiuixTheme.colorScheme.surfaceContainerHigh
    val annotated = remember(spans, color, linkColor, codeBackground) {
        buildMarkdownText(spans, color, linkColor, codeBackground)
    }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val onLink = LocalMarkdownLinkHandler.current
    val currentOnLink by rememberUpdatedState(onLink)

    BasicText(
        text = annotated,
        modifier = modifier.pointerInput(annotated) {
            detectTapGestures { position ->
                val layout = layoutResult ?: return@detectTapGestures
                val offset = layout.getOffsetForPosition(position)
                annotated.getStringAnnotations(MARKDOWN_LINK_TAG, offset, offset)
                    .firstOrNull()
                    ?.let { annotation -> currentOnLink(annotation.item) }
            }
        },
        style = style.copy(color = color, textAlign = textAlign),
        onTextLayout = { layoutResult = it },
    )
}

private fun buildMarkdownText(
    spans: List<MdSpan>,
    textColor: Color,
    linkColor: Color,
    codeBackground: Color,
): AnnotatedString {
    val builder = AnnotatedString.Builder()
    spans.forEach { span ->
        val start = builder.length
        builder.append(span.text)
        val end = builder.length
        if (start == end) return@forEach
        val style = span.style
        builder.addStyle(
            SpanStyle(
                color = if (style.link != null) linkColor else textColor,
                background = if (style.code) codeBackground else Color.Unspecified,
                fontFamily = if (style.code) FontFamily.Monospace else null,
                fontWeight = if (style.bold) FontWeight.SemiBold else null,
                fontStyle = if (style.italic) FontStyle.Italic else null,
                textDecoration = if (style.link != null) TextDecoration.Underline else null,
            ),
            start,
            end,
        )
        style.link?.let { destination ->
            builder.addStringAnnotation(MARKDOWN_LINK_TAG, destination, start, end)
        }
    }
    return builder.toAnnotatedString()
}
