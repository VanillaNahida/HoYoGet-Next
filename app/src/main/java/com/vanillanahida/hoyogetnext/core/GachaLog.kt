package com.vanillanahida.hoyogetnext.core

import java.util.regex.Pattern

/**
 * 原版 nx.java 中的日志匹配正则（逐字保留）：
 * 只接受官方 webstatic / hk4e-api / api-takumi / public-operation-* 以及绝区零 aki-game 域名下、
 * 同时带有 gacha 与 authkey 的链接。
 */
object GachaLog {
    const val PATTERN: String =
        "(https://(?:(?:webstatic(?:-sea)?|hk4e-api(?:-os)?|api(?:-os)?-takumi|gs|public-operation-(?:hk4e|hkrpg|nap))\\.(?:mihoyo|hoyoverse)\\.com\\S*gacha\\S*authkey\\S*|aki-gm-resources(?:-oversea)?\\.aki-game(?:\\.com|\\.net)\\S*gacha\\S*))"

    private val regex: Pattern = Pattern.compile(PATTERN)

    /** 从一行 logcat 文本里提取链接；没有则返回 null。等价于原版 Pattern.matcher(line).find() + group(1)。 */
    fun extract(line: String): String? {
        val m = regex.matcher(line)
        return if (m.find()) m.group(1) else null
    }

    /** 一批日志里最后一条匹配（原版在流中不断覆盖，最终保留最后一条）。 */
    fun extractLast(text: String): String? {
        var last: String? = null
        text.lineSequence().forEach { line ->
            extract(line)?.let { last = it }
        }
        return last
    }

    /** 由链接判断属于哪个游戏（尽力而为，用于界面提示）。 */
    fun hintOf(url: String): String = when {
        url.contains("hk4e") || url.contains("hk4e-api") || url.contains("cn_gf01") -> "原神"
        url.contains("hkrpg") -> "崩铁"
        url.contains("nap") || url.contains("aki-game") -> "绝区零"
        else -> ""
    }
}
