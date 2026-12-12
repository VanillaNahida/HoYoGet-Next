package com.vanillanahida.hoyogetnext.ui.legal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class TermsMarkdownTest {

    @Test
    fun parsesHeadingsAndAnchors() {
        val doc = MarkdownParser.parse(
            """
            # 用户协议与隐私政策

            ## 1. 协议主体与适用范围

            正文内容
            """.trimIndent(),
        )
        val headings = doc.blocks.filterIsInstance<MdBlock.Heading>()
        assertEquals(2, headings.size)
        assertEquals("用户协议与隐私政策", headings[0].spans.joinToString("") { it.text })
        assertEquals("1", headings[1].number)
        assertEquals("协议主体与适用范围", headings[1].spans.joinToString("") { it.text })
        assertEquals(0, doc.anchors["用户协议与隐私政策"])
        assertEquals(1, doc.anchors["1协议主体与适用范围"])
    }

    @Test
    fun parsesListWithAnchorLink() {
        val doc = MarkdownParser.parse(
            """
            ## 目录

            - [第一部分：用户协议](#第一部分用户协议)
            - [第二部分：隐私政策](#第二部分隐私政策)

            # 第一部分：用户协议

            # 第二部分：隐私政策
            """.trimIndent(),
        )
        val list = doc.blocks.filterIsInstance<MdBlock.ListBlock>().single()
        assertEquals(2, list.items.size)
        val link = list.items[0].spans.first { it.style.link != null }
        assertEquals("#第一部分用户协议", link.style.link)
        assertEquals("第一部分用户协议", MarkdownParser.normalizeAnchor(link.style.link!!))
        assertTrue(doc.anchors.containsKey("第一部分用户协议"))
    }

    @Test
    fun parsesGfmTable() {
        val doc = MarkdownParser.parse(
            """
            | 数据类别 | 具体内容 | 用途 |
            | --- | --- | --- |
            | 账号凭证 | stoken | 维持登录状态 |
            """.trimIndent(),
        )
        val table = doc.blocks.filterIsInstance<MdBlock.Table>().single()
        assertEquals(3, table.header.size)
        assertEquals("数据类别", table.header[0].spans.joinToString("") { it.text })
        assertEquals(1, table.rows.size)
        assertEquals("stoken", table.rows[0][1].spans.joinToString("") { it.text })
    }

    @Test
    fun parsesBoldAndExternalLink() {
        val doc = MarkdownParser.parse("**加粗** 和 [链接](https://example.com)")
        val paragraph = doc.blocks.filterIsInstance<MdBlock.Paragraph>().single()
        assertTrue(paragraph.spans.any { it.style.bold && it.text == "加粗" })
        val link = paragraph.spans.firstOrNull { it.style.link != null }
        assertNotNull(link)
        assertEquals("https://example.com", link!!.style.link)
        assertEquals("链接", link.text)
    }

    @Test
    fun autolinksBareUrlsAndEmails() {
        val doc = MarkdownParser.parse("访问 https://example.com 或发送邮件到 hi@example.com")
        val paragraph = doc.blocks.filterIsInstance<MdBlock.Paragraph>().single()
        val links = paragraph.spans.filter { it.style.link != null }
        assertTrue(links.any { it.style.link == "https://example.com" })
        assertTrue(links.any { it.style.link == "mailto:hi@example.com" })
    }

    @Test
    fun parsesRepositoryAgreement() {
        val source = listOf(
            File("TERMS_AND_PRIVACY.md"),
            File("../TERMS_AND_PRIVACY.md"),
            File("../../TERMS_AND_PRIVACY.md"),
        ).firstOrNull { it.isFile }
        assumeTrue("repository agreement not available from test working directory", source != null)
        val doc = MarkdownParser.parse(source!!.readText())

        assertTrue(doc.blocks.isNotEmpty())
        assertTrue(doc.blocks.any { it is MdBlock.Table })
        assertTrue(doc.blocks.filterIsInstance<MdBlock.Heading>().size >= 10)
        listOf(
            "第一部分用户协议",
            "第二部分隐私政策",
            "第三部分同意与生效",
            "附录版本变更记录",
        ).forEach { anchor ->
            assertTrue("missing anchor: $anchor", doc.anchors.containsKey(anchor))
        }
        val tocLink = doc.blocks
            .filterIsInstance<MdBlock.ListBlock>()
            .flatMap { it.items }
            .flatMap { it.spans }
            .any { it.style.link == "#第一部分用户协议" }
        assertTrue(tocLink)
    }

    @Test
    fun keepsBlockquoteLineBreaks() {
        val doc = MarkdownParser.parse(
            """
            > **文档状态：** 维护中
            > **适用版本：** 1.0.0
            """.trimIndent(),
        )
        val quote = doc.blocks.filterIsInstance<MdBlock.Quote>().single()
        val text = quote.spans.joinToString("") { it.text }
        assertTrue(text.contains("文档状态"))
        assertTrue(text.contains('\n'))
    }
}
