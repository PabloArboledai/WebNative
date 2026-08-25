package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.util.AdBlockEngine

val DESKTOP_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TurboWebView(
    url: String,
    modifier: Modifier = Modifier,
    isDesktopMode: Boolean = false,
    isAdBlockEnabled: Boolean = true,
    isHardwareBoostEnabled: Boolean = true,
    isOledBlackMode: Boolean = false,
    customCss: String = "",
    customJs: String = "",
    onProgressChange: (Float) -> Unit = {},
    onTitleChange: (String) -> Unit = {},
    onFaviconChange: (Bitmap?) -> Unit = {},
    onBlockedAdCountChange: (Int) -> Unit = {},
    onWebViewCreated: (WebView) -> Unit = {},
    onCustomViewShow: ((View, WebChromeClient.CustomViewCallback) -> Unit)? = null,
    onCustomViewHide: (() -> Unit)? = null,
    onFileChooser: ((ValueCallback<Array<Uri>>?, WebChromeClient.FileChooserParams?) -> Boolean)? = null
) {
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var blockedAdsCounter by remember { mutableStateOf(0) }

    // Back handling inside the webview
    val canGoBack = webViewInstance?.canGoBack() == true
    BackHandler(enabled = canGoBack) {
        webViewInstance?.goBack()
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )

                    // Hardware Acceleration & Rendering Boost
                    if (isHardwareBoostEnabled) {
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    }

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        allowFileAccess = true
                        allowContentAccess = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mediaPlaybackRequiresUserGesture = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

                        userAgentString = if (isDesktopMode) {
                            DESKTOP_USER_AGENT
                        } else {
                            userAgentString.replace("; wv", "") // Act like full standalone mobile chrome
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val requestUrl = request?.url?.toString() ?: return null
                            if (isAdBlockEnabled && AdBlockEngine.isAdOrTracker(requestUrl)) {
                                blockedAdsCounter++
                                onBlockedAdCountChange(blockedAdsCounter)
                                return AdBlockEngine.createEmptyResponse()
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            onFaviconChange(favicon)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            // Inject Ad hiding CSS
                            if (isAdBlockEnabled) {
                                view?.evaluateJavascript(AdBlockEngine.getAdHidingCss(), null)
                            }
                            // Inject OLED true dark mode
                            if (isOledBlackMode) {
                                view?.evaluateJavascript(AdBlockEngine.getOledBlackCss(), null)
                            }
                            // Inject user custom CSS
                            if (customCss.isNotBlank()) {
                                val cleanCss = customCss.replace("\n", " ").replace("'", "\\'")
                                val js = """
                                    (function() {
                                        var style = document.createElement('style');
                                        style.innerHTML = '$cleanCss';
                                        document.head.appendChild(style);
                                    })();
                                """.trimIndent()
                                view?.evaluateJavascript(js, null)
                            }
                            // Inject user custom JS
                            if (customJs.isNotBlank()) {
                                view?.evaluateJavascript(customJs, null)
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            onProgressChange(newProgress / 100f)
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            title?.let { onTitleChange(it) }
                        }

                        override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                            onFaviconChange(icon)
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            if (view != null && callback != null && onCustomViewShow != null) {
                                onCustomViewShow(view, callback)
                            } else {
                                super.onShowCustomView(view, callback)
                            }
                        }

                        override fun onHideCustomView() {
                            if (onCustomViewHide != null) {
                                onCustomViewHide()
                            } else {
                                super.onHideCustomView()
                            }
                        }

                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            return onFileChooser?.invoke(filePathCallback, fileChooserParams) ?: false
                        }
                    }

                    loadUrl(url)
                    webViewInstance = this
                    onWebViewCreated(this)
                }
            },
            update = { webView ->
                webViewInstance = webView
                webView.settings.userAgentString = if (isDesktopMode) {
                    DESKTOP_USER_AGENT
                } else {
                    webView.settings.userAgentString.replace("; wv", "")
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewInstance?.destroy()
        }
    }
}
