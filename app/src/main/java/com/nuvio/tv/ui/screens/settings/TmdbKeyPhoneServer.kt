package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.tmdb.TmdbApiKeyStore
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import kotlin.concurrent.thread

/**
 * Tiny temporary LAN HTTP server allowing a user to paste their own TMDB v3 API key
 * from their phone (via QR code in Settings -> Integrations -> TMDB).
 * Validates the key against TMDB before saving; never logs the key value.
 */
internal class TmdbKeyPhoneServer(
    private val hostIp: String,
    private val onKeyChanged: (saved: Boolean, message: String) -> Unit
) {
    @Volatile
    private var running = false
    private var serverSocket: ServerSocket? = null

    var url: String = ""
        private set

    fun start(): String? = runCatching {
        val socket = ServerSocket(0)
        socket.reuseAddress = true
        serverSocket = socket
        running = true
        url = "http://$hostIp:${socket.localPort}/"
        thread(name = "tmdb-key-phone", isDaemon = true) {
            while (running) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                thread(name = "tmdb-key-client", isDaemon = true) { handleClient(client) }
            }
        }
        url
    }.getOrNull()

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            socket.soTimeout = 10_000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.lowercase().startsWith("content-length:")) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }

            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0).orEmpty()
            val path = parts.getOrNull(1).orEmpty().substringBefore("?")

            when {
                method == "POST" && path == "/save" -> {
                    val buf = CharArray(contentLength.coerceIn(0, 4096))
                    var readTotal = 0
                    while (readTotal < buf.size) {
                        val n = reader.read(buf, readTotal, buf.size - readTotal)
                        if (n <= 0) break
                        readTotal += n
                    }
                    val form = parseForm(String(buf, 0, readTotal))
                    val key = form["key"].orEmpty().trim()
                    when {
                        key.isBlank() -> {
                            sendHtml(socket, "400 Bad Request", pageHtml(error = "Please paste a TMDB v3 API key."))
                        }
                        !validateTmdbKey(key) -> {
                            sendHtml(
                                socket,
                                "400 Bad Request",
                                pageHtml(error = "TMDB rejected that key (expected HTTP 200). Make sure it is a valid v3 API key (32 characters).")
                            )
                        }
                        else -> {
                            TmdbApiKeyStore.saveUserKey(key)
                            onKeyChanged(true, "Saved and verified via phone")
                            sendHtml(socket, "200 OK", pageHtml(notice = "TMDB API key verified and saved on your TV."))
                        }
                    }
                }
                method == "POST" && path == "/clear" -> {
                    TmdbApiKeyStore.clearUserKey()
                    onKeyChanged(false, "Cleared saved phone key")
                    sendHtml(socket, "200 OK", pageHtml(notice = "Saved TMDB key cleared from this TV."))
                }
                else -> {
                    sendHtml(socket, "200 OK", pageHtml())
                }
            }
        }
    }

    private fun validateTmdbKey(apiKey: String): Boolean {
        val conn = runCatching {
            val u = URL("https://api.themoviedb.org/3/configuration?api_key=$apiKey")
            (u.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
            }
        }.getOrNull() ?: return false
        return try {
            conn.responseCode == 200
        } catch (_: Exception) {
            false
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    private fun parseForm(body: String): Map<String, String> =
        body.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
            val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            k to v
        }.toMap()

    private fun sendHtml(socket: Socket, status: String, html: String) {
        val bytes = html.toByteArray(StandardCharsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 ").append(status).append("\r\n")
            append("Content-Type: text/html; charset=utf-8\r\n")
            append("Content-Length: ").append(bytes.size).append("\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = socket.getOutputStream()
        OutputStreamWriter(out, StandardCharsets.US_ASCII).apply {
            write(header)
            flush()
        }
        out.write(bytes)
        out.flush()
    }

    private fun pageHtml(notice: String? = null, error: String? = null): String {
        val configuredLabel = when {
            TmdbApiKeyStore.hasUserKey -> "Status: Custom key saved on TV"
            TmdbApiKeyStore.hasBuiltInKey -> "Status: Using built-in key"
            else -> "Status: No key configured yet"
        }
        val msgHtml = when {
            notice != null -> """<div class="msg ok">$notice</div>"""
            error != null -> """<div class="msg err">$error</div>"""
            else -> ""
        }
        val clearBtn = if (TmdbApiKeyStore.hasUserKey) {
            """<form method="POST" action="/clear" style="margin-top:12px;"><button class="sec" type="submit">Clear Saved Key</button></form>"""
        } else ""
        return """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width,initial-scale=1">
              <title>Nuvio TMDB Key</title>
              <style>
                body{margin:0;padding:24px;background:#000;color:#fff;font-family:-apple-system,system-ui,sans-serif;}
                .card{max-width:440px;margin:24px auto;background:#141414;border:1px solid #2a2a2a;border-radius:16px;padding:24px;}
                h1{font-size:20px;margin:0 0 6px;}
                p{color:#b3b3b3;font-size:14px;line-height:1.45;margin:0 0 16px;}
                input{width:100%;box-sizing:border-box;padding:13px 14px;border-radius:10px;border:1px solid #3a3a3a;background:#0a0a0a;color:#fff;font-size:15px;margin-bottom:14px;}
                button{width:100%;padding:13px;border-radius:999px;border:0;background:#fff;color:#000;font-weight:700;font-size:15px;cursor:pointer;}
                button.sec{background:#232323;color:#fff;border:1px solid #3a3a3a;}
                .msg{padding:12px;border-radius:10px;margin-bottom:14px;font-size:14px;}
                .ok{background:#122b1a;color:#4ade80;border:1px solid #245736;}
                .err{background:#2e1414;color:#ff8080;border:1px solid #592626;}
                .status{font-size:12px;color:#808080;margin-top:14px;}
              </style>
            </head>
            <body>
              <div class="card">
                <h1>TMDB v3 API Key</h1>
                <p>Paste your free TMDB v3 API key (32 characters) to enable Home India/Worldwide rows, Discover, and metadata on this TV. Stored only on your TV.</p>
                $msgHtml
                <form method="POST" action="/save">
                  <input name="key" type="text" autocomplete="off" autocapitalize="off" spellcheck="false" placeholder="e.g. a1b2c3d4e5f6..." />
                  <button type="submit">Verify &amp; Save</button>
                </form>
                $clearBtn
                <div class="status">$configuredLabel</div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }
}
