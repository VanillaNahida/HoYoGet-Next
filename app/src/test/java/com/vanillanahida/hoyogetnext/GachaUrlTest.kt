package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.core.GameRole
import com.vanillanahida.hoyogetnext.net.GachaUrl
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GachaUrlTest {

    private fun role(biz: String) = GameRole(
        gameBiz = biz,
        uid = "100000001",
        nickname = "旅行者",
        gameType = "原神",
        level = "60",
        region = if (biz == "nap_cn") "prod_gf_cn" else "cn_gf01",
        regionName = "天空岛",
    )

    @Test
    fun encodesAuthKey() {
        org.junit.Assert.assertEquals("a%2Bb%2Fc%3D", GachaUrl.encodeAuthKey("a+b/c="))
        assertTrue(!GachaUrl.encodeAuthKey("a+b").contains("+"))
    }

    @Test
    fun buildsGenshinUrl() {
        val url = GachaUrl.build(role("hk4e_cn"), "a+b")
        assertTrue(url!!.startsWith("https://public-operation-hk4e.mihoyo.com/gacha_info/api/getGachaLog"))
        assertTrue(url.contains("region=cn_gf01"))
        assertTrue(url.contains("authkey=a%2Bb"))
        assertTrue(url.contains("game_biz=hk4e_cn"))
    }

    @Test
    fun buildsZzzUrl() {
        val url = GachaUrl.build(role("nap_cn"), "k")
        assertTrue(url!!.startsWith("https://public-operation-nap.mihoyo.com/common/gacha_record/api/getGachaLog"))
        assertTrue(url.contains("region=prod_gf_cn"))
        assertTrue(url.contains("real_gacha_type=2"))
    }

    @Test
    fun rejectsUnsupportedGame() {
        assertNull(GachaUrl.build(role("hkrpg_cn"), "k"))
        assertNull(GachaUrl.build(role("hk4e_global"), "k"))
    }
}