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

    /** 按「源地址」给出 raw 读取顺序：首选源在前，另一个兜底。 */
    private fun rawBases(source: UpdateSource): List<String> =
        if (source == UpdateSource.GITHUB) listOf(GITHUB_RAW_BASE, CNB_RAW_BASE)
        else listOf(CNB_RAW_BASE, GITHUB_RAW_BASE)

    /** 读取公告：先读首选源，失败再回退到另一个源；两边都失败返回 null。 */
    suspend fun fetchAnnouncement(source: UpdateSource): String? {
        for (base in rawBases(source)) {
            val text = runCatching { Http.getText(base + ANNOUNCEMENT_PATH) }.getOrNull()
            if (!text.isNullOrBlank()) return text.trim()
        }
        return null
    }

    /** 读取更新日志（默认仓库根目录的 CHANGELOG.md）；读取失败返回 null。 */
    private suspend fun fetchChangelog(path: String, source: UpdateSource): String? {
        for (base in rawBases(source)) {
            val text = runCatching { Http.getText(base + path) }.getOrNull()
            if (!text.isNullOrBlank()) return text.trim()
        }
        return null
    }

    private const val CNB_REPO_BASE = "https://cnb.cool/VanillaNahida/HoYoGet-Next"

    private fun otherSource(source: UpdateSource): UpdateSource =
        if (source == UpdateSource.GITHUB) UpdateSource.CNB else UpdateSource.GITHUB

    /** 读 releases/latest 的跳转地址，取出最新 Release 的 tag；没有 Release 时返回 null。 */
    private suspend fun fetchLatestTag(source: UpdateSource): String? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val url = if (source == UpdateSource.GITHUB) {
                    "$GITHUB_REPO/releases/latest"
                } else {
                    "$CNB_REPO_BASE/-/releases/latest"
                }
                val req = okhttp3.Request.Builder().url(url).get().build()
                Http.noRedirectClient.newCall(req).execute().use { resp ->
                    resp.header("Location").orEmpty()
                        .substringAfter("/releases/tag/", "")
                        .trim()
                        .takeIf { it.isNotBlank() }
                }
            }.getOrNull()
        }

    /** 读某个 Release 的资产（先首选源，再回退另一个源）。 */
    private suspend fun fetchReleaseAsset(source: UpdateSource, tag: String, name: String): String? {
        for (src in listOf(source, otherSource(source))) {
            val url = if (src == UpdateSource.GITHUB) {
                "$GITHUB_REPO/releases/download/$tag/$name"
            } else {
                "$CNB_REPO_BASE/-/releases/download/$tag/$name"
            }
            val text = runCatching { Http.getText(url) }.getOrNull()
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
    /** Shizuku 下载页（取不到直链时的回退）：发布 workflow 会把原版 Shizuku 的 APK 同步到 CNB 的 Release 里。 */
    const val SHIZUKU_DOWNLOAD = "https://cnb.cool/VanillaNahida/HoYoGet-Next/-/releases/latest"

    /** 最新 Release 的 tag（如 v1.0.0）；取不到返回 null。 */
    suspend fun latestReleaseTag(source: UpdateSource): String? = fetchLatestTag(source)

    /** Shizuku 安装包直链：workflow 同步时把它命名为固定的 [SHIZUKU_ASSET_NAME]。 */
    const val SHIZUKU_ASSET_NAME = "Shizuku.apk"
    fun shizukuApkUrl(tag: String): String = "$CNB_REPO_BASE/-/releases/download/$tag/$SHIZUKU_ASSET_NAME"
    const val SHIZUKU_UPDATE = PLACEHOLDER_URL
    const val WXAPP_CONFIG = PLACEHOLDER_URL
    const val UI_LAYOUT = PLACEHOLDER_URL

    /** 公告：不再有在线来源。 */
    suspend fun announcements(appVer: Int, randomId: String, shizukuVer: Int): List<Announcement> = emptyList()

    /**
     * 检查更新：最新 Release 的 tag 去掉前缀 v 就是云端版本号，比本地新才返回 [UpdateInfo]。
     * 下载地址按「源地址」直接指向该 Release 里的 APK 制品，更新内容取 Release 里的 CHANGELOG.md。
     */
    suspend fun checkUpdate(localVersionName: String, source: UpdateSource): UpdateInfo? {
        val tag = fetchLatestTag(source) ?: return null
        val remoteName = tag.removePrefix("v").trim()
        if (remoteName.isBlank()) return null
        if (compareVersions(remoteName, localVersionName) <= 0) return null
        val apk = "HoYoGet-Next-${remoteName}.apk"
        val download = when (source) {
            UpdateSource.GITHUB -> "${GITHUB_REPO}/releases/download/${tag}/${apk}"
            UpdateSource.CNB -> "${CNB_REPO_BASE}/-/releases/download/${tag}/${apk}"
        }
        val changelog = fetchReleaseAsset(source, tag, "CHANGELOG.md")
            ?: fetchChangelog("CHANGELOG.md", source)
            ?: ""
        return UpdateInfo(remoteName, tag, download, changelog)
    }

    /**
     * 版本号比较：返回值 > 0 表示 [a] 比 [b] 新。
     * 支持 1.0.0 / 1.0.1-BETA 这类写法；数字部分相同时，不带后缀的正式版更新。
     */
    fun compareVersions(a: String, b: String): Int {
        val ac = a.trim().substringBefore('-')
        val asu = a.trim().substringAfter('-', "")
        val bc = b.trim().substringBefore('-')
        val bsu = b.trim().substringAfter('-', "")
        val an = ac.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val bn = bc.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(an.size, bn.size)) {
            val x = an.getOrElse(i) { 0 }
            val y = bn.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return when {
            asu.isEmpty() && bsu.isEmpty() -> 0
            asu.isEmpty() -> 1
            bsu.isEmpty() -> -1
            else -> asu.compareTo(bsu)
        }
    }

    /** 微信小程序配置：不再有在线来源。 */
    suspend fun wxAppConfig(): List<JumpTarget> = emptyList()
}