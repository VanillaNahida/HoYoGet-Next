package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.core.PrefKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultSettingsTest {
    @Test
    fun `initial defaults match the spec`() {
        assertEquals("界面风格默认 MD3", 1, PrefKeys.interfaceStyle.default)
        assertEquals("外观默认跟随背景图片", 3, PrefKeys.theme.default)
        assertEquals("主题色默认蔚蓝", 0xFF1289F9L, PrefKeys.accentColor.default)
        assertEquals("卡片透明度默认 0.5", 0.5f, PrefKeys.cardAlphaNormal.default, 0f)
        assertEquals("背景图卡片透明度默认 0.5", 0.5f, PrefKeys.cardAlphaBgimg.default, 0f)
        assertEquals("图片源默认内置随机壁纸", 0, PrefKeys.imageSource.default)
    }
}
