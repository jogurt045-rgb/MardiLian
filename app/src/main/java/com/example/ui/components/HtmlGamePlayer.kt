package com.example.ui.components

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlGamePlayer(
    htmlCode: String,
    reloadToken: Int = 0,
    interactive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val webViewSupported = remember(context) {
        runCatching {
            val wv = WebView(context)
            wv.destroy()
            true
        }.getOrDefault(false)
    }

    if (!webViewSupported) {
        Box(
            modifier = modifier
                .background(DeepPlumDark)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = "HTML5 Game Preview",
                    tint = AccentCyan,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "HTML5 Interactive Stage",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${htmlCode.length} chars ready",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLavender,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    key(reloadToken) {
        AndroidView(
            modifier = modifier.background(Color(0xFF0E091F)),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.parseColor("#0E091F"))
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = false
                        allowFileAccess = false
                        allowContentAccess = false
                        blockNetworkLoads = true
                        loadsImagesAutomatically = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        builtInZoomControls = false
                        displayZoomControls = false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = true
                    }
                    loadDataWithBaseURL(
                        null,
                        htmlCode.ifBlank { "<html><body style='background:#0e091f;color:#fff'><h3>Empty HTML5 Game</h3></body></html>" },
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            update = { webView ->
                webView.isEnabled = interactive
                webView.setOnTouchListener { _, _ -> !interactive }
                if (webView.tag != htmlCode.hashCode()) {
                    webView.tag = htmlCode.hashCode()
                    webView.loadDataWithBaseURL(
                        null,
                        htmlCode.ifBlank { "<html><body style='background:#0e091f;color:#fff'><h3>Empty HTML5 Game</h3></body></html>" },
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.destroy()
            }
        )
    }
}
