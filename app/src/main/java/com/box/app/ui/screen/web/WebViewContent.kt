package com.box.app.ui.screen.web
import com.box.app.data.backend.downloadHttpToUri

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.util.Base64
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebViewDatabase
import androidx.annotation.Keep
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.box.app.R
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.util.UUID

internal const val WebUiRefreshDurationMillis = 900L
private const val KsuColorsStylesheetUrl = "https://mui.kernelsu.org/internal/colors.css"
private fun detectZashboardJs(token: String) = """
    (function () {
      try {
        var title = (document.title || '').trim().toLowerCase();
        var description = document.querySelector('meta[name="description"]');
        var descriptionText = (description && description.content || '').trim().toLowerCase();
        if (document.getElementById('app') &&
            (title === 'zashboard' || descriptionText === 'a dashboard using clash api') &&
            window.BoxAndroid && window.BoxAndroid.reportZashboard) {
          window.BoxAndroid.reportZashboard(location.href, '$token');
        }
      } catch (e) {}
    })();
"""

internal fun normalizePanelUrl(url: String): String {
    val trimmed = url.trim()
    return if (
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "http://$trimmed"
    }
}

internal fun isSupportedPanelUrl(url: String): Boolean {
    val normalized = normalizePanelUrl(url)
    return normalized.startsWith("http://", ignoreCase = true) ||
        normalized.startsWith("https://", ignoreCase = true)
}

private fun webViewSurfaceColor(isDark: Boolean): Int {
    return if (isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
}

private fun WebView.applyOpaqueWebSurface(isDark: Boolean) {
    setLayerType(View.LAYER_TYPE_HARDWARE, null)
    setBackgroundColor(webViewSurfaceColor(isDark))
}

@Composable
private fun WebViewHostSurface(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val surfaceColor = if (isDark) Color.Black else Color.White
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceColor)
            .clipToBounds()
    ) {
        content()
    }
}

private const val ClearSiteDataJs = """
    (function () {
      try {
        try { localStorage.clear(); } catch (e) {}
        try { sessionStorage.clear(); } catch (e) {}
        if (window.indexedDB && indexedDB.databases) {
          indexedDB.databases().then(function (dbs) {
            (dbs || []).forEach(function (db) {
              try { if (db && db.name) indexedDB.deleteDatabase(db.name); } catch (e) {}
            });
          }).catch(function () {});
        }
        if ('caches' in window) {
          caches.keys().then(function (keys) {
            (keys || []).forEach(function (k) { caches.delete(k); });
          }).catch(function () {});
        }
        if ('serviceWorker' in navigator) {
          navigator.serviceWorker.getRegistrations().then(function (regs) {
            (regs || []).forEach(function (r) { try { r.unregister(); } catch (e) {} });
          }).catch(function () {});
        }
      } catch (e) {}
    })();
"""

private fun clearCurrentWebViewData(
    context: Context,
    webView: WebView,
    onFinished: (() -> Unit)? = null
) {
    runCatching { WebStorage.getInstance().deleteAllData() }
    runCatching { WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword() }
    runCatching {
        webView.clearCache(true)
        webView.clearHistory()
        webView.clearFormData()
        webView.clearSslPreferences()
    }

    val cookieManager = CookieManager.getInstance()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        cookieManager.removeSessionCookies {
            cookieManager.removeAllCookies {
                runCatching { cookieManager.flush() }
                onFinished?.invoke()
            }
        }
    } else {
        @Suppress("DEPRECATION")
        cookieManager.removeSessionCookie()
        @Suppress("DEPRECATION")
        cookieManager.removeAllCookie()
        onFinished?.invoke()
    }
}

private data class PendingSave(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray
)

private data class PendingHttpDownload(
    val url: String,
    val fileName: String,
    val mimeType: String,
    val userAgent: String,
    val cookie: String?,
    val referer: String
)

private data class WebViewContentTag(
    val reloadKey: Int,
    val clearDataKey: Int,
    val url: String,
    val backRequestKey: Int
)

@Keep
private class ZashboardKsuBridge {
    @JavascriptInterface
    fun isBoxApp(): Boolean = true
}

private fun isKsuColorsStylesheet(url: Uri?): Boolean =
    url?.toString()?.equals(KsuColorsStylesheetUrl, ignoreCase = true) == true

private fun ksuColorsResponse(stylesheet: String): WebResourceResponse = WebResourceResponse(
    "text/css",
    "utf-8",
    200,
    "OK",
    mapOf("Cache-Control" to "no-store"),
    ByteArrayInputStream(stylesheet.toByteArray(Charsets.UTF_8))
)

@Composable
@SuppressLint("SetJavaScriptEnabled")
internal fun WebViewContent(
    url: String,
    refreshNonce: Int,
    clearCacheNonce: Int,
    modifier: Modifier = Modifier,
    hideUntilCommitVisible: Boolean = false,
    resetHistoryOnUrlChange: Boolean = true,
    sessionNonce: Int = 0,
    backRequestNonce: Int = 0,
    isDark: Boolean = isSystemInDarkTheme(),
    monetStylesheet: String,
    onTitleChange: (String?) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
    onErrorChange: (String?) -> Unit,
    onCanGoBackChange: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val downloadFailedText = stringResource(R.string.common_download_failed)
    val saveFailedText = stringResource(R.string.common_save_failed)
    val openOutputStreamFailedText = stringResource(R.string.web_view_open_output_stream_failed)
    val openSaveDialogFailedText = stringResource(R.string.web_view_open_save_dialog_failed)
    val filePickerMissingText = stringResource(R.string.web_view_file_picker_missing)
    val openFilePickerFailedText = stringResource(R.string.web_view_open_file_picker_failed)
    val scope = rememberCoroutineScope()
    val normalizedUrl = remember(url) { normalizePanelUrl(url) }
    var zashboardMonetEnabled by remember(normalizedUrl) {
        mutableStateOf(ZashboardMonetPanels.isEnabled(context, normalizedUrl))
    }
    val cookieManager = remember { CookieManager.getInstance() }
    val webViewContext = remember(context, isDark) {
        val overrideConfig = Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        ContextThemeWrapper(context, R.style.Theme_BoxApp).apply {
            runCatching { applyOverrideConfiguration(overrideConfig) }
        }
    }
    var contentVisible by remember(normalizedUrl, isDark, hideUntilCommitVisible) {
        mutableStateOf(!hideUntilCommitVisible)
    }
    var clearHistoryAfterNextPageFinished by remember { mutableStateOf(false) }
    var pendingSave by remember { mutableStateOf<PendingSave?>(null) }
    var pendingHttpDownload by remember { mutableStateOf<PendingHttpDownload?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    DisposableEffect(cookieManager) {
        onDispose {
            runCatching { cookieManager.flush() }
        }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val outputUri = result.data?.data
        val localPendingSave = pendingSave
        val localPendingHttpDownload = pendingHttpDownload
        pendingSave = null
        pendingHttpDownload = null

        if (outputUri != null && localPendingHttpDownload != null) {
            scope.launch {
                runCatching {
                    downloadHttpToUri(
                        context = context,
                        url = localPendingHttpDownload.url,
                        userAgent = localPendingHttpDownload.userAgent,
                        referer = localPendingHttpDownload.referer,
                        cookie = localPendingHttpDownload.cookie,
                        outputUri = outputUri
                    )
                }.onFailure {
                    onErrorChange(downloadFailedText)
                }
            }
            return@rememberLauncherForActivityResult
        }

        if (outputUri != null && localPendingSave != null) {
            runCatching {
                context.contentResolver.openOutputStream(outputUri)?.use {
                    it.write(localPendingSave.bytes)
                }
            }.onFailure {
                onErrorChange(saveFailedText)
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileCallback
        if (callback != null) {
            val resultUris = ArrayList<Uri>()
            val data = result.data
            val clipData = data?.clipData
            if (clipData != null) {
                for (index in 0 until clipData.itemCount) {
                    clipData.getItemAt(index)?.uri?.let(resultUris::add)
                }
            } else {
                data?.data?.let(resultUris::add)
            }
            callback.onReceiveValue(resultUris.toTypedArray().takeIf { it.isNotEmpty() })
        }
        pendingFileCallback = null
    }

    val zashboardDetectionToken = remember(normalizedUrl, sessionNonce) { UUID.randomUUID().toString() }
    val jsBridge = remember(normalizedUrl, zashboardMonetEnabled, zashboardDetectionToken) {
        object {
            @JavascriptInterface
            fun saveBase64File(filename: String?, mimeType: String?, base64: String?) {
                val rawName = filename?.takeIf { it.isNotBlank() } ?: "export"
                val mime = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                    ?: when (mime) {
                        "application/json" -> "json"
                        "text/plain" -> "txt"
                        else -> null
                    }
                    ?: "bin"
                val finalName = if (rawName.contains('.') || rawName.endsWith('.')) {
                    rawName.trimEnd('.')
                } else {
                    "$rawName.$ext"
                }
                val encoded = base64?.takeIf { it.isNotBlank() } ?: return
                val bytes = runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull() ?: return

                pendingSave = PendingSave(
                    displayName = finalName,
                    mimeType = mime,
                    bytes = bytes
                )
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = mime
                    putExtra(Intent.EXTRA_TITLE, finalName)
                }

                Handler(Looper.getMainLooper()).post {
                    runCatching { saveFileLauncher.launch(intent) }
                        .onFailure { onErrorChange(openSaveDialogFailedText) }
                }
            }

            @JavascriptInterface
            fun reportZashboard(pageUrl: String?, token: String?) {
                if (token != zashboardDetectionToken) return
                Handler(Looper.getMainLooper()).post {
                    if (zashboardMonetEnabled) return@post
                    ZashboardMonetPanels.remember(context, normalizedUrl)
                    pageUrl?.let { ZashboardMonetPanels.remember(context, it) }
                    zashboardMonetEnabled = true
                }
            }
        }
    }

    fun normalizeAcceptType(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isBlank() || value == "*/*") return "*/*"
        if (value.startsWith(".")) {
            val ext = value.removePrefix(".").lowercase()
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        }
        return value
    }

    val chromeClient = remember(onTitleChange) {
        object : WebChromeClient() {
            override fun onReceivedTitle(view: WebView?, title: String?) {
                onTitleChange(title?.ifBlank { null })
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val parentWebView = view ?: return false
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val popupWebView = WebView(parentWebView.context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val targetUrl = request?.url?.toString().orEmpty()
                            if (targetUrl.isNotBlank()) {
                                parentWebView.loadUrl(targetUrl)
                            }
                            destroy()
                            return true
                        }

                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: android.graphics.Bitmap?
                        ) {
                            if (!url.isNullOrBlank()) {
                                parentWebView.loadUrl(url)
                                view?.stopLoading()
                                destroy()
                            }
                        }
                    }
                }
                transport.webView = popupWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                pendingFileCallback?.onReceiveValue(null)
                pendingFileCallback = filePathCallback

                val intent = try {
                    fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                } catch (_: Throwable) {
                    Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                }

                val acceptType = normalizeAcceptType(fileChooserParams?.acceptTypes?.firstOrNull())
                if (intent.type.isNullOrBlank() || intent.type?.startsWith(".") == true) {
                    intent.type = acceptType
                }

                val canHandle = intent.resolveActivity(context.packageManager) != null
                if (!canHandle) {
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = null
                    onErrorChange(filePickerMissingText)
                    return true
                }

                runCatching { filePickerLauncher.launch(intent) }
                    .onFailure {
                        pendingFileCallback?.onReceiveValue(null)
                        pendingFileCallback = null
                        onErrorChange(openFilePickerFailedText)
                    }
                return true
            }
        }
    }

    val viewClient = remember(onCanGoBackChange, monetStylesheet, zashboardMonetEnabled) {
        object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                if (zashboardMonetEnabled && isKsuColorsStylesheet(request?.url)) {
                    return ksuColorsResponse(monetStylesheet)
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val requestUrl = request?.url?.toString().orEmpty()
                if (requestUrl.isBlank()) return false
                val scheme = request?.url?.scheme.orEmpty().lowercase()
                return when (scheme) {
                    "http", "https", "about", "data", "blob", "javascript" -> false
                    else -> {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, request?.url))
                        }.isSuccess
                    }
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                onErrorChange(null)
                onLoadingChange(true)
                if (!hideUntilCommitVisible) {
                    contentVisible = true
                }
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                contentVisible = true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                contentVisible = true
                if (clearHistoryAfterNextPageFinished) {
                    runCatching { view?.clearHistory() }
                    clearHistoryAfterNextPageFinished = false
                }
                onErrorChange(null)
                onLoadingChange(false)
                onCanGoBackChange?.invoke(view?.canGoBack() == true)
                runCatching { cookieManager.flush() }

                if (!zashboardMonetEnabled) {
                    view?.evaluateJavascript(detectZashboardJs(zashboardDetectionToken), null)
                }

                view?.evaluateJavascript(
                    """
                    (function(){
                      if (window.__boxDownloadHookInstalled) return;
                      window.__boxDownloadHookInstalled = true;
                      function guessMimeFromName(name) {
                        try {
                          var ext = (name || '').split('.').pop().toLowerCase();
                          if (ext === 'json') return 'application/json';
                          if (ext === 'txt' || ext === 'log') return 'text/plain';
                          if (ext === 'yaml' || ext === 'yml') return 'application/yaml';
                        } catch(e) {}
                        return '';
                      }
                      function sniffMimeFromText(text) {
                        try {
                          var sample = (text || '').trim();
                          if (!sample) return '';
                          if (sample[0] === '{' || sample[0] === '[') return 'application/json';
                        } catch(e) {}
                        return '';
                      }
                      async function readAsBase64AndMimeFromUrl(href) {
                        if (href.startsWith('data:')) {
                          try {
                            var comma = href.indexOf(',');
                            var meta = href.substring(5, comma > 0 ? comma : href.length);
                            var mime = meta.split(';')[0] || '';
                            var b64 = comma > 0 ? href.substring(comma + 1) : '';
                            return { b64: b64, mime: mime };
                          } catch(e) {
                            return { b64: '', mime: '' };
                          }
                        }
                        const response = await fetch(href);
                        const blob = await response.blob();
                        var mime = (blob && blob.type) ? blob.type : '';
                        var b64 = await new Promise(function(resolve, reject){
                          const reader = new FileReader();
                          reader.onloadend = function(){
                            try {
                              var value = reader.result || '';
                              var idx = value.indexOf(',');
                              resolve(idx >= 0 ? value.substring(idx + 1) : value);
                            } catch(e) { reject(e); }
                          };
                          reader.onerror = reject;
                          reader.readAsDataURL(blob);
                        });
                        if (!mime) {
                          try {
                            var text = await blob.text();
                            mime = sniffMimeFromText(text);
                          } catch(e) {}
                        }
                        return { b64: b64, mime: mime };
                      }
                      const originalClick = HTMLAnchorElement.prototype.click;
                      HTMLAnchorElement.prototype.click = function(){
                        try {
                          var downloadName = this.getAttribute('download') || '';
                          var href = this.getAttribute('href') || this.href || '';
                          if (downloadName && (href.startsWith('blob:') || href.startsWith('data:'))) {
                            (async () => {
                              try {
                                var info = await readAsBase64AndMimeFromUrl(href);
                                var mime = info.mime || guessMimeFromName(downloadName) || 'application/octet-stream';
                                var b64 = info.b64 || '';
                                if (window.BoxAndroid && window.BoxAndroid.saveBase64File) {
                                  window.BoxAndroid.saveBase64File(downloadName, mime, b64);
                                }
                              } catch(e) {}
                            })();
                            return;
                          }
                        } catch(e) {}
                        return originalClick.apply(this, arguments);
                      };
                    })();
                    """.trimIndent(),
                    null
                )
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    onLoadingChange(false)
                    onErrorChange(error?.description?.toString()?.ifBlank { null })
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame == true) {
                    onLoadingChange(false)
                    errorResponse?.statusCode?.let { onErrorChange("HTTP $it") }
                }
            }
        }
    }

    key(isDark, sessionNonce, monetStylesheet, zashboardMonetEnabled) {
        WebViewHostSurface(
            isDark = isDark,
            modifier = modifier
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    WebView(webViewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        overScrollMode = View.OVER_SCROLL_NEVER

                        setOnTouchListener { view, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN,
                                MotionEvent.ACTION_MOVE -> view.parent?.requestDisallowInterceptTouchEvent(true)
                                MotionEvent.ACTION_UP,
                                MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            false
                        }

                        cookieManager.setAcceptCookie(true)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            cookieManager.setAcceptThirdPartyCookies(this, true)
                        }

                        addJavascriptInterface(jsBridge, "BoxAndroid")
                        if (zashboardMonetEnabled) {
                            addJavascriptInterface(ZashboardKsuBridge(), "ksu")
                        }

                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        settings.allowFileAccess = true
                        settings.allowContentAccess = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(true)
                        settings.blockNetworkLoads = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.loadsImagesAutomatically = true
                        settings.mediaPlaybackRequiresUserGesture = false

                        webViewClient = viewClient
                        webChromeClient = chromeClient

                        setDownloadListener { downloadUrl, userAgent, contentDisposition, mimeType, _ ->
                            if (downloadUrl.startsWith("blob:") || downloadUrl.startsWith("data:")) {
                                return@setDownloadListener
                            }

                            val fileName = URLUtil.guessFileName(downloadUrl, contentDisposition, mimeType)
                            val finalMimeType = mimeType?.ifBlank { "application/octet-stream" }
                                ?: "application/octet-stream"
                            val cookie = CookieManager.getInstance().getCookie(downloadUrl)

                            pendingHttpDownload = PendingHttpDownload(
                                url = downloadUrl,
                                fileName = fileName,
                                mimeType = finalMimeType,
                                userAgent = userAgent ?: "",
                                cookie = cookie,
                                referer = normalizedUrl
                            )

                            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = finalMimeType
                                putExtra(Intent.EXTRA_TITLE, fileName)
                            }
                            Handler(Looper.getMainLooper()).post {
                                runCatching { saveFileLauncher.launch(intent) }
                                    .onFailure { onErrorChange(openSaveDialogFailedText) }
                            }
                        }

                        applyOpaqueWebSurface(isDark)

                        loadUrl(normalizedUrl)
                        tag = WebViewContentTag(
                            reloadKey = refreshNonce,
                            clearDataKey = clearCacheNonce,
                            url = normalizedUrl,
                            backRequestKey = backRequestNonce
                        )
                    }
                },
                update = { webView ->
                    if (hideUntilCommitVisible) {
                        webView.alpha = if (contentVisible) 1f else 0f
                        webView.visibility = if (contentVisible) WebView.VISIBLE else WebView.INVISIBLE
                    } else {
                        webView.alpha = 1f
                        webView.visibility = WebView.VISIBLE
                    }

                    val lastTag = webView.tag as? WebViewContentTag
                    val urlChanged = lastTag?.url != normalizedUrl
                    val refreshChanged = lastTag?.reloadKey != refreshNonce
                    val clearChanged = lastTag?.clearDataKey != clearCacheNonce
                    val backChanged = lastTag?.backRequestKey != backRequestNonce

                    webView.applyOpaqueWebSurface(isDark)

                    when {
                        urlChanged -> {
                            contentVisible = !hideUntilCommitVisible
                            onTitleChange(null)
                            if (resetHistoryOnUrlChange) {
                                clearHistoryAfterNextPageFinished = true
                                onCanGoBackChange?.invoke(false)
                            }
                            webView.loadUrl(normalizedUrl)
                        }

                        clearChanged -> {
                            contentVisible = !hideUntilCommitVisible
                            onTitleChange(null)
                            clearCurrentWebViewData(webView.context, webView) {
                                runCatching { webView.evaluateJavascript(ClearSiteDataJs, null) }
                                runCatching { webView.loadUrl(normalizedUrl) }
                            }
                        }

                        refreshChanged -> {
                            contentVisible = !hideUntilCommitVisible
                            webView.reload()
                        }

                        backChanged -> {
                            if (webView.canGoBack()) {
                                webView.goBack()
                            }
                            onCanGoBackChange?.invoke(webView.canGoBack())
                        }
                    }

                    webView.tag = WebViewContentTag(
                        reloadKey = refreshNonce,
                        clearDataKey = clearCacheNonce,
                        url = normalizedUrl,
                        backRequestKey = backRequestNonce
                    )
                }
            )
        }
    }
}
