package com.vanillanahida.hoyogetnext.net

import com.vanillanahida.hoyogetnext.core.GameRole
import com.vanillanahida.hoyogetnext.core.PrefKeys
import com.vanillanahida.hoyogetnext.core.Prefs
import org.json.JSONObject

/**
 * 角色列表与 genAuthKey。逐字还原自原版 e91.c() / e91.a()。
 */
class TakumiApi(private val prefs: Prefs) {

    class AuthKeyResult(val authkey: String, val host: String)

    /** GET getUserGameRolesByStoken：只保留 hk4e_cn / nap_cn（与原版过滤条件一致）。 */
    suspend fun roles(stoken: String, mid: String): List<GameRole> {
        val headers = mutableMapOf(
            "x-rpc-client_type" to "2",
            "x-rpc-verify_key" to "bll8iq97cem8",
            "User-Agent" to Http.UA,
            "x-rpc-app_version" to Http.APP_VERSION,
            "DS" to Ds.sign(2),
            "Cookie" to "stoken=$stoken;mid=$mid;",
        )
        val root = Http.getJson(
            "https://api-takumi.miyoushe.com/binding/api/getUserGameRolesByStoken",
            headers,
        )
        if (root.optInt("retcode") != 0) throw Http.HttpException(root.optInt("retcode"), root.optString("message"))
        val list = root.getJSONObject("data").getJSONArray("list")
        val out = mutableListOf<GameRole>()
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            val biz = o.getString("game_biz")
            if (biz != "hk4e_cn" && biz != "nap_cn") continue
            out += GameRole(
                gameBiz = biz,
                uid = o.getString("game_uid"),
                nickname = o.getString("nickname"),
                gameType = if (biz == "hk4e_cn") "原神" else "绝区零",
                level = o.optInt("level", 0).toString(),
                region = o.getString("region"),
                regionName = o.optString("region_name", ""),
            )
        }
        return out
    }

    /** POST genAuthKey。 */
    suspend fun genAuthKey(mid: String, stoken: String, role: GameRole): String {
        val body = JSONObject()
            .put("auth_appid", "webview_gacha")
            .put("game_biz", role.gameBiz)
            .put("game_uid", role.uid)
            .put("region", role.region)
        val headers = mutableMapOf(
            "User-Agent" to Http.UA,
            "Cookie" to "mid=$mid; stoken=$stoken",
            "DS" to Ds.sign(5),
            "x-rpc-app_version" to Http.APP_VERSION,
            "x-rpc-client_type" to "5",
        )
        val root = Http.postJson(
            "https://api-takumi.mihoyo.com/binding/api/genAuthKey",
            body,
            headers,
        )
        if (root.optInt("retcode") != 0) throw Http.HttpException(root.optInt("retcode"), root.optString("message"))
        return root.getJSONObject("data").getString("authkey")
    }
}
