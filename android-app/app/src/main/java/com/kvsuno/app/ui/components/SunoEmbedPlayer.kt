package com.kvsuno.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.kvsuno.app.player.PlayerManager

/**
 * Shared singleton WebView pool + JS playback bridge for Suno's official embed player
 * (https://suno.com/embed/<id>). Keeps Suno's embed alive offscreen while driving the
 * native KV Suno Player UI (full-bleed cover art, Play/Pause, Seek bar, MiniPlayer).
 */
object SunoEmbedWebViewPool {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var webView: WebView? = null

    @Volatile
    private var loadedTrackId: String? = null

    @Volatile
    private var pendingTrackId: String? = null

    @Volatile
    private var pendingAutoPlay: Boolean = false

    private class SunoJsBridge {
        @JavascriptInterface
        fun onState(isPlaying: Boolean, positionMs: Long, durationMs: Long, isReady: Boolean) {
            mainHandler.post {
                PlayerManager.onEmbedPlaybackState(isPlaying, positionMs, durationMs, isReady)
            }
        }

        @JavascriptInterface
        fun onEnded(trackId: String) {
            mainHandler.post {
                PlayerManager.onEmbedTrackEnded(trackId)
            }
        }
    }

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
            addJavascriptInterface(SunoJsBridge(), "KVSunoBridge")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val host = uri.host.orEmpty().lowercase()
                    if (host == "suno.com" || host.endsWith(".suno.com") || host.endsWith(".suno.ai")) {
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

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (view != null && url != null && url.contains("suno.com/embed/")) {
                        injectControllerJs(view, loadedTrackId.orEmpty(), pendingAutoPlay)
                    }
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

    private fun injectControllerJs(view: WebView, trackId: String, autoPlay: Boolean) {
        val safeId = trackId.replace("'", "")
        val autoJs = if (autoPlay) "true" else "false"
        val js = """
            (function() {
              window.__kvTrackId = '$safeId';
              window.__kvWantPlay = $autoJs;
              window.__kvEndedSent = false;
              window.__kvLastClickMs = window.__kvLastClickMs || 0;
              window.__kvAutoTicks = 0;

              window.__kvGetAudio = function() {
                return document.querySelector('audio');
              };

              window.__kvClickEmbedButton = function() {
                var btn = document.querySelector('button.hxc-btn-base') || document.querySelector('button');
                if (btn) {
                  window.__kvLastClickMs = Date.now();
                  btn.click();
                  return true;
                }
                return false;
              };

              window.__kvPlay = function() {
                window.__kvWantPlay = true;
                var a = window.__kvGetAudio();
                var src = (a && (a.currentSrc || a.src)) || '';
                if (a && src && src.indexOf('/api/forbidden') === -1 && a.readyState >= 2) {
                  var p = a.play();
                  if (p && typeof p.catch === 'function') {
                    p.catch(function() { window.__kvClickEmbedButton(); });
                  }
                  return;
                }
                if (Date.now() - (window.__kvLastClickMs || 0) > 2500) {
                  window.__kvClickEmbedButton();
                }
              };

              window.__kvPause = function() {
                window.__kvWantPlay = false;
                var a = window.__kvGetAudio();
                if (a && !a.paused) {
                  a.pause();
                } else if (a && a.paused) {
                  return;
                } else {
                  window.__kvClickEmbedButton();
                }
              };

              window.__kvToggle = function() {
                var a = window.__kvGetAudio();
                if (a && !a.paused && !a.ended) {
                  window.__kvPause();
                } else {
                  window.__kvPlay();
                }
              };

              window.__kvSeek = function(sec) {
                var a = window.__kvGetAudio();
                if (!a) return;
                var dur = isFinite(a.duration) && a.duration > 0 ? a.duration : 0;
                var target = Math.max(0, Number(sec) || 0);
                if (dur > 0) target = Math.min(target, dur);
                a.currentTime = target;
              };

              if (window.__kvPollTimer) {
                clearInterval(window.__kvPollTimer);
              }
              window.__kvPollTimer = setInterval(function() {
                var a = window.__kvGetAudio();
                if (a && !a.__kvEndedHooked) {
                  a.__kvEndedHooked = true;
                  a.addEventListener('ended', function() {
                    if (!window.__kvEndedSent) {
                      window.__kvEndedSent = true;
                      if (window.KVSunoBridge && typeof window.KVSunoBridge.onEnded === 'function') {
                        window.KVSunoBridge.onEnded(window.__kvTrackId || '');
                      }
                    }
                  });
                }

                var src = (a && (a.currentSrc || a.src)) || '';
                var ready = !!(a && src && src.indexOf('/api/forbidden') === -1 && a.readyState >= 1);
                var playing = !!(a && !a.paused && !a.ended);
                var posMs = a ? Math.round((a.currentTime || 0) * 1000) : 0;
                var durMs = (a && isFinite(a.duration) && a.duration > 0) ? Math.round(a.duration * 1000) : 0;

                if (playing) {
                  window.__kvEndedSent = false;
                } else if (window.__kvWantPlay && window.__kvAutoTicks < 48) {
                  window.__kvAutoTicks++;
                  if (Date.now() - (window.__kvLastClickMs || 0) > 2500) {
                    if (ready && a.readyState >= 2) {
                      var pr = a.play();
                      if (pr && typeof pr.catch === 'function') {
                        pr.catch(function() { window.__kvClickEmbedButton(); });
                      }
                      window.__kvLastClickMs = Date.now();
                    } else {
                      window.__kvClickEmbedButton();
                    }
                  }
                }

                if (window.KVSunoBridge && typeof window.KVSunoBridge.onState === 'function') {
                  window.KVSunoBridge.onState(playing, posMs, durMs, ready);
                }
              }, 250);
            })();
        """.trimIndent()
        view.evaluateJavascript(js, null)
    }

    fun attachTo(holder: FrameLayout, trackId: String) {
        val wv = obtain(holder.context)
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
        val targetId = pendingTrackId ?: trackId
        if (targetId.isNotBlank() && loadedTrackId != targetId) {
            loadedTrackId = targetId
            pendingTrackId = null
            wv.onResume()
            wv.loadUrl("https://suno.com/embed/${Uri.encode(targetId)}")
        } else {
            wv.onResume()
        }
    }

    fun loadTrack(trackId: String, autoPlay: Boolean = true) {
        pendingAutoPlay = autoPlay
        val wv = webView
        if (wv == null) {
            pendingTrackId = trackId
            return
        }
        if (loadedTrackId == trackId) {
            if (autoPlay) play()
            return
        }
        loadedTrackId = trackId
        pendingTrackId = null
        mainHandler.post {
            wv.onResume()
            wv.loadUrl("https://suno.com/embed/${Uri.encode(trackId)}")
        }
    }

    fun play() {
        pendingAutoPlay = true
        mainHandler.post {
            webView?.evaluateJavascript("window.__kvPlay && window.__kvPlay();", null)
        }
    }

    fun pause() {
        pendingAutoPlay = false
        mainHandler.post {
            webView?.evaluateJavascript("window.__kvPause && window.__kvPause();", null)
        }
    }

    fun togglePlayPause() {
        pendingAutoPlay = !pendingAutoPlay
        mainHandler.post {
            webView?.evaluateJavascript("window.__kvToggle && window.__kvToggle();", null)
        }
    }

    fun seekTo(positionMs: Long) {
        val sec = (positionMs.coerceAtLeast(0L) / 1000.0)
        mainHandler.post {
            webView?.evaluateJavascript("window.__kvSeek && window.__kvSeek($sec);", null)
        }
    }

    fun stopAndClear() {
        loadedTrackId = null
        pendingTrackId = null
        pendingAutoPlay = false
        mainHandler.post {
            webView?.let { wv ->
                runCatching {
                    wv.evaluateJavascript("if (window.__kvPollTimer) clearInterval(window.__kvPollTimer); window.__kvPause && window.__kvPause();", null)
                    wv.loadUrl("about:blank")
                    wv.onPause()
                }
            }
        }
    }
}

@Composable
fun SunoEmbedPlayerHost(
    trackId: String,
    modifier: Modifier = Modifier
) {
    val holderRef = remember { arrayOfNulls<FrameLayout>(1) }

    AndroidView(
        factory = { ctx ->
            FrameLayout(ctx).apply {
                setBackgroundColor(Color.parseColor("#0A110D"))
                holderRef[0] = this
                SunoEmbedWebViewPool.attachTo(this, trackId)
            }
        },
        update = { holder ->
            holderRef[0] = holder
            SunoEmbedWebViewPool.attachTo(holder, trackId)
        },
        modifier = modifier
    )
}
