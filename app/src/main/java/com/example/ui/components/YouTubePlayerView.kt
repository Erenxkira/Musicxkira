package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.api.YouTubeApi
import com.example.data.model.Track
import com.example.data.model.YOUTUBE_VIDEO_ID_REGEX

@Immutable
data class YouTubePlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null,
) {
    val effectiveDurationMs: Long
        get() = when {
            durationMs > 0L -> durationMs
            currentTrack != null && currentTrack.durationSeconds > 0 ->
                currentTrack.durationSeconds * 1000L
            else -> 0L
        }
}

class YouTubePlayerController {
    internal var webView: WebView? = null
    internal var isReady: Boolean = false
    internal var loadedVideoId: String? = null

    fun play() {
        runJs("window.kiraPlay && window.kiraPlay();")
    }

    fun pause() {
        runJs("window.kiraPause && window.kiraPause();")
    }

    fun seekToSeconds(seconds: Float) {
        val safe = seconds.coerceAtLeast(0f)
        runJs("window.kiraSeekTo && window.kiraSeekTo($safe);")
    }

    fun loadVideo(videoId: String) {
        if (!YOUTUBE_VIDEO_ID_REGEX.matches(videoId)) return
        loadedVideoId = videoId
        runJs("window.kiraLoadVideo && window.kiraLoadVideo('$videoId');")
    }

    private fun runJs(script: String) {
        val view = webView ?: return
        view.post {
            runCatching { view.evaluateJavascript(script, null) }
        }
    }
}

private class KiraYouTubeJsBridge(
    private val mainHandler: Handler,
    private val onReady: () -> Unit,
    private val onStateChange: (Int) -> Unit,
    private val onProgress: (Long, Long) -> Unit,
    private val onError: (Int) -> Unit,
) {
    @JavascriptInterface
    fun postReady() {
        mainHandler.post { onReady() }
    }

    @JavascriptInterface
    fun postState(state: Int) {
        mainHandler.post { onStateChange(state) }
    }

    @JavascriptInterface
    fun postProgress(currentSec: Double, durationSec: Double) {
        val posMs = (currentSec * 1000.0).toLong().coerceAtLeast(0L)
        val durMs = (durationSec * 1000.0).toLong().coerceAtLeast(0L)
        mainHandler.post { onProgress(posMs, durMs) }
    }

    @JavascriptInterface
    fun postError(errorCode: Int) {
        mainHandler.post { onError(errorCode) }
    }
}

private fun mapYouTubePlayerError(code: Int): String = when (code) {
    2 -> "This YouTube video link appears invalid."
    5 -> "This video can't be played inside the embedded YouTube player."
    100 -> "This video was removed or is set to private."
    101, 150 -> "The video owner disabled embedded playback in other apps."
    else -> "Unable to play this YouTube video (error $code)."
}

private fun buildYouTubeEmbedHtml(initialVideoId: String): String {
    val safeOrigin = YouTubeApi.EMBED_REFERER
    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <meta name="referrer" content="strict-origin-when-cross-origin" />
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background-color: #000000;
              overflow: hidden;
            }
            #player {
              position: absolute;
              top: 0;
              left: 0;
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            var tag = document.createElement('script');
            tag.src = "https://www.youtube.com/iframe_api";
            var firstScriptTag = document.getElementsByTagName('script')[0];
            firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

            var player = null;
            var pendingVideoId = '$initialVideoId';
            var progressTimer = null;

            function startProgressTimer() {
              if (progressTimer) return;
              progressTimer = setInterval(function () {
                if (player && typeof player.getCurrentTime === 'function') {
                  var cur = player.getCurrentTime() || 0;
                  var dur = (typeof player.getDuration === 'function' ? player.getDuration() : 0) || 0;
                  if (window.KiraYT) {
                    window.KiraYT.postProgress(cur, dur);
                  }
                }
              }, 450);
            }

            function stopProgressTimer() {
              if (progressTimer) {
                clearInterval(progressTimer);
                progressTimer = null;
              }
            }

            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                width: '100%',
                height: '100%',
                videoId: pendingVideoId,
                playerVars: {
                  playsinline: 1,
                  autoplay: 1,
                  controls: 1,
                  rel: 0,
                  fs: 1,
                  enablejsapi: 1,
                  modestbranding: 1,
                  origin: '$safeOrigin'
                },
                events: {
                  onReady: function () {
                    if (window.KiraYT) window.KiraYT.postReady();
                    startProgressTimer();
                  },
                  onStateChange: function (event) {
                    if (window.KiraYT) window.KiraYT.postState(event.data);
                    if (event.data === YT.PlayerState.PLAYING) {
                      startProgressTimer();
                    } else if (event.data === YT.PlayerState.PAUSED || event.data === YT.PlayerState.ENDED) {
                      stopProgressTimer();
                    }
                  },
                  onError: function (event) {
                    if (window.KiraYT) window.KiraYT.postError(event.data);
                  }
                }
              });
            }

            window.kiraPlay = function () {
              if (player && typeof player.playVideo === 'function') {
                player.playVideo();
              }
            };

            window.kiraPause = function () {
              if (player && typeof player.pauseVideo === 'function') {
                player.pauseVideo();
              }
            };

            window.kiraSeekTo = function (seconds) {
              if (player && typeof player.seekTo === 'function') {
                player.seekTo(seconds, true);
              }
            };

            window.kiraLoadVideo = function (videoId) {
              pendingVideoId = videoId;
              if (player && typeof player.loadVideoById === 'function') {
                player.loadVideoById(videoId);
              }
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}

/**
 * Official YouTube IFrame Player embedded inside an uncovered, visible WebView (>= 200x200dp)
 * with a valid HTTPS Referer. Never blocks ads, never extracts audio, and pauses immediately
 * whenever the player screen is hidden or the app enters the background.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbedPlayer(
    videoId: String,
    isVisibleAndActive: Boolean,
    controller: YouTubePlayerController,
    onPlaybackStateChange: (isPlaying: Boolean, isBuffering: Boolean) -> Unit,
    onProgressChange: (positionMs: Long, durationMs: Long) -> Unit,
    onVideoEnded: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeVideoId = remember(videoId) {
        videoId.takeIf { YOUTUBE_VIDEO_ID_REGEX.matches(it) }
    }
    if (safeVideoId == null) {
        LaunchedEffect(videoId) {
            onError("Invalid YouTube video ID.")
        }
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Pause immediately if screen hides or app moves to background
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                controller.pause()
                onPlaybackStateChange(false, false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Pause immediately if user switches tab (e.g., Lyrics/Queue) or collapses the video screen
    LaunchedEffect(isVisibleAndActive) {
        if (!isVisibleAndActive) {
            controller.pause()
            onPlaybackStateChange(false, false)
        }
    }

    // Switch video cleanly without recreating the WebView
    LaunchedEffect(safeVideoId, webViewRef) {
        if (controller.isReady && controller.loadedVideoId != safeVideoId) {
            controller.loadVideo(safeVideoId)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.pause()
            controller.webView = null
            controller.isReady = false
            controller.loadedVideoId = null
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("KiraYT")
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(min = 200.dp)
            .height(232.dp) // Guaranteed >= 200x200dp even on narrow 320-360dp phones
            .testTag("youtube_iframe_player"),
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadsImagesAutomatically = true
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                }
                setBackgroundColor(android.graphics.Color.BLACK)
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val url = request?.url ?: return false
                        val host = url.host?.lowercase().orEmpty()
                        val allowed = host.endsWith("youtube.com") ||
                            host.endsWith("youtu.be") ||
                            host.endsWith("youtube-nocookie.com") ||
                            host.endsWith("googlevideo.com") ||
                            host.endsWith("google.com") ||
                            host.endsWith("ytimg.com") ||
                            host.endsWith("kiramusic.app")
                        if (allowed) return false
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url.toString())))
                        }
                        return true
                    }
                }
                addJavascriptInterface(
                    KiraYouTubeJsBridge(
                        mainHandler = mainHandler,
                        onReady = {
                            controller.isReady = true
                            val desired = controller.loadedVideoId
                            if (desired != null && desired != safeVideoId) {
                                controller.loadVideo(desired)
                            }
                        },
                        onStateChange = { state ->
                            when (state) {
                                1 -> onPlaybackStateChange(true, false)   // PLAYING
                                2 -> onPlaybackStateChange(false, false)  // PAUSED
                                3 -> onPlaybackStateChange(false, true)   // BUFFERING
                                0 -> {                                    // ENDED
                                    onPlaybackStateChange(false, false)
                                    onVideoEnded()
                                }
                                -1, 5 -> onPlaybackStateChange(false, false)
                            }
                        },
                        onProgress = onProgressChange,
                        onError = { code ->
                            onPlaybackStateChange(false, false)
                            onError(mapYouTubePlayerError(code))
                        },
                    ),
                    "KiraYT",
                )
                controller.webView = this
                controller.loadedVideoId = safeVideoId
                webViewRef = this
                loadDataWithBaseURL(
                    YouTubeApi.EMBED_REFERER,
                    buildYouTubeEmbedHtml(safeVideoId),
                    "text/html",
                    "UTF-8",
                    null,
                )
            }
        },
        update = { /* Video changes handled cleanly via LaunchedEffect */ },
    )
}
