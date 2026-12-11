package com.vanillanahida.hoyogetnext.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import java.io.File
import android.util.AtomicFile
import kotlin.math.max
import kotlin.math.min

/** 背景图片：保存到 filesDir/bgimg，并提取平均亮度与主色（对应原版 cp2.java）。 */
object BackgroundImage {
    private const val NAME = "bgimg"

    fun file(context: Context): File = File(context.filesDir, NAME)

    fun hasImage(context: Context): Boolean = runCatching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file(context).absolutePath, options)
        options.outWidth > 0 && options.outHeight > 0
    }.getOrDefault(false)

    fun load(context: Context): Bitmap? = runCatching {
        BitmapFactory.decodeFile(file(context).absolutePath)
    }.getOrNull()

    class Result(val dark: Boolean, val color: Long)

    fun save(context: Context, uri: Uri): Result? = runCatching {
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: return null
        try {
            val result = analyze(bitmap)
            val target = AtomicFile(file(context))
            val out = target.startWrite()
            try {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out))
                target.finishWrite(out)
            } catch (error: Exception) {
                target.failWrite(out)
                throw error
            }
            result
        } finally {
            bitmap.recycle()
        }
    }.getOrNull()

    /** 缩略图平均亮度 < 0.45 判为暗图；主色按明暗做 HSL 明度修正（简化为提亮/压暗）。 */
    fun analyze(source: Bitmap): Result {
        val w = min(32, source.width)
        val h = min(32, source.height)
        val small = Bitmap.createScaledBitmap(source, max(1, w), max(1, h), true)
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0
        for (x in 0 until small.width) {
            for (y in 0 until small.height) {
                val c = small.getPixel(x, y)
                r += Color.red(c)
                g += Color.green(c)
                b += Color.blue(c)
                count++
            }
        }
        if (small !== source) small.recycle()
        if (count == 0) return Result(false, 0xFF6650A4)
        val rr = (r / count).toInt()
        val gg = (g / count).toInt()
        val bb = (b / count).toInt()
        val luminance = (0.299 * rr + 0.587 * gg + 0.114 * bb) / 255.0
        val dark = luminance < 0.45
        val factor = if (dark) 1.15 else 1.0
        val nr = (rr * factor).coerceIn(0.0, 255.0)
        val ng = (gg * factor).coerceIn(0.0, 255.0)
        val nb = (bb * factor).coerceIn(0.0, 255.0)
        val color = (0xFFL shl 24) or (nr.toLong() shl 16) or (ng.toLong() shl 8) or nb.toLong()
        return Result(dark, color)
    }
}
