package com.example.ui.game

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import android.view.ViewGroup
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.GameBackdropMidnight

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GameHubScreen(
    initialLanguage: AppLanguage,
    onLanguageChanged: (AppLanguage) -> Unit,
    onBackClick: () -> Unit
) {
    val view = LocalView.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestOnLanguageChanged by rememberUpdatedState(onLanguageChanged)
    val latestOnBackClick by rememberUpdatedState(onBackClick)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars ?: true
        val prevLightNav = controller?.isAppearanceLightNavigationBars ?: true
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLightStatus
            controller?.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                removeJavascriptInterface("AndroidGameBridge")
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    BackHandler {
        val webView = webViewRef
        if (webView == null) {
            latestOnBackClick()
        } else {
            webView.evaluateJavascript(
                "(window.handleAndroidBack ? window.handleAndroidBack() : 'exit')"
            ) { result ->
                if (result == "\"exit\"" || result == "null" || result.isNullOrBlank()) {
                    latestOnBackClick()
                }
            }
        }
    }

    val startLang = remember { initialLanguage.code.lowercase() }
    val assetUrl = remember(startLang) {
        "file:///android_asset/igo_play_together.html?lang=$startLang"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GameBackdropMidnight)
            .systemBarsPadding()
            .imePadding()
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_hub_webview"),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(GameBackdropMidnight.toArgb())
                    overScrollMode = android.view.View.OVER_SCROLL_NEVER

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        allowFileAccess = true
                        allowContentAccess = false
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        builtInZoomControls = false
                        displayZoomControls = false
                    }

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            return !url.startsWith("file:///android_asset/")
                        }
                    }

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun exitGame() {
                                mainHandler.post { latestOnBackClick() }
                            }

                            @JavascriptInterface
                            fun onLanguageChanged(langCode: String) {
                                mainHandler.post {
                                    latestOnLanguageChanged(AppLanguage.fromCode(langCode))
                                }
                            }
                        },
                        "AndroidGameBridge"
                    )

                    loadUrl(assetUrl)
                    webViewRef = this
                }
            }
        )
    }
}
