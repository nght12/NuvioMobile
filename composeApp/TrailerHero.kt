package com.nuvio.trailer

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

private const val TMDB_KEY = “PUT_YOUR_TMDB_API_KEY_HERE”

suspend fun fetchTrailerKey(tmdbId: Int, isMovie: Boolean): String? =
    withContext(Dispatchers.IO) {
        val type = if (isMovie) “movie” else “tv”
        for (lang in listOf(“ar”, “en-US”)) {
            try {
                val url = “https://api.themoviedb.org/3/$type/$tmdbId/videos” +
                    “?api_key=$TMDB_KEY&language=$lang&include_video_language=ar,en,null”
                val results = JSONObject(URL(url).readText()).getJSONArray(“results”)
                for (i in 0 until results.length()) {
                    val v = results.getJSONObject(i)
                    if (v.getString(“site”) == “YouTube” && v.getString(“type”) == “Trailer”) {
                        return@withContext v.getString(“key”)
                    }
                }
            } catch (_: Exception) { }
        }
        null
    }

private fun html(key: String) = “””
<html><body style=“margin:0;background:#000;overflow:hidden”>
<iframe style=“position:absolute;top:50%;left:50%;width:177.78vh;height:100vh;
min-width:100vw;min-height:56.25vw;transform:translate(-50%,-50%);border:0”
src=“https://www.youtube.com/embed/$key?autoplay=1&mute=1&controls=0&loop=1&playlist=$key
&modestbranding=1&playsinline=1&rel=0&showinfo=0&disablekb=1
&cc_load_policy=1&cc_lang_pref=ar&hl=ar”
allow=“autoplay; encrypted-media”></iframe></body></html>
“””.trimIndent()

@SuppressLint(“SetJavaScriptEnabled”)
@Composable
fun TrailerBackground(
    tmdbId: Int?,
    isMovie: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit,
) {
    var key by remember(tmdbId) { mutableStateOf<String?>(null) }
    LaunchedEffect(tmdbId, enabled) {
        key = if (enabled && tmdbId != null) fetchTrailerKey(tmdbId, isMovie) else null
    }

    Box(modifier.fillMaxSize()) {
        fallback()
        key?.let { k ->
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webChromeClient = WebChromeClient()
                        setBackgroundColor(android.graphics.Color.BLACK)
                        isClickable = false
                        isFocusable = false
                        loadDataWithBaseURL(“https://www.youtube.com”, html(k), “text/html”, “utf-8”, null)
                    }
                },
                onRelease = { it.destroy() },
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000), Color(0xFF000000)))
            )
        )
    }
              }
