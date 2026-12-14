package com.vanillanahida.hoyogetnext.ui.web

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import com.vanillanahida.hoyogetnext.ui.components.style.Icon
import com.vanillanahida.hoyogetnext.ui.components.style.IconButton
import com.vanillanahida.hoyogetnext.ui.components.style.Scaffold
import com.vanillanahida.hoyogetnext.ui.components.style.Text
import com.vanillanahida.hoyogetnext.ui.components.style.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.icons.useful.Back

/**
 * 网页登录：在官方米游社网页里登录，登录成功后从 CookieManager 读取
 * ltuid / ltmid / stoken 等字段（原版「账号登录获取」正是用网页登录拿这些 Cookie）。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebLoginScreen(
    onBack: () -> Unit,
    onCookies: (Map<String, String>, String) -> Unit,
) {
    val url = "https://www.miyoushe.com/"
    var webView by remember { mutableStateOf<WebView?>(null) }
    var done by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
    }

    fun parse(raw: String?): Map<String, String> {
        val map = mutableMapOf<String, String>()
        raw.orEmpty().split(";").forEach { part ->
            val i = part.indexOf('=')
            if (i > 0) map[part.substring(0, i).trim()] = part.substring(i + 1).trim()
        }
        return map
    }

    LaunchedEffect(Unit) {
        while (!done) {
            delay(1200)
            val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            val map = parse(cookie)
            val uid = map["ltuid"] ?: map["ltuid_v2"] ?: map["account_id"] ?: map["account_id_v2"]
            val token = map["stoken"] ?: map["stoken_v2"] ?: map["ltoken"] ?: map["ltoken_v2"]
            val mid = map["ltmid"] ?: map["ltmid_v2"] ?: map["mid"] ?: map["stmid"] ?: map["stmid_v2"]
            val profileReady = !uid.isNullOrBlank() && (!map["ltmid_v2"].isNullOrBlank() || !map["account_mid_v2"].isNullOrBlank() || !mid.isNullOrBlank())
            if (profileReady) {
                done = true
                val merged = map.toMutableMap()
                if (!merged.containsKey("mid") && !mid.isNullOrBlank()) merged["mid"] = mid
                onCookies(merged, cookie.orEmpty())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { CookieManager.getInstance().flush() } }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                title = "网页登录",
                navigationIcon = {
                    IconButton(onClick = {
                        val wv = webView
                        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
                    }) {
                        Icon(MiuixIcons.Useful.Back, contentDescription = "返回", modifier = Modifier.size(22.dp))
                    }
                },
                actions = { Text("登录后自动返回", modifier = Modifier.padding(end = 12.dp)) },
            )
        },
    ) { padding ->
        AndroidView(
            modifier = Modifier.fillMaxSize().padding(padding),
            onReset = null,
            onRelease = { view ->
                webView = null
                view.destroy()
            },
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                    webViewClient = object : WebViewClient() {}
                    loadUrl(url)
                    webView = this
                }
            },
        )
    }
}
