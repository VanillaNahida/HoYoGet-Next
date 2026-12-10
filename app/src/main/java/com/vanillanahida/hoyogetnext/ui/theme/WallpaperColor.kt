package com.vanillanahida.hoyogetnext.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.ui.graphics.Color

/**
 * 从系统壁纸（Material You / Monet）取强调色：
 * Android 12+ 直接读取 system_accent1_* 资源，低版本返回 null 由调用方回退到自定义强调色。
 */
object WallpaperColor {
    fun accent(context: Context): Color? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val candidates = intArrayOf(
            android.R.color.system_accent1_500,
            android.R.color.system_accent1_400,
            android.R.color.system_accent1_600,
        )
        for (id in candidates) {
            val argb = runCatching { context.getColor(id) }.getOrNull() ?: continue
            return Color(argb)
        }
        return null
    }
}
