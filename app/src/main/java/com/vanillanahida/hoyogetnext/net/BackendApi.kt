package com.vanillanahida.hoyogetnext.net

import com.vanillanahida.hoyogetnext.core.Announcement
import com.vanillanahida.hoyogetnext.core.JumpTarget
import com.vanillanahida.hoyogetnext.core.UpdateInfo
import com.vanillanahida.hoyogetnext.core.UpdateSource

/**
 * 原版依赖原作者的在线服务（公告/更新/教程/协议等）。
 * 复刻版不再访问该站点：所有在线内容统一改为本地占位页，
 * 需要展示的入口（关于、协议等）由应用内页面承担。
 */
object BackendApi {
    /** 本地占位页（assets/placeholder.html）。 */
    const val PLACEHOLDER_URL = "file:///android_asset/placeholder.html"
    const val PLACEHOLDER_TEXT = "这里暂时空空如也\n去其他地方看看吧"

    const val SHARE_TEXT = "HoYoGet Next，一个快捷获取米家游戏抽卡分析链接的工具！"
    const val GITHUB_REPO = "https://github.com/VanillaNahida/HoYoGet-Next"
    const val GITHUB_ISSUES = "https://github.com/VanillaNahida/HoYoGet-Next/issues"
    const val MAINTAINER_URL = "https://github.com/VanillaNahida"
    const val BILIBILI_SPACE = "https://space.bilibili.com/1347891621"

    /** 使用文档与疑难解答（维护者站点）。 */
    const val DOCS_URL = "https://www.xcnahida.cn/hoyoget-next-docs"
    const val TROUBLESHOOT_URL = "https://www.xcnahida.cn/hoyoget-next-faq"

    /** 公告文件放在仓库里，按「源地址」设置从 CNB / GitHub 的 raw 地址读取。 */
    const val ANNOUNCEMENT_PATH = "announcements/main.md"
    private const val CNB_RAW_BASE = "https://cnb.cool/VanillaNahida/HoYoGet-Next/-/git/raw/main/"
    private const val GITHUB_RAW_BASE = "https://raw.githubusercontent.com/VanillaNahida/HoYoGet-Next/main/"

    /** 读取公告：先读首选源，失败再回退到另一个源；两边都失败返回 null。 */
    suspend fun fetchAnnouncement(source: UpdateSource): String? {
        val preferred = if (source == UpdateSource.GITHUB) GITHUB_RAW_BASE else CNB_RAW_BASE
        val fallback = if (source == UpdateSource.GITHUB) CNB_RAW_BASE else GITHUB_RAW_BASE
        for (base in listOf(preferred, fallback)) {
            val text = runCatching { Http.getText(base + ANNOUNCEMENT_PATH) }.getOrNull()
            if (!text.isNullOrBlank()) return text.trim()
        }
        return null
    }

    /** 公告内容哈希，用来和本地缓存的哈希比较。 */
    fun hashOf(text: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** QQ 群：名称 + 加入链接。 */
    data class QqGroup(val name: String, val url: String)

    val QQ_GROUPS = listOf(
        QqGroup("三群（195260107）", "https://qm.qq.com/q/sUmbgXcUTY"),
        QqGroup("四群（1074471035）", "https://qm.qq.com/q/eGYIxyLRtu"),
        QqGroup("五群（1064345563）", "https://qm.qq.com/q/z4x6TFpR4c"),
    )

    // 兼容旧调用点：其余入口仍指向本地占位页
    const val HOME_URL = PLACEHOLDER_URL
    const val DONATE_URL = PLACEHOLDER_URL
    const val FEEDBACK_URL = PLACEHOLDER_URL
    const val PRIVACY_URL = PLACEHOLDER_URL
    const val AGREEMENT_URL = PLACEHOLDER_URL
    const val UPDATE_CHECK_URL = PLACEHOLDER_URL
    const val UPDATE_AUTO_URL = PLACEHOLDER_URL
    const val SHIZUKU_DOWNLOAD = PLACEHOLDER_URL
    const val SHIZUKU_UPDATE = PLACEHOLDER_URL
    const val WXAPP_CONFIG = PLACEHOLDER_URL
    const val UI_LAYOUT = PLACEHOLDER_URL

    /** 公告：不再有在线来源。 */
    suspend fun announcements(appVer: Int, randomId: String, shizukuVer: Int): List<Announcement> = emptyList()

    /** 更新检查：不再有在线来源。 */
    suspend fun checkUpdate(currentCode: Int): UpdateInfo? = null

    /** 微信小程序配置：不再有在线来源。 */
    suspend fun wxAppConfig(): List<JumpTarget> = emptyList()
}