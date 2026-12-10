package com.vanillanahida.hoyogetnext.core

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/** 缓存统计与清理：WebView 缓存、图片缓存、临时文件都落在 cacheDir。 */
object CacheManager {

    fun size(context: Context): Long = dirs(context).sumOf { dirSize(it) }

    fun format(bytes: Long): String = when {
        bytes >= 1L shl 30 -> String.format("%.2f GB", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format("%.1f MB", bytes / (1L shl 20).toDouble())
        bytes >= 1L shl 10 -> String.format("%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    /** 清空缓存目录并通知 WebView 清理自身缓存。 */
    fun clear(context: Context) {
        dirs(context).forEach { dir ->
            runCatching {
                dir.listFiles()?.forEach { child -> child.deleteRecursively() }
            }
        }
        runCatching { android.webkit.WebView(context).clearCache(true) }
    }

    /** 启动时清理 7 天前的缓存文件，避免体积无限增长。 */
    fun trimOld(context: Context, days: Long = 7) {
        val deadline = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days)
        dirs(context).forEach { dir ->
            runCatching {
                dir.walkBottomUp().forEach { file ->
                    if (file.isFile && file.lastModified() in 1 until deadline) {
                        runCatching { file.delete() }
                    }
                }
            }
        }
    }

    private fun dirs(context: Context): List<File> =
        listOfNotNull(context.cacheDir, context.externalCacheDir).filter { it.exists() }

    private fun dirSize(dir: File): Long =
        runCatching { dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
}
