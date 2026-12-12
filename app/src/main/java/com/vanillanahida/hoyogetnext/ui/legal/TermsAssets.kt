package com.vanillanahida.hoyogetnext.ui.legal

import android.content.Context

/**
 * 编译期由 Gradle 任务把仓库根目录的 TERMS_AND_PRIVACY.md 复制到 assets/terms/ 下，
 * 因此安装包内的协议文本与仓库中的文档始终一致，无需手动同步。
 */
object TermsAssets {
    const val ASSET_PATH = "terms/TERMS_AND_PRIVACY.md"

    fun read(context: Context): String =
        context.assets.open(ASSET_PATH)
            .bufferedReader(Charsets.UTF_8)
            .use { reader -> reader.readText() }
            .removePrefix("\uFEFF")
}
