package com.vanillanahida.hoyogetnext.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.vanillanahida.hoyogetnext.net.Http
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import java.security.MessageDigest

/** 磁盘缓存有效期：7 天，与 CacheManager.trimOld 的清理周期一致。 */
private const val CACHE_TTL_MILLIS = 7L * 24 * 60 * 60 * 1000

private object DiskImageCache {

    /** 缓存文件按 URL 的 SHA-256 命名，查询参数里的特殊字符不会进文件名。 */
    private fun fileOf(context: Context, url: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        val name = digest.take(12).joinToString("") { "%02x".format(it) }
        return File(File(context.cacheDir, "images"), "$name.img")
    }

    /**
     * 优先用未过期的磁盘缓存；没有或已过期则重新下载并覆盖。
     * 下载失败时退回已过期的旧图，总比空白强。
     */
    fun load(context: Context, url: String, ttlMillis: Long, targetPx: Int): Bitmap? {
        val file = fileOf(context, url)
        if (file.isFile && System.currentTimeMillis() - file.lastModified() < ttlMillis) {
            decodeFile(file, targetPx)?.let { return it }
        }
        val downloaded = download(url)
        if (downloaded != null) {
            write(file, downloaded)
            decodeBytes(downloaded, targetPx)?.let { return it }
        }
        return decodeFile(file, targetPx)
    }

    private fun download(url: String): ByteArray? = runCatching {
        val request = okhttp3.Request.Builder().url(url).get().build()
        Http.client.newCall(request).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.bytes() else null
        }
    }.getOrNull()

    /** 先写临时文件再改名，中途被杀也不会留下半张「看起来有效」的缓存。 */
    private fun write(file: File, bytes: ByteArray) {
        runCatching {
            val dir = file.parentFile ?: return
            dir.mkdirs()
            val temp = File(dir, file.name + ".tmp")
            temp.writeBytes(bytes)
            file.delete()
            if (!temp.renameTo(file)) temp.copyTo(file, overwrite = true)
            temp.delete()
        }
    }

    private fun decodeFile(file: File, targetPx: Int): Bitmap? {
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        return BitmapFactory.decodeFile(file.path, options(bounds, targetPx))
    }

    private fun decodeBytes(bytes: ByteArray, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options(bounds, targetPx))
    }

    private fun options(bounds: BitmapFactory.Options, targetPx: Int) = BitmapFactory.Options().apply {
        // 降到刚好够用的 2 的幂倍数，避免把大图整张解码进内存。
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) {
            sample *= 2
        }
        inSampleSize = sample
    }
}

/**
 * 带磁盘缓存的网络头像：首次显示时下载并写入 cacheDir，之后 7 天内直接读缓存、不再联网。
 * 加载完成前显示 [fallbackText]（一般是昵称首字）。
 */
@Composable
fun CachedNetImage(
    url: String,
    size: Dp,
    contentDescription: String?,
    fallbackText: String,
    ttlMillis: Long = CACHE_TTL_MILLIS,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        // 按显示尺寸的 2 倍解码，高分屏上不糊。
        val targetPx = with(density) { size.roundToPx() } * 2
        bitmap = withContext(Dispatchers.IO) { DiskImageCache.load(context, url, ttlMillis, targetPx) }
    }
    Box(
        Modifier.size(size).clip(CircleShape).background(MiuixTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        } else {
            Text(
                fallbackText,
                style = MiuixTheme.textStyles.title4,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}
