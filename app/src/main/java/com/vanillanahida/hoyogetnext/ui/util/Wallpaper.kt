package com.vanillanahida.hoyogetnext.ui.util

import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.AtomicFile
import com.vanillanahida.hoyogetnext.core.PrefKeys
import com.vanillanahida.hoyogetnext.core.Prefs
import com.vanillanahida.hoyogetnext.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * 内置随机背景图：请求 ysnb.com.cn 的壁纸接口，下载后缓存到 filesDir/wallpaper。
 * 竖屏取 mobile，横屏（平板 / PC 类设备）取 pc；缓存有效期一天。
 */
object Wallpaper {
    private const val API = "https://ysnb.com.cn/api/get_wallpaper.php"
    private const val BASE = "https://ysnb.com.cn/"
    private const val NAME = "wallpaper"
    private const val MAX_AGE_MS = 24L * 60 * 60 * 1000

    fun file(context: Context): File = File(context.filesDir, NAME)

    fun hasImage(context: Context): Boolean = runCatching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file(context).absolutePath, options)
        options.outWidth > 0 && options.outHeight > 0
    }.getOrDefault(false)

    /** 直接复制缓存的 JPEG，避免重新请求或二次压缩。 */
    suspend fun saveToAlbum(context: Context): Boolean = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "HoYoGet_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/HoYoGet")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        runCatching {
            file(context).inputStream().use { input ->
                val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
                try {
                    checkNotNull(resolver.openOutputStream(uri)).use { output ->
                        check(input.copyTo(output) > 0)
                    }
                    if (Build.VERSION.SDK_INT >= 29) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        check(resolver.update(uri, values, null, null) > 0)
                    }
                } catch (error: Exception) {
                    resolver.delete(uri, null, null)
                    throw error
                }
            }
        }.isSuccess
    }

    fun load(context: Context): Bitmap? = runCatching {
        BitmapFactory.decodeFile(file(context).absolutePath)
    }.getOrNull()

    /** 没有缓存、或缓存超过一天，就需要重新拉取。 */
    suspend fun needsRefresh(context: Context, prefs: Prefs): Boolean = withContext(Dispatchers.IO) {
        !hasImage(context) || System.currentTimeMillis() - prefs.get(PrefKeys.wallpaperAt) > MAX_AGE_MS
    }

    /**
     * 拉一张随机壁纸并缓存，同时更新背景明暗和版本号；成功返回 true。
     * 网络、解码、压缩和写盘全部放在 IO 线程，绝不阻塞主线程。
     */
    suspend fun refresh(context: Context, prefs: Prefs): Boolean = withContext(Dispatchers.IO) {
        runCatching {
        val json = JSONObject(Http.getText(API))
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val path = json.optString(if (landscape) "pc" else "mobile", "").trim()
        if (path.isBlank()) return@runCatching false
        // 接口返回的是相对路径，文件名里可能带中文和空格，需要编码
        val url = BASE + path.substringBeforeLast('/') + "/" + Uri.encode(path.substringAfterLast('/'))
        val bytes = Http.getBytes(url)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching false
        try {
            val result = BackgroundImage.analyze(bitmap)
            val target = AtomicFile(file(context))
            val out = target.startWrite()
            try {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out))
                target.finishWrite(out)
            } catch (error: Exception) {
                target.failWrite(out)
                throw error
            }
            // 只更新明暗；随机壁纸不改变主题色（主题色保持用户选择的颜色）
            prefs.setNow(PrefKeys.bgImgDark, result.dark)
            prefs.setNow(PrefKeys.bgImageVersion, prefs.get(PrefKeys.bgImageVersion) + 1)
            prefs.setNow(PrefKeys.wallpaperAt, System.currentTimeMillis())
            true
        } finally {
            bitmap.recycle()
        }
        }.getOrDefault(false)
    }
}
