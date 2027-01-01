package ru.checktheplants.leika.ui.guides

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ru.checktheplants.leika.ui.components.AppTopBar
import ru.checktheplants.leika.ui.components.WebPillButton

@Composable
@SuppressLint("SetJavaScriptEnabled")
fun GuidesScreen(onBack: () -> Unit) {
    var tab by remember { mutableStateOf("plants") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val url = if (tab == "plants") {
        "https://checktheplants.ru/plants"
    } else {
        "https://checktheplants.ru/care"
    }

    LaunchedEffect(url) {
        webView?.loadUrl(url)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Справочник",
            subtitle = "Растения и уход",
            onBack = onBack
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WebPillButton(
                text = "Растения",
                onClick = { tab = "plants" },
                filled = tab == "plants"
            )
            WebPillButton(
                text = "Уход",
                onClick = { tab = "care" },
                filled = tab == "care"
            )
        }
        AndroidView(
            modifier = Modifier.fillMaxSize().weight(1f),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val host = uri.host.orEmpty().lowercase()
                            if (host == "checktheplants.ru" || host == "www.checktheplants.ru") {
                                return false
                            }
                            runCatching {
                                view?.context?.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                            return true
                        }
                    }
                    webChromeClient = WebChromeClient()
                    webView = this
                    loadUrl(url)
                }
            }
        )
    }
}
