package com.vanillanahida.hoyogetnext.ui.screens

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.vanillanahida.hoyogetnext.net.PassportApi
import com.vanillanahida.hoyogetnext.ui.components.style.SuperDialog

/**
 * 极验 v4 人机验证：加载 assets/gt4 页面，把 getValidate() 的 JSON 回传给 Kotlin。
 * 对应原版 gq.java 的 WebView + aq2 JavascriptInterface。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GeetestDialog(
    challenge: PassportApi.AigisChallenge,
    onValidate: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val show = remember(challenge.sessionId) { mutableStateOf(true) }
    val dismiss: () -> Unit = {
        show.value = false
        onCancel()
    }

    SuperDialog(
        backgroundColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface,
        show = show,
        title = "人机验证",
        summary = "为了账号安全，请完成验证",
        onDismissRequest = dismiss,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(380.dp),
            onReset = null,
            onRelease = { view ->
                view.destroy()
            },
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onVerifySuccess(json: String) {
                            post {
                                show.value = false
                                onValidate(json)
                            }
                        }

                        @JavascriptInterface
                        fun onVerifyError(json: String) {
                            post { dismiss() }
                        }

                        @JavascriptInterface
                        fun onVerifyClose() {
                            post { dismiss() }
                        }
                    }, "HoYoGetNext")
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val js = "startGt4Verify('" + challenge.gt.replace("'", "") + "','" +
                                challenge.riskType.replace("'", "") + "','" +
                                challenge.sessionId.replace("'", "") + "')"
                            view?.evaluateJavascript(js, null)
                        }
                    }
                    loadUrl("file:///android_asset/gt4/index.html")
                }
            },
        )
    }
}
