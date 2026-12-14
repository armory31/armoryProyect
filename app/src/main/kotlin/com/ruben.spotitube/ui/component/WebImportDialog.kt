/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import android.annotation.SuppressLint
import android.app.Dialog as AndroidDialog
import android.content.Intent
import android.net.Uri
import android.os.Message
import android.util.Base64
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ruben.spotitube.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

private class CsvJavascriptBridge(
    private val onBlobResult: (base64Data: String, fileName: String, mimeType: String, errorMsg: String) -> Unit
) {
    @JavascriptInterface
    fun onBlobCaptured(base64Data: String, fileName: String, mimeType: String, errorMsg: String) {
        onBlobResult(base64Data, fileName, mimeType, errorMsg)
    }
}

private fun sanitizeCsvFileName(rawName: String?): String {
    if (rawName.isNullOrBlank()) return "Playlist CSV"
    val clean = rawName
        .replace("\\", "")
        .replace("/", "")
        .replace("..", "")
        .replace(Regex("[\\x00-\\x1F]"), "")
        .trim()
    return clean.ifEmpty { "Playlist CSV" }
}

private const val BLOB_INTERCEPTOR_SCRIPT = """
(function() {
    if (window.__csvBlobInterceptorInjected) return;
    window.__csvBlobInterceptorInjected = true;

    window.__blobStore = window.__blobStore || {};
    window.__downloadNames = window.__downloadNames || {};

    const origCreate = URL.createObjectURL;
    URL.createObjectURL = function(blob) {
        const url = origCreate.apply(this, arguments);
        if (blob) {
            window.__blobStore[url] = blob;
        }
        return url;
    };

    function trackAnchor(target) {
        if (!target) return;
        let el = target;
        while (el && el !== document) {
            if (el.tagName === 'A' || el.hasAttribute('download')) {
                const dName = el.getAttribute('download') || el.download || "";
                const href = el.href || el.getAttribute('href') || "";
                if (dName && href) {
                    window.__downloadNames[href] = dName;
                }
                break;
            }
            el = el.parentElement;
        }
    }

    document.addEventListener('click', function(e) {
        trackAnchor(e.target);
    }, true);

    const origClick = HTMLAnchorElement.prototype.click;
    HTMLAnchorElement.prototype.click = function() {
        const dName = this.getAttribute('download') || this.download || "";
        const href = this.href || this.getAttribute('href') || "";
        if (dName && href) {
            window.__downloadNames[href] = dName;
        }
        return origClick.apply(this, arguments);
    };

    const origDispatch = HTMLAnchorElement.prototype.dispatchEvent;
    HTMLAnchorElement.prototype.dispatchEvent = function(event) {
        if (event && event.type === 'click') {
            const dName = this.getAttribute('download') || this.download || "";
            const href = this.href || this.getAttribute('href') || "";
            if (dName && href) {
                window.__downloadNames[href] = dName;
            }
        }
        return origDispatch.apply(this, arguments);
    };

    function readBlobAsBase64(url) {
        const blob = window.__blobStore[url];
        const fileName = (window.__downloadNames && window.__downloadNames[url]) || "";

        if (!blob) {
            if (window.AndroidDownload && window.AndroidDownload.onBlobCaptured) {
                window.AndroidDownload.onBlobCaptured("", fileName, "", "BLOB_NOT_FOUND");
            }
            return;
        }

        if (blob.size && blob.size > 10 * 1024 * 1024) {
            if (window.AndroidDownload && window.AndroidDownload.onBlobCaptured) {
                window.AndroidDownload.onBlobCaptured("", fileName, blob.type || "", "FILE_TOO_LARGE");
            }
            return;
        }

        const reader = new FileReader();
        reader.onloadend = function() {
            const base64data = reader.result ? reader.result.split(',')[1] : '';
            if (window.AndroidDownload && window.AndroidDownload.onBlobCaptured) {
                window.AndroidDownload.onBlobCaptured(base64data || '', fileName, blob.type || "", '');
            }
        };
        reader.onerror = function(e) {
            if (window.AndroidDownload && window.AndroidDownload.onBlobCaptured) {
                window.AndroidDownload.onBlobCaptured('', fileName, blob.type || "", 'BLOB_READ_ERROR: ' + e);
            }
        };
        reader.readAsDataURL(blob);
    }

    window.readBlobAsBase64 = readBlobAsBase64;
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebImportDialog(
    initialUrl: String = "https://www.tunemymusic.com",
    onDismiss: () -> Unit,
    onCsvCaptured: (uri: Uri, fileName: String) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var loadingProgress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }

    val hasCaptured = remember { AtomicBoolean(false) }
    val awaitingBlob = remember { AtomicBoolean(false) }
    val popupDialogsMap = remember { mutableMapOf<WebView, AndroidDialog>() }

    val emptyDataStr = stringResource(R.string.empty_data)
    val webImportProcessErrorFormat = stringResource(R.string.web_import_download_process_error)
    val webImportInvalidCsvStr = stringResource(R.string.web_import_invalid_csv_error)
    val webImportFileTooLargeStr = stringResource(R.string.web_import_file_too_large_error)
    val webImportCsvDecodeErrorFormat = stringResource(R.string.web_import_csv_decode_error)
    val webImportWebCaptureErrorStr = stringResource(R.string.web_import_web_capture_error)
    val webImportScriptEvalErrorFormat = stringResource(R.string.web_import_script_eval_error)
    val webImportBlobNotFoundStr = stringResource(R.string.web_import_blob_not_found_error)
    val webImportBlobReadErrorFormat = stringResource(R.string.web_import_blob_read_error)
    val csvCaptureErrorFormat = stringResource(R.string.csv_capture_error)
    val invalidHttpResponseFormat = stringResource(R.string.invalid_http_response)
    val backStr = stringResource(R.string.back)
    val openInExternalBrowserStr = stringResource(R.string.open_in_external_browser)
    val closeStr = stringResource(R.string.close_dialog)
    val googleLoginNoticeStr = stringResource(R.string.google_login_notice)

    fun closeAllPopups() {
        popupDialogsMap.values.toList().forEach { runCatching { it.dismiss() } }
        popupDialogsMap.clear()
    }

    fun handleBlobResult(base64Data: String, fileName: String, mimeType: String, errorMsg: String) {
        if (!awaitingBlob.compareAndSet(true, false)) return

        if (errorMsg.isNotEmpty() || base64Data.isEmpty()) {
            hasCaptured.set(false)
            val translatedError = when {
                errorMsg == "BLOB_NOT_FOUND" -> webImportBlobNotFoundStr
                errorMsg == "FILE_TOO_LARGE" -> webImportFileTooLargeStr
                errorMsg.startsWith("BLOB_READ_ERROR") -> {
                    val detail = errorMsg.removePrefix("BLOB_READ_ERROR:").trim()
                    String.format(webImportBlobReadErrorFormat, detail)
                }
                else -> String.format(webImportProcessErrorFormat, errorMsg.ifEmpty { emptyDataStr })
            }
            coroutineScope.launch(Dispatchers.Main) {
                Toast.makeText(context, translatedError, Toast.LENGTH_SHORT).show()
            }
            return
        }

        val safeName = sanitizeCsvFileName(fileName)
        val isCsvMime = mimeType.contains("csv", ignoreCase = true) ||
                        mimeType.contains("vnd.ms-excel", ignoreCase = true) ||
                        mimeType.contains("comma-separated-values", ignoreCase = true)
        val isCsvExt = safeName.endsWith(".csv", ignoreCase = true)

        if (!isCsvMime && !isCsvExt) {
            hasCaptured.set(false)
            coroutineScope.launch(Dispatchers.Main) {
                Toast.makeText(context, webImportInvalidCsvStr, Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (base64Data.length > 14 * 1024 * 1024) {
            hasCaptured.set(false)
            coroutineScope.launch(Dispatchers.Main) {
                Toast.makeText(context, webImportFileTooLargeStr, Toast.LENGTH_SHORT).show()
            }
            return
        }

        try {
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            if (bytes.size > 10 * 1024 * 1024) {
                hasCaptured.set(false)
                coroutineScope.launch(Dispatchers.Main) {
                    Toast.makeText(context, webImportFileTooLargeStr, Toast.LENGTH_SHORT).show()
                }
                return
            }
            val tempFile = File(context.cacheDir, "web_import_${System.currentTimeMillis()}_$safeName")
            tempFile.writeBytes(bytes)
            coroutineScope.launch(Dispatchers.Main) {
                closeAllPopups()
                onCsvCaptured(Uri.fromFile(tempFile), safeName)
            }
        } catch (e: Exception) {
            hasCaptured.set(false)
            coroutineScope.launch(Dispatchers.Main) {
                Toast.makeText(context, String.format(webImportCsvDecodeErrorFormat, e.message.orEmpty()), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun configureWebViewSettings(wv: WebView, isPopup: Boolean = false) {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(wv, true)

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
        }

        wv.addJavascriptInterface(
            CsvJavascriptBridge(onBlobResult = ::handleBlobResult),
            "AndroidDownload"
        )

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                if (!url.startsWith("http://") && !url.startsWith("https://") &&
                    !url.startsWith("blob:") && !url.startsWith("data:") &&
                    !url.startsWith("about:")
                ) {
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!isPopup) {
                    currentUrl = url ?: initialUrl
                    isLoading = true
                }
                view?.evaluateJavascript(BLOB_INTERCEPTOR_SCRIPT, null)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (!isPopup) {
                    isLoading = false
                }
                view?.evaluateJavascript(BLOB_INTERCEPTOR_SCRIPT, null)
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (!isPopup) {
                    loadingProgress = newProgress / 100f
                    if (newProgress == 100) {
                        isLoading = false
                    }
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val popupContext = view?.context ?: return false
                val popupWebView = WebView(popupContext)
                configureWebViewSettings(popupWebView, isPopup = true)

                val popupDialog = AndroidDialog(popupContext, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                popupDialog.setContentView(popupWebView)
                popupDialog.setOnDismissListener {
                    popupDialogsMap.remove(popupWebView)
                    popupWebView.destroy()
                }
                popupDialogsMap[popupWebView] = popupDialog
                popupDialog.show()

                transport.webView = popupWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onCloseWindow(window: WebView?) {
                if (window != null) {
                    popupDialogsMap[window]?.dismiss()
                }
            }
        }

        wv.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            if (!hasCaptured.compareAndSet(false, true)) return@setDownloadListener

            if (url.startsWith("blob:")) {
                awaitingBlob.set(true)
                coroutineScope.launch(Dispatchers.Main) {
                    try {
                        val js = "(function(){ if (typeof window.readBlobAsBase64 === 'function') { window.readBlobAsBase64('$url'); return 'OK'; } return 'NO_FUNC'; })();"
                        wv.evaluateJavascript(js) { res ->
                            if (res == null || res.contains("NO_FUNC") || res == "null") {
                                if (awaitingBlob.compareAndSet(true, false)) {
                                    hasCaptured.set(false)
                                    Toast.makeText(context, webImportWebCaptureErrorStr, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        if (awaitingBlob.compareAndSet(true, false)) {
                            hasCaptured.set(false)
                            Toast.makeText(context, String.format(webImportScriptEvalErrorFormat, e.message.orEmpty()), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                return@setDownloadListener
            }

            val guessedName = URLUtil.guessFileName(url, contentDisposition, mimetype)
            val isCsvMime = mimetype?.contains("csv", ignoreCase = true) == true ||
                            mimetype?.contains("vnd.ms-excel", ignoreCase = true) == true ||
                            mimetype?.contains("comma-separated-values", ignoreCase = true) == true
            val isCsvExt = guessedName.endsWith(".csv", ignoreCase = true) ||
                           url.endsWith(".csv", ignoreCase = true)

            if (!isCsvMime && !isCsvExt) {
                hasCaptured.set(false)
                coroutineScope.launch(Dispatchers.Main) {
                    Toast.makeText(context, webImportInvalidCsvStr, Toast.LENGTH_SHORT).show()
                }
                return@setDownloadListener
            }

            val safeName = sanitizeCsvFileName(guessedName)

            coroutineScope.launch(Dispatchers.IO) {
                try {
                    when {
                        url.startsWith("data:") -> {
                            val dataPart = url.substringAfter(",")
                            val header = url.substringBefore(",")
                            val bytes = if (header.contains(";base64", ignoreCase = true)) {
                                Base64.decode(dataPart, Base64.DEFAULT)
                            } else {
                                Uri.decode(dataPart).toByteArray(Charsets.UTF_8)
                            }
                            if (bytes.size > 10 * 1024 * 1024) {
                                throw IllegalArgumentException(webImportFileTooLargeStr)
                            }
                            val tempFile = File(context.cacheDir, "web_import_${System.currentTimeMillis()}_$safeName")
                            tempFile.writeBytes(bytes)
                            withContext(Dispatchers.Main) {
                                closeAllPopups()
                                onCsvCaptured(Uri.fromFile(tempFile), safeName)
                            }
                        }
                        else -> {
                            var tempFile: File? = null
                            var conn: HttpURLConnection? = null
                            try {
                                val cookies = CookieManager.getInstance().getCookie(url)
                                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                                    requestMethod = "GET"
                                    if (!cookies.isNullOrEmpty()) setRequestProperty("Cookie", cookies)
                                    if (!userAgent.isNullOrEmpty()) setRequestProperty("User-Agent", userAgent)
                                    if (currentUrl.isNotEmpty()) setRequestProperty("Referer", currentUrl)
                                    connectTimeout = 15000
                                    readTimeout = 15000
                                }
                                conn.connect()
                                if (conn.responseCode in 200..299) {
                                    val fileToSave = File(context.cacheDir, "web_import_${System.currentTimeMillis()}_$safeName")
                                    tempFile = fileToSave
                                    conn.inputStream.use { inputStream ->
                                        fileToSave.outputStream().use { output ->
                                            val buffer = ByteArray(8192)
                                            var bytesRead: Int
                                            var totalRead = 0L
                                            val maxBytes = 10 * 1024 * 1024
                                            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                                                totalRead += bytesRead
                                                if (totalRead > maxBytes) {
                                                    throw IllegalArgumentException(webImportFileTooLargeStr)
                                                }
                                                output.write(buffer, 0, bytesRead)
                                            }
                                        }
                                    }
                                    withContext(Dispatchers.Main) {
                                        closeAllPopups()
                                        onCsvCaptured(Uri.fromFile(fileToSave), safeName)
                                    }
                                } else {
                                    throw IOException(String.format(invalidHttpResponseFormat, conn.responseCode))
                                }
                            } catch (e: Exception) {
                                tempFile?.delete()
                                throw e
                            } finally {
                                conn?.disconnect()
                            }
                        }
                    }
                } catch (e: Exception) {
                    hasCaptured.set(false)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, String.format(csvCaptureErrorFormat, e.message.orEmpty()), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = {
            closeAllPopups()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler {
            val wv = webViewInstance
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                closeAllPopups()
                onDismiss()
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = ArmoryDialogDefaults.containerColor
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ArmoryDialogDefaults.webImportHeaderPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val wv = webViewInstance
                            if (wv != null && wv.canGoBack()) {
                                wv.goBack()
                            } else {
                                closeAllPopups()
                                onDismiss()
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = backStr
                        )
                    }

                    Text(
                        text = stringResource(R.string.import_from_web),
                        style = ArmoryDialogDefaults.webImportTitleStyle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))
                                context.startActivity(intent)
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.link),
                            contentDescription = openInExternalBrowserStr
                        )
                    }

                    IconButton(
                        onClick = {
                            closeAllPopups()
                            onDismiss()
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = closeStr
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ArmoryDialogDefaults.webImportNoticeBackground)
                        .padding(ArmoryDialogDefaults.webImportNoticePadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = googleLoginNoticeStr,
                        style = ArmoryDialogDefaults.webImportNoticeStyle,
                        color = ArmoryDialogDefaults.secondaryTextColor,
                        fontSize = ArmoryDialogDefaults.webImportNoticeFontSize,
                        lineHeight = ArmoryDialogDefaults.webImportNoticeLineHeight
                    )
                }

                if (isLoading) {
                    LinearProgressIndicator(
                        progress = { loadingProgress.coerceIn(0f, 1f) },
                        color = ArmoryDialogDefaults.progressIndicatorColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ArmoryDialogDefaults.webImportProgressBarHeight),
                    )
                } else {
                    Spacer(modifier = Modifier.height(ArmoryDialogDefaults.webImportProgressBarHeight))
                }

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            configureWebViewSettings(this)
                            webViewInstance = this
                            loadUrl(initialUrl)
                        }
                    },
                    onRelease = { webView ->
                        closeAllPopups()
                        webView.destroy()
                        webViewInstance = null
                    },
                    update = { _ -> },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}
