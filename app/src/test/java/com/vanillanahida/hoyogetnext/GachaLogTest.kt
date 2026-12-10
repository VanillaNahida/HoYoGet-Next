package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.core.GachaLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 原版 nx.java 正则的等价性测试（用真实 logcat 形态的行）。 */
class GachaLogTest {

    private val genshinLine =
        "12-10 21:43:01.123  4211  4250 I WebView : https://webstatic.mihoyo.com/hk4e/event/e20190909gacha/index.html?authkey_ver=1&sign_type=2&auth_appid=webview_gacha&authkey=abc%2Bdef%3D&game_biz=hk4e_cn"

    private val zzzLine =
        "12-10 21:43:02.456  4211  4250 I WebView : https://aki-gm-resources-oversea.aki-game.net/gacha_record/index.html?authkey=xyz&lang=zh-cn"

    private val hsrLine =
        "12-10 21:43:03.456  4211  4250 I WebView : https://public-operation-hkrpg.mihoyo.com/common/gacha_record/api/getGachaLog?authkey=k&sign_type=2"

    @Test
    fun extractsGenshinLink() {
        val url = GachaLog.extract(genshinLine)
        assertEquals(true, url?.startsWith("https://webstatic.mihoyo.com/hk4e/event/e20190909gacha/index.html"))
        assertEquals(true, url?.contains("authkey="))
    }

    @Test
    fun extractsZzzLink() {
        assertEquals(true, GachaLog.extract(zzzLine)?.contains("aki-game.net"))
    }

    @Test
    fun extractsHsrLink() {
        assertEquals(true, GachaLog.extract(hsrLine)?.contains("public-operation-hkrpg"))
    }

    @Test
    fun ignoresUnrelatedLines() {
        assertNull(GachaLog.extract("I ActivityManager: Start proc 1234:com.vanillanahida.hoyogetnext"))
        assertNull(GachaLog.extract("https://www.wyylkjs.com/HoYoGet/"))
        // 有 gacha 但没有 authkey
        assertNull(GachaLog.extract("https://webstatic.mihoyo.com/hk4e/event/gacha/index.html"))
    }

    @Test
    fun keepsLastMatch() {
        val text = listOf(genshinLine, "noise", zzzLine).joinToString("\n")
        assertEquals(true, GachaLog.extractLast(text)?.contains("aki-game"))
    }

    @Test
    fun hintsGameByHost() {
        assertEquals("原神", GachaLog.hintOf("https://webstatic.mihoyo.com/hk4e/..."))
        assertEquals("绝区零", GachaLog.hintOf("https://aki-gm-resources.aki-game.com/gacha"))
        assertEquals("崩铁", GachaLog.hintOf("https://public-operation-hkrpg.mihoyo.com/gacha"))
    }
}
