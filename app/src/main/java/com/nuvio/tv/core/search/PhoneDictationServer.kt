package com.nuvio.tv.core.search

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.nuvio.tv.MainActivity
import fi.iki.elonen.NanoHTTPD
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Tiny built-in LAN web page (http://<STB_IP>:8099) for zero-login phone voice search.
 * Open on any phone browser, tap the text box to dictate with Gboard / Apple Dictation,
 * and tap Search to open the query directly inside Nuvio Search via AreaLink.
 */
object PhoneDictationServer {
    private const val TAG = "PhoneDictationServer"
    private const val PORT = 8099
    private const val MAX_BODY = 16 * 1024L

    private val started = AtomicBoolean(false)
    @Volatile private var server: DictationHttpServer? = null

    fun start(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        Thread({
            runCatching {
                val http = DictationHttpServer(appContext, PORT)
                http.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
                server = http
                Log.i(TAG, "Phone dictation server listening on port $PORT")
            }.onFailure {
                Log.w(TAG, "Failed to start phone dictation server: ${it.message}")
                started.set(false)
            }
        }, "NuvioPhoneDictation").apply {
            isDaemon = true
            start()
        }
    }

    private class DictationHttpServer(
        private val context: Context,
        port: Int
    ) : NanoHTTPD(port) {

        override fun serve(session: IHTTPSession): Response {
            if (session.method == Method.POST && session.uri == "/search") {
                val len = session.headers["content-length"]?.toLongOrNull() ?: 0L
                if (len > MAX_BODY) {
                    return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Too large")
                }
                val files = HashMap<String, String>()
                runCatching { session.parseBody(files) }
                val query = session.parameters["q"]?.firstOrNull()?.trim().orEmpty()
                if (query.isNotBlank()) {
                    launchSearch(query)
                    return htmlPage("Sent to TV: ${escapeHtml(query)}")
                }
                return htmlPage("Enter or dictate a title first.")
            }

            if (session.method == Method.POST && session.uri == "/play") {
                val len = session.headers["content-length"]?.toLongOrNull() ?: 0L
                if (len > MAX_BODY) {
                    return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Too large")
                }
                val files = HashMap<String, String>()
                runCatching { session.parseBody(files) }
                val url = session.parameters["u"]?.firstOrNull()?.trim().orEmpty()
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    launchVideoUrl(url)
                    return htmlPage("Opened video on TV.")
                }
                return htmlPage("Paste a valid http:// or https:// media URL.")
            }

            return htmlPage(null)
        }

        private fun launchSearch(query: String) {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_SEARCH
                putExtra(SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            runCatching { context.startActivity(intent) }.onFailure {
                Log.w(TAG, "Failed to launch search '$query': ${it.message}")
            }
        }

        private fun launchVideoUrl(url: String) {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(url), "video/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }.onFailure {
                Log.w(TAG, "Failed to launch media URL '$url': ${it.message}")
            }
        }

        private fun htmlPage(status: String?): Response {
            val banner = if (status != null) "<div class='ok'>$status</div>" else ""
            val html = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Nuvio TV Voice Search</title>
<style>
  body{margin:0;padding:24px;background:#0e0f14;color:#f2f4f8;font-family:system-ui,-apple-system,sans-serif;max-width:480px;margin-inline:auto}
  h1{font-size:22px;margin:0 0 6px}
  p{font-size:14px;color:#9aa3b2;margin:0 0 20px}
  form{display:flex;flex-direction:column;gap:12px;margin-bottom:28px}
  input[type=text],input[type=url]{padding:14px 16px;font-size:17px;border-radius:12px;border:1px solid #2b3040;background:#181b24;color:#fff;outline:none}
  input:focus{border-color:#5b8cff}
  button{padding:14px;font-size:16px;font-weight:600;border:0;border-radius:12px;background:#4c7dff;color:#fff;cursor:pointer}
  button.sec{background:#232836}
  .ok{background:#183a28;color:#9be7bd;padding:12px 14px;border-radius:10px;margin-bottom:18px;font-size:14px}
  label{font-size:13px;color:#9aa3b2;margin-bottom:-4px}
</style>
</head>
<body>
  <h1>Nuvio TV Voice Search</h1>
  <p>Tap the box below and use your phone keyboard's mic button to dictate in English, Hindi, or any language.</p>
  $banner
  <form method="post" action="/search">
    <label for="q">Search movies or shows</label>
    <input id="q" name="q" type="text" placeholder="Tap mic on keyboard &amp; speak..." autofocus required>
    <button type="submit">Search on TV</button>
  </form>
  <form method="post" action="/play">
    <label for="u">Quick-play direct video link</label>
    <input id="u" name="u" type="url" placeholder="https://...">
    <button class="sec" type="submit">Play on TV</button>
  </form>
</body>
</html>"""
            return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        }

        private fun escapeHtml(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
