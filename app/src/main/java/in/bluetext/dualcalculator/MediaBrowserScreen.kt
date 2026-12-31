package `in`.bluetext.dualcalculator

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun BrowserScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs = remember { context.getSharedPreferences("dc_browser_prefs", Context.MODE_PRIVATE) }

    var urlText by rememberSaveable { mutableStateOf("https://www.google.com") }
    var activeUrl by rememberSaveable { mutableStateOf("https://www.google.com") }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val detectedMedia = remember { mutableStateListOf<String>() }
    var showHistoryDialog by rememberSaveable { mutableStateOf(false) }
    var showDownloadsDialog by rememberSaveable { mutableStateOf(false) }

    fun navigate(raw: String) {
        val target = normalizeBrowserUrl(raw) ?: return
        urlText = target; activeUrl = target; webViewRef?.loadUrl(target)
    }

    DisposableEffect(Unit) { onDispose { runCatching { webViewRef?.destroy() } } }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        Surface(color = colors.surfaceContainerLow, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().zIndex(2f)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
                IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(18.dp))
                }
                OutlinedTextField(
                    value = urlText, onValueChange = { urlText = it }, placeholder = { Text("URL or search", maxLines = 1) },
                    singleLine = true, shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigate(urlText) }),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { webViewRef?.reload() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload", modifier = Modifier.size(20.dp))
                }
                FilledTonalIconButton(onClick = { showHistoryDialog = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = "History", modifier = Modifier.size(18.dp))
                }
            }
        }
        if (progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp).zIndex(2f))
        Box(modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        setBackgroundColor(android.graphics.Color.WHITE)
                        settings.apply {
                            javaScriptEnabled = true; domStorageEnabled = true; databaseEnabled = true
                            allowFileAccess = true; setSupportMultipleWindows(false); loadWithOverviewMode = true
                            useWideViewPort = true; mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            mediaPlaybackRequiresUserGesture = false; builtInZoomControls = true; displayZoomControls = false
                        }
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val u = request?.url?.toString().orEmpty()
                                if (isDownloadableUrl(u)) { startBrowserDownload(context, u, view?.settings?.userAgentString.orEmpty(), null, null); return true }
                                return !(u.startsWith("http://") || u.startsWith("https://"))
                            }
                            override fun onLoadResource(view: WebView?, url: String?) {
                                super.onLoadResource(view, url); val u = url.orEmpty()
                                if (isDownloadableUrl(u) && u !in detectedMedia) post { if (u !in detectedMedia) detectedMedia.add(u) }
                            }
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon); progress = 10
                                if (!url.isNullOrBlank()) { urlText = url; activeUrl = url }; detectedMedia.clear()
                            }
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url); progress = 0
                                if (!url.isNullOrBlank()) { urlText = url; activeUrl = url; saveBrowserHistory(prefs, url) }
                            }
                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) { progress = 0; Toast.makeText(ctx, "Load error: ${error?.description}", Toast.LENGTH_LONG).show() }
                            }
                        }
                        webChromeClient = object : WebChromeClient() { override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress } }
                        setDownloadListener { url, ua, cd, mime, _ -> startBrowserDownload(context, url, ua, cd, mime) }
                        loadUrl(activeUrl); webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        Surface(color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth().zIndex(2f)) {
            Button(
                onClick = {
                    val cur = webViewRef?.url ?: urlText.trim()
                    val ua = webViewRef?.settings?.userAgentString.orEmpty()
                    when {
                        cur.isNotBlank() && isDownloadableUrl(cur) -> startBrowserDownload(context, cur, ua, null, null)
                        detectedMedia.isNotEmpty() || cur.startsWith("http") -> showDownloadsDialog = true
                        else -> Toast.makeText(context, "Open a website, video, or file URL first", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), shape = CircleShape
            ) {
                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (detectedMedia.isNotEmpty()) "Download Video / File (${detectedMedia.size} detected)" else "Download Video / File")
            }
        }
    }

    if (showHistoryDialog) BrowserHistoryDialog(
        items = loadBrowserHistory(prefs),
        onSelectUrl = { showHistoryDialog = false; navigate(it) },
        onClear = { prefs.edit().remove("history").apply(); Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show(); showHistoryDialog = false },
        onDismiss = { showHistoryDialog = false }
    )
    if (showDownloadsDialog) {
        val cur = webViewRef?.url ?: urlText.trim(); val ua = webViewRef?.settings?.userAgentString.orEmpty()
        BrowserDownloadsDialog(
            items = detectedMedia.toList().reversed(), currentUrl = cur,
            onDownloadItem = { showDownloadsDialog = false; startBrowserDownload(context, it, ua, null, null) },
            onDownloadPage = { showDownloadsDialog = false; startBrowserDownload(context, cur, ua, null, null) },
            onDismiss = { showDownloadsDialog = false }
        )
    }
}
