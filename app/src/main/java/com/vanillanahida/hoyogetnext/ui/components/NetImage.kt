package com.vanillanahida.hoyogetnext.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.vanillanahida.hoyogetnext.net.Http
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 进程内头像缓存：切换页面不再重复下载，App 重启后自动清空（下次启动重新拉取）。 */
private object AvatarCache {
    val lru = object : android.util.LruCache<String, android.graphics.Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap): Int = value.byteCount
    }
}

/** 米游社头像：OkHttp 拉取 + 圆形裁剪，失败时回退到首字。 */
@Composable
fun NetImage(
    url: String,
    size: Dp,
    fallbackText: String,
    background: Color,
    fallbackColor: Color,
) {
    var bitmap by remember(url) { mutableStateOf(AvatarCache.lru.get(url)) }
    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        if (AvatarCache.lru.get(url) != null) {
            bitmap = AvatarCache.lru.get(url)
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val req = okhttp3.Request.Builder().url(url).get().build()
                Http.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.byteStream()?.use { BitmapFactory.decodeStream(it) }
                }
            }.getOrNull()
        }
        if (loaded != null) {
            AvatarCache.lru.put(url, loaded)
            bitmap = loaded
        }
    }
    Box(
        Modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        } else {
            Text(fallbackText, style = MiuixTheme.textStyles.title4, color = fallbackColor)
        }
    }
}