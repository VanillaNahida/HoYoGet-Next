package com.vanillanahida.hoyogetnext.adb

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** ADB 获取的跨界面状态。 */
object CaptureState {
    /** 0 未安装 / 1 未启动 / 2 未授权 / 3 已就绪 / 4 保留 / 5 正在运行 */
    val status = MutableStateFlow(0)
    /** 是否正在抓取。 */
    val running = MutableStateFlow(false)
    /** 最近一次匹配到的链接。 */
    val link = MutableStateFlow<String?>(null)
    /** 抓取过程中的错误（已本地化文案）。 */
    val error = MutableStateFlow<String?>(null)
    /** 当前后端名称：Shizuku / Stellar / Root。 */
    val backend = MutableStateFlow("Shizuku")
    /** 本次抓取累计命中次数。 */
    val hits = MutableStateFlow(0)

    fun reset() {
        link.value = null
        error.value = null
        hits.value = 0
    }

    fun asState(): StateFlow<String?> = link.asStateFlow()
}
