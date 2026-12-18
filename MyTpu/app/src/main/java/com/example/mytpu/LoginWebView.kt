package com.example.mytpu

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Вход через ТПУ внутри приложения: WebView проходит OAuth и перехватывает возврат
 * `.../auth/return`, после чего приложение открывает свои экраны с данными.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun LoginWebView(
    url: String,
    onReturn: (Uri) -> Unit,
    onClose: () -> Unit,
    onError: () -> Unit
) {
    val currentOnReturn by rememberUpdatedState(onReturn)
    val currentOnError by rememberUpdatedState(onError)
    BackHandler(onBack = onClose)
    val context = androidx.compose.ui.platform.LocalContext.current
    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url ?: return false
                    if (!isLoginReturn(uri)) return false
                    currentOnReturn(uri)
                    return true
                }

                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                    if (request?.isForMainFrame == true) currentOnError()
                }
            }
            loadUrl(url)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }
    Column(Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.auth_cancel)) }
                Text(
                    stringResource(R.string.auth_title),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
    }
}

private fun isLoginReturn(uri: Uri): Boolean {
    if (uri.scheme == "mytpu-demo" && uri.host == "auth" && uri.path == "/return") return true
    return uri.scheme == "https" && uri.host == BuildConfig.APP_LINK_HOST && uri.path == "/auth/return"
}
