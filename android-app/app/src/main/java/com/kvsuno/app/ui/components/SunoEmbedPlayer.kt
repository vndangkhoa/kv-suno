package com.kvsuno.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Shared singleton WebView pool for Suno's official embed player (https://suno.com/embed/<id>).
 * Reuses a single WebView across collapsed mini-mode and FullPlayerScreen so audio keeps playing
 * uninterrupted while the user browses other tabs.
 */
object SunoEmbedWebViewPool {

    @Volatile
    private var webView: WebView? = null

    @Volatile
    private var loadedTrackId: String? = null

    @Volatile
    private var activeForegroundHolder: FrameLayout? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun obtain(context: Context): WebView {
        webView?.let { return it }
        val appCtx = context.applicationContext
        val created = WebView(appCtx).apply {
            setBackgroundColor(Color.parseColor("#0A110D"))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                loadWithOverviewMode = true
                useWideViewPort = true
                cacheMode = WebSettings.LOAD_DEFAULT
                userAgentString = userAgentString.replace("; wv", "")
            }
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val host = uri.host.orEmpty().lowercase()
                    if (host == "suno.com" || host.endsWith(".suno.com") || host.endsWith(".suno.ai")) {
                        // Allow in-app playback routes inside the embed container
                        return false
                    }
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        appCtx.startActivity(intent)
                    }
                    return true
                }
            }
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(created, true)
        }
        webView = created
        return created
    }

    fun attachTo(holder: FrameLayout, trackId: String, isForegroundHost: Boolean) {
        val wv = obtain(holder.context)
        if (isForegroundHost) {
            activeForegroundHolder = holder
        } else if (activeForegroundHolder != null && activeForegroundHolder !== holder) {
            // Do not steal the WebView back while FullPlayerScreen is active/animating
            if (loadedTrackId != trackId && trackId.isNotBlank()) {
                loadedTrackId = trackId
                wv.loadUrl("https://suno.com/embed/${Uri.encode(trackId)}")
            }
            return
        }

        if (wv.parent !== holder) {
            (wv.parent as? ViewGroup)?.removeView(wv)
            holder.removeAllViews()
            holder.addView(
                wv,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        if (trackId.isNotBlank() && loadedTrackId != trackId) {
            loadedTrackId = trackId
            wv.loadUrl("https://suno.com/embed/${Uri.encode(trackId)}")
        }
        wv.onResume()
    }

    fun detachFrom(holder: FrameLayout, isForegroundHost: Boolean) {
        if (isForegroundHost && activeForegroundHolder === holder) {
            activeForegroundHolder = null
        }
        val wv = webView ?: return
        if (wv.parent === holder) {
            holder.removeView(wv)
        }
    }

    fun stopAndClear() {
        loadedTrackId = null
        activeForegroundHolder = null
        webView?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            runCatching {
                wv.loadUrl("about:blank")
                wv.onPause()
            }
        }
    }
}

@Composable
fun SunoEmbedPlayerHost(
    trackId: String,
    isForegroundHost: Boolean = true,
    modifier: Modifier = Modifier
) {
    val holderRef = remember { arrayOfNulls<FrameLayout>(1) }

    AndroidView(
        factory = { ctx ->
            FrameLayout(ctx).apply {
                setBackgroundColor(Color.parseColor("#0A110D"))
                holderRef[0] = this
                SunoEmbedWebViewPool.attachTo(this, trackId, isForegroundHost)
            }
        },
        update = { holder ->
            holderRef[0] = holder
            SunoEmbedWebViewPool.attachTo(holder, trackId, isForegroundHost)
        },
        modifier = modifier
    )

    DisposableEffect(isForegroundHost) {
        onDispose {
            holderRef[0]?.let { SunoEmbedWebViewPool.detachFrom(it, isForegroundHost) }
        }
    }
}
