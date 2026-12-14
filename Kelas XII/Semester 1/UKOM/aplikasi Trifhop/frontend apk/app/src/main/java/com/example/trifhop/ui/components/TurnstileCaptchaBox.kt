package com.example.trifhop.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

/**
 * Cloudflare Turnstile melalui WebView + JS bridge.
 *
 * Widget memakai origin HTTPS yang dikirim backend (TURNSTILE_WEBVIEW_ORIGIN)
 * agar Cloudflare dapat memvalidasi hostname situs. Token dikirim ke Compose
 * dan diverifikasi ulang di server; token tidak pernah dipercaya di client.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TurnstileCaptchaBox(
    siteKey: String,
    origin: String,
    darkTheme: Boolean,
    challengeId: String,
    onToken: (String) -> Unit,
    onError: (String) -> Unit,
    onExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (siteKey.isBlank()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Site key Turnstile belum tersedia.",
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall
            )
        }
        return
    }

    var webView by remember { mutableStateOf<WebView?>(null) }
    val safeOrigin = origin.trim().trimEnd('/').ifBlank { "https://trifhop.app" }

    DisposableEffect(challengeId) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }

    val siteKeyJson = JSONObject.quote(siteKey)
    val themeJson = JSONObject.quote(if (darkTheme) "dark" else "light")

    val html = """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>
            html, body { margin:0; padding:0; background:transparent; }
            #widget { display:flex; justify-content:center; min-height:65px; }
          </style>
          <script src="https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit"
                  async defer onload="renderTurnstile()"></script>
        </head>
        <body>
          <div id="widget"></div>
          <script>
            function renderTurnstile() {
              if (!window.turnstile) {
                window.AndroidCaptcha.onError('Widget Turnstile gagal dimuat.');
                return;
              }
              window.turnstile.render('#widget', {
                sitekey: $siteKeyJson,
                theme: $themeJson,
                callback: function(token) { window.AndroidCaptcha.onSuccess(token); },
                'error-callback': function(code) {
                  window.AndroidCaptcha.onError('Verifikasi Turnstile gagal. Coba muat ulang.');
                },
                'expired-callback': function() { window.AndroidCaptcha.onExpired(); }
              });
            }
          </script>
        </body>
        </html>
    """.trimIndent()

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp)
            .clip(RoundedCornerShape(10.dp)),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadsImagesAutomatically = true
                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                addJavascriptInterface(
                    TurnstileBridge(
                        onToken = onToken,
                        onError = onError,
                        onExpired = onExpired
                    ),
                    "AndroidCaptcha"
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame == true) {
                            onError("Tidak dapat memuat Turnstile. Periksa koneksi internet.")
                        }
                    }
                }
                loadDataWithBaseURL("$safeOrigin/", html, "text/html", "UTF-8", null)
                webView = this
            }
        },
        update = { view ->
            webView = view
        }
    )
}

private class TurnstileBridge(
    private val onToken: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onExpired: () -> Unit
) {
    @JavascriptInterface
    fun onSuccess(token: String) {
        onToken(token)
    }

    @JavascriptInterface
    fun onError(message: String) {
        onError(message)
    }

    @JavascriptInterface
    fun onExpired() {
        onExpired()
    }
}
