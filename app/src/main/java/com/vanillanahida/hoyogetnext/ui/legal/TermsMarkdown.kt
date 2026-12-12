package com.vanillanahida.hoyogetnext.ui.legal

import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

/** 一段文本的行内样式。link 为空表示不是链接。 */
data class MdStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val link: String? = null,
)

data class MdSpan(val text: String, val style: MdStyle = MdStyle())

data class MdCell(val spans: List<MdSpan>, val alignment: MdAlignment = MdAlignment.Start)

data class MdListItem(val depth: Int, val marker: String, val spans: List<MdSpan>)

enum class MdAlignment { Start, Center, End }

/** 渲染层使用的、与 Compose 无关的 Markdown 块模型，方便单元测试。 */
sealed interface MdBlock {
    data class Heading(
        val level: Int,
        /** 二级标题开头的章节号（如 `1`、`4.5`）；没有则为空。 */
        val number: String?,
        val spans: List<MdSpan>,
        val anchor: String,
    ) : MdBlock
    data class Paragraph(val spans: List<MdSpan>) : MdBlock
    data class Quote(val spans: List<MdSpan>) : MdBlock
    data class ListBlock(val ordered: Boolean, val items: List<MdListItem>) : MdBlock
    data class CodeBlock(val text: String, val language: String?) : MdBlock
    data class Table(val header: List<MdCell>, val rows: List<List<MdCell>>) : MdBlock
    data object Rule : MdBlock
}

data class MarkdownDocument(
    val blocks: List<MdBlock>,
    /** 标题锚点（去掉标点、空格并转小写）到块下标的映射。 */
    val anchors: Map<String, Int>,
)

/**
 * 基于 commonmark-java 的 Markdown 解析器，输出与 Compose 无关的块模型。
 * 支持 CommonMark 与 GFM 表格；链接目标保留在 [MdSpan.style] 中，由界面决定打开方式。
 */
object MarkdownParser {

    private val parser: Parser = Parser.builder()
        .extensions(listOf(TablesExtension.create(), AutolinkExtension.create()))
        .build()

    fun parse(markdown: String): MarkdownDocument {
        val source = markdown
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val root = parser.parse(source)
        val blocks = mutableListOf<MdBlock>()

        var node = root.firstChild
        while (node != null) {
            when (node) {
                is Heading -> blocks += heading(node)
                is Paragraph -> {
                    val spans = trimSpans(inlineSpans(node))
                    if (spans.isNotEmpty()) blocks += MdBlock.Paragraph(spans)
                }
                is BlockQuote -> appendQuote(node, blocks)
                is BulletList -> appendList(node, ordered = false, start = 1, depth = 0, out = blocks)
                is OrderedList -> appendList(node, ordered = true, start = node.startNumber, depth = 0, out = blocks)
                is FencedCodeBlock -> blocks += MdBlock.CodeBlock(
                    text = node.literal.trimEnd(),
                    language = node.info?.trim()?.takeIf { it.isNotEmpty() },
                )
                is IndentedCodeBlock -> blocks += MdBlock.CodeBlock(node.literal.trimEnd(), null)
                is ThematicBreak -> blocks += MdBlock.Rule
                is TableBlock -> appendTable(node, blocks)
            }
            node = node.next
        }

        val anchors = mutableMapOf<String, Int>()
        blocks.forEachIndexed { index, block ->
            if (block is MdBlock.Heading && block.anchor.isNotEmpty()) {
                anchors.putIfAbsent(block.anchor, index)
            }
        }
        return MarkdownDocument(blocks, anchors)
    }

    /** 与目录里的 `#第一部分用户协议` 这类锚点保持同样的归一化规则。 */
    fun normalizeAnchor(raw: String): String =
        raw.substringAfter('#', raw).lowercase().filter { it.isLetterOrDigit() }

    private fun anchorOf(spans: List<MdSpan>): String =
        spans.joinToString(separator = "") { it.text }
            .lowercase()
            .filter { it.isLetterOrDigit() }

    private val headingNumber = Regex("""^(\d+(?:\.\d+)*)[.、]?\s*(.+)$""")

    private fun heading(node: Heading): MdBlock.Heading {
        val spans = trimSpans(inlineSpans(node))
        val text = spans.joinToString(separator = "") { it.text }
        // 二级标题通常写作「1. 协议主体」，取出章节号后用圆形徽标展示。
        val match = if (node.level == 2) headingNumber.matchEntire(text) else null
        if (match != null) {
            val titleStart = match.groups[2]?.range?.first
            if (titleStart != null) {
                return MdBlock.Heading(
                    level = node.level,
                    number = match.groupValues[1],
                    spans = trimSpans(dropPrefix(spans, titleStart)),
                    anchor = anchorOf(spans),
                )
            }
        }
        return MdBlock.Heading(node.level, null, spans, anchorOf(spans))
    }

    private fun dropPrefix(spans: List<MdSpan>, count: Int): List<MdSpan> {
        if (count <= 0) return spans
        var remaining = count
        val out = mutableListOf<MdSpan>()
        spans.forEach { span ->
            if (remaining <= 0) {
                out += span
            } else if (span.text.length <= remaining) {
                remaining -= span.text.length
            } else {
                out += span.copy(text = span.text.substring(remaining))
                remaining = 0
            }
        }
        return out
    }

    private fun appendQuote(quote: BlockQuote, out: MutableList<MdBlock>) {
        var child = quote.firstChild
        while (child != null) {
            val spans = when (child) {
                is Paragraph, is Heading -> inlineSpans(child)
                is BulletList, is OrderedList -> {
                    val items = mutableListOf<MdListItem>()
                    if (child is BulletList) {
                        appendListItems(child, ordered = false, start = 1, depth = 0, out = items)
                    } else if (child is OrderedList) {
                        appendListItems(child, ordered = true, start = child.startNumber, depth = 0, out = items)
                    }
                    val joined = mutableListOf<MdSpan>()
                    items.forEachIndexed { index, item ->
                        if (index > 0) addSpan(joined, "\n", MdStyle())
                        addSpan(joined, item.marker + " ", MdStyle())
                        item.spans.forEach { span -> addSpan(joined, span.text, span.style) }
                    }
                    joined
                }
                else -> inlineSpans(child)
            }
            val trimmed = trimSpans(spans)
            if (trimmed.isNotEmpty()) out += MdBlock.Quote(trimmed)
            child = child.next
        }
    }

    private fun appendList(
        list: Node,
        ordered: Boolean,
        start: Int,
        depth: Int,
        out: MutableList<MdBlock>,
    ) {
        val items = mutableListOf<MdListItem>()
        appendListItems(list, ordered, start, depth, items)
        if (items.isNotEmpty()) out += MdBlock.ListBlock(ordered, items)
    }

    private fun appendListItems(
        list: Node,
        ordered: Boolean,
        start: Int,
        depth: Int,
        out: MutableList<MdListItem>,
    ) {
        var item = list.firstChild
        var number = start
        while (item != null) {
            if (item is ListItem) {
                val spans = mutableListOf<MdSpan>()
                var nested: Node? = null
                var child = item.firstChild
                while (child != null) {
                    when (child) {
                        is Paragraph -> {
                            if (spans.isNotEmpty()) addSpan(spans, "\n", MdStyle())
                            appendInline(child, MdStyle(), spans)
                        }
                        is FencedCodeBlock -> {
                            if (spans.isNotEmpty()) addSpan(spans, "\n", MdStyle())
                            addSpan(spans, child.literal.trimEnd(), MdStyle(code = true))
                        }
                        is BulletList, is OrderedList -> nested = child
                        else -> appendInline(child, MdStyle(), spans)
                    }
                    child = child.next
                }
                val marker = if (ordered) "$number." else bulletFor(depth)
                val trimmed = trimSpans(spans)
                out += MdListItem(depth, marker, trimmed)
                number++
                when (val nestedNode = nested) {
                    is BulletList -> appendListItems(nestedNode, false, 1, depth + 1, out)
                    is OrderedList -> appendListItems(nestedNode, true, nestedNode.startNumber, depth + 1, out)
                }
            }
            item = item.next
        }
    }

    private fun bulletFor(depth: Int): String =
        when (depth % 3) {
            1 -> "◦"
            2 -> "▪"
            else -> "•"
        }

    private fun appendTable(table: TableBlock, out: MutableList<MdBlock>) {
        var header: List<MdCell>? = null
        val rows = mutableListOf<List<MdCell>>()
        var section = table.firstChild
        while (section != null) {
            val isHead = section is TableHead
            var row = section.firstChild
            while (row != null) {
                if (row is TableRow) {
                    val cells = mutableListOf<MdCell>()
                    var cell = row.firstChild
                    while (cell != null) {
                        if (cell is TableCell) {
                            cells += MdCell(
                                breakableSpans(trimSpans(cellSpans(cell))),
                                alignmentOf(cell.alignment),
                            )
                        }
                        cell = cell.next
                    }
                    if (isHead && header == null) header = cells else rows += cells
                }
                row = row.next
            }
            section = section.next
        }
        val headerCells = header.orEmpty()
        if (headerCells.isNotEmpty() || rows.isNotEmpty()) {
            out += MdBlock.Table(headerCells, rows)
        }
    }

    private fun cellSpans(cell: TableCell): List<MdSpan> {
        val spans = mutableListOf<MdSpan>()
        var child = cell.firstChild
        while (child != null) {
            if (child is Paragraph) {
                if (spans.isNotEmpty()) addSpan(spans, "\n", MdStyle())
                appendInline(child, MdStyle(), spans)
            } else {
                // GFM 表格单元格里的行内节点直接挂在 TableCell 下，没有 Paragraph 包一层。
                appendInlineNode(child, MdStyle(), spans)
            }
            child = child.next
        }
        return spans
    }

    /** 给表格里的长标识符补充零宽断点，避免窄列溢出。 */
    private fun breakableSpans(spans: List<MdSpan>): List<MdSpan> =
        spans.map { span ->
            span.copy(text = span.text.replace(Regex("([_/.-])"), "$1\u200B"))
        }

    private fun alignmentOf(alignment: TableCell.Alignment?): MdAlignment =
        when (alignment) {
            TableCell.Alignment.CENTER -> MdAlignment.Center
            TableCell.Alignment.RIGHT -> MdAlignment.End
            else -> MdAlignment.Start
        }

    fun inlineSpans(parent: Node): List<MdSpan> {
        val spans = mutableListOf<MdSpan>()
        appendInline(parent, MdStyle(), spans)
        return spans
    }

    private fun appendInline(parent: Node, style: MdStyle, out: MutableList<MdSpan>) {
        var node = parent.firstChild
        while (node != null) {
            appendInlineNode(node, style, out)
            node = node.next
        }
    }

    private fun appendInlineNode(node: Node, style: MdStyle, out: MutableList<MdSpan>) {
        when (node) {
            is Text -> addSpan(out, node.literal, style)
            is Code -> addSpan(out, node.literal, style.copy(code = true))
            is Emphasis -> appendInline(node, style.copy(italic = true), out)
            is StrongEmphasis -> appendInline(node, style.copy(bold = true), out)
            is Link -> appendInline(node, style.copy(link = node.destination), out)
            is Image -> {
                addSpan(out, "[", style)
                appendInline(node, style, out)
                addSpan(out, "]", style)
            }
            is SoftLineBreak -> addSpan(out, "\n", style)
            is HardLineBreak -> addSpan(out, "\n", style)
            is HtmlInline -> addSpan(out, node.literal, style)
            else -> appendInline(node, style, out)
        }
    }

    private fun addSpan(out: MutableList<MdSpan>, text: String, style: MdStyle) {
        if (text.isEmpty()) return
        val last = out.lastOrNull()
        if (last != null && last.style == style) {
            out[out.lastIndex] = last.copy(text = last.text + text)
        } else {
            out += MdSpan(text, style)
        }
    }

    private fun trimSpans(spans: List<MdSpan>): List<MdSpan> {
        if (spans.isEmpty()) return spans
        val trimmed = spans.toMutableList()
        while (trimmed.isNotEmpty() && trimmed.first().text.isBlank()) trimmed.removeAt(0)
        while (trimmed.isNotEmpty() && trimmed.last().text.isBlank()) trimmed.removeAt(trimmed.lastIndex)
        if (trimmed.isNotEmpty()) {
            val first = trimmed.first()
            trimmed[0] = first.copy(text = first.text.trimStart())
            val last = trimmed.last()
            trimmed[trimmed.lastIndex] = last.copy(text = last.text.trimEnd())
        }
        return trimmed
    }
}
