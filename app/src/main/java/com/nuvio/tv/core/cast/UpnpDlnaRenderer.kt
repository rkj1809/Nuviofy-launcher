package com.nuvio.tv.core.cast

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.util.Log
import fi.iki.elonen.NanoHTTPD
import java.net.DatagramPacket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight pure-Kotlin UPnP/DLNA MediaRenderer for phone casting (videos, audio, photos).
 * Advertises "Nuvio TV" over SSDP (239.255.255.250:1900) and serves SOAP endpoints using
 * the bundled NanoHTTPD dependency — zero extra native libs or Gradle dependencies.
 */
object UpnpDlnaRenderer {
    private const val TAG = "UpnpDlnaRenderer"
    private const val HTTP_PORT = 49152
    private const val SSDP_ADDR = "239.255.255.250"
    private const val SSDP_PORT = 1900
    private const val DEVICE_TYPE = "urn:schemas-upnp-org:device:MediaRenderer:1"
    private const val AV_TRANSPORT = "urn:schemas-upnp-org:service:AVTransport:1"
    private const val RENDERING_CONTROL = "urn:schemas-upnp-org:service:RenderingControl:1"
    private const val CONNECTION_MANAGER = "urn:schemas-upnp-org:service:ConnectionManager:1"

    private val started = AtomicBoolean(false)
    @Volatile private var httpServer: DlnaHttpServer? = null
    @Volatile private var ssdpSocket: MulticastSocket? = null
    @Volatile private var multicastLock: WifiManager.MulticastLock? = null
    @Volatile private var currentUri: String = ""
    @Volatile private var currentMeta: String = ""
    @Volatile private var transportState: String = "NO_MEDIA_PRESENT"

    fun start(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val deviceUuid = getOrCreateUuid(appContext)
        Thread({
            try {
                val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wifi?.createMulticastLock("nuvio_dlna_ssdp")?.apply {
                    setReferenceCounted(false)
                    runCatching { acquire() }
                }

                val server = DlnaHttpServer(appContext, deviceUuid, HTTP_PORT)
                server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
                httpServer = server

                val group = InetAddress.getByName(SSDP_ADDR)
                val socket = MulticastSocket(SSDP_PORT).apply {
                    reuseAddress = true
                    runCatching { joinGroup(group) }
                }
                ssdpSocket = socket

                sendNotifyAlive(deviceUuid)
                Log.i(TAG, "UPnP/DLNA renderer started on port $HTTP_PORT (uuid=$deviceUuid)")

                val buf = ByteArray(2048)
                while (started.get()) {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    if (msg.startsWith("M-SEARCH", ignoreCase = true)) {
                        handleMSearch(socket, packet.address, packet.port, msg, deviceUuid)
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "UPnP/DLNA renderer stopped: ${t.message}")
                started.set(false)
            }
        }, "NuvioDlnaSsdp").apply {
            isDaemon = true
            start()
        }
    }

    private fun getOrCreateUuid(context: Context): String {
        val prefs = context.getSharedPreferences("nuvio_dlna", Context.MODE_PRIVATE)
        prefs.getString("uuid", null)?.takeIf { it.isNotBlank() }?.let { return it }
        val fresh = UUID.nameUUIDFromBytes("${android.os.Build.MODEL}-${android.os.Build.DEVICE}-nuvio".toByteArray()).toString()
        prefs.edit().putString("uuid", fresh).apply()
        return fresh
    }

    private fun localIpv4(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress && it.isSiteLocalAddress }
            ?.hostAddress
    }.getOrNull()

    private fun locationUrl(): String? = localIpv4()?.let { "http://$it:$HTTP_PORT/device.xml" }

    private fun sendNotifyAlive(uuid: String) {
        val loc = locationUrl() ?: return
        val group = runCatching { InetAddress.getByName(SSDP_ADDR) }.getOrNull() ?: return
        val sock = ssdpSocket ?: return
        val targets = listOf(
            "upnp:rootdevice" to "uuid:$uuid::upnp:rootdevice",
            "uuid:$uuid" to "uuid:$uuid",
            DEVICE_TYPE to "uuid:$uuid::$DEVICE_TYPE",
            AV_TRANSPORT to "uuid:$uuid::$AV_TRANSPORT",
            RENDERING_CONTROL to "uuid:$uuid::$RENDERING_CONTROL",
            CONNECTION_MANAGER to "uuid:$uuid::$CONNECTION_MANAGER"
        )
        for ((nt, usn) in targets) {
            val payload = (
                "NOTIFY * HTTP/1.1\r\n" +
                    "HOST: $SSDP_ADDR:$SSDP_PORT\r\n" +
                    "CACHE-CONTROL: max-age=1800\r\n" +
                    "LOCATION: $loc\r\n" +
                    "NT: $nt\r\n" +
                    "NTS: ssdp:alive\r\n" +
                    "SERVER: Android/9 UPnP/1.0 NuvioTV/1.0\r\n" +
                    "USN: $usn\r\n\r\n"
                ).toByteArray(Charsets.UTF_8)
            runCatching { sock.send(DatagramPacket(payload, payload.size, group, SSDP_PORT)) }
        }
    }

    private fun handleMSearch(socket: MulticastSocket, addr: InetAddress, port: Int, msg: String, uuid: String) {
        val stLine = msg.lineSequence().firstOrNull { it.trim().startsWith("ST:", ignoreCase = true) } ?: return
        val st = stLine.substringAfter(":").trim()
        val matched = st.equals("ssdp:all", true) ||
            st.equals("upnp:rootdevice", true) ||
            st.equals(DEVICE_TYPE, true) ||
            st.equals(AV_TRANSPORT, true) ||
            st.equals(RENDERING_CONTROL, true) ||
            st.equals(CONNECTION_MANAGER, true) ||
            st.equals("uuid:$uuid", true)
        if (!matched) return
        val loc = locationUrl() ?: return
        val replySt = if (st.equals("ssdp:all", true)) DEVICE_TYPE else st
        val usn = if (replySt.startsWith("uuid:")) replySt else "uuid:$uuid::$replySt"
        val response = (
            "HTTP/1.1 200 OK\r\n" +
                "CACHE-CONTROL: max-age=1800\r\n" +
                "EXT:\r\n" +
                "LOCATION: $loc\r\n" +
                "SERVER: Android/9 UPnP/1.0 NuvioTV/1.0\r\n" +
                "ST: $replySt\r\n" +
                "USN: $usn\r\n\r\n"
            ).toByteArray(Charsets.UTF_8)
        runCatching { socket.send(DatagramPacket(response, response.size, addr, port)) }
    }

    private class DlnaHttpServer(
        private val context: Context,
        private val uuid: String,
        port: Int
    ) : NanoHTTPD(port) {

        override fun serve(session: IHTTPSession): Response {
            return when (session.uri) {
                "/device.xml" -> xml(deviceXml())
                "/avtransport.xml" -> xml(AV_TRANSPORT_SCPD)
                "/rendering.xml" -> xml(RENDERING_CONTROL_SCPD)
                "/connmgr.xml" -> xml(CONNECTION_MANAGER_SCPD)
                "/control/avtransport" -> handleAvTransport(session)
                "/control/rendering" -> handleRendering(session)
                "/control/connmgr" -> handleConnMgr(session)
                "/event/avtransport", "/event/rendering", "/event/connmgr" ->
                    newFixedLengthResponse(Response.Status.OK, "text/plain", "")
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
            }
        }

        private fun readBody(session: IHTTPSession): String {
            val map = HashMap<String, String>()
            runCatching { session.parseBody(map) }
            return map["postData"].orEmpty()
        }

        private fun handleAvTransport(session: IHTTPSession): Response {
            val action = session.headers["soapaction"].orEmpty().replace("\"", "").substringAfterLast("#")
            val body = readBody(session)
            return when (action) {
                "SetAVTransportURI" -> {
                    currentUri = extractTag(body, "CurrentURI")?.let(::unescapeXml).orEmpty()
                    currentMeta = extractTag(body, "CurrentURIMetaData")?.let(::unescapeXml).orEmpty()
                    transportState = if (currentUri.isNotBlank()) "STOPPED" else "NO_MEDIA_PRESENT"
                    Log.i(TAG, "SetAVTransportURI: $currentUri")
                    soapOk(AV_TRANSPORT, "SetAVTransportURIResponse", "")
                }
                "Play" -> {
                    if (currentUri.isNotBlank()) {
                        launchMedia(currentUri)
                        transportState = "PLAYING"
                    }
                    soapOk(AV_TRANSPORT, "PlayResponse", "")
                }
                "Pause" -> {
                    transportState = "PAUSED_PLAYBACK"
                    soapOk(AV_TRANSPORT, "PauseResponse", "")
                }
                "Stop" -> {
                    transportState = "STOPPED"
                    soapOk(AV_TRANSPORT, "StopResponse", "")
                }
                "GetTransportInfo" -> soapOk(
                    AV_TRANSPORT,
                    "GetTransportInfoResponse",
                    "<CurrentTransportState>$transportState</CurrentTransportState>" +
                        "<CurrentTransportStatus>OK</CurrentTransportStatus>" +
                        "<CurrentSpeed>1</CurrentSpeed>"
                )
                "GetMediaInfo" -> soapOk(
                    AV_TRANSPORT,
                    "GetMediaInfoResponse",
                    "<NrTracks>${if (currentUri.isBlank()) 0 else 1}</NrTracks>" +
                        "<MediaDuration>00:00:00</MediaDuration>" +
                        "<CurrentURI>${escapeXml(currentUri)}</CurrentURI>" +
                        "<CurrentURIMetaData>${escapeXml(currentMeta)}</CurrentURIMetaData>" +
                        "<NextURI></NextURI><NextURIMetaData></NextURIMetaData>" +
                        "<PlayMedium>NETWORK</PlayMedium><RecordMedium>NOT_IMPLEMENTED</RecordMedium>" +
                        "<WriteStatus>NOT_IMPLEMENTED</WriteStatus>"
                )
                "GetPositionInfo" -> soapOk(
                    AV_TRANSPORT,
                    "GetPositionInfoResponse",
                    "<Track>1</Track><TrackDuration>00:00:00</TrackDuration>" +
                        "<TrackMetaData>${escapeXml(currentMeta)}</TrackMetaData>" +
                        "<TrackURI>${escapeXml(currentUri)}</TrackURI>" +
                        "<RelTime>00:00:00</RelTime><AbsTime>00:00:00</AbsTime>" +
                        "<RelCount>2147483647</RelCount><AbsCount>2147483647</AbsCount>"
                )
                else -> soapOk(AV_TRANSPORT, "${action}Response", "")
            }
        }

        private fun handleRendering(session: IHTTPSession): Response {
            val action = session.headers["soapaction"].orEmpty().replace("\"", "").substringAfterLast("#")
            val body = readBody(session)
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            return when (action) {
                "GetVolume" -> {
                    val max = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 100
                    val cur = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 50
                    val pct = (cur * 100) / max
                    soapOk(RENDERING_CONTROL, "GetVolumeResponse", "<CurrentVolume>$pct</CurrentVolume>")
                }
                "SetVolume" -> {
                    val pct = extractTag(body, "DesiredVolume")?.toIntOrNull()?.coerceIn(0, 100) ?: 50
                    val max = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 100
                    runCatching { am?.setStreamVolume(AudioManager.STREAM_MUSIC, (pct * max) / 100, 0) }
                    soapOk(RENDERING_CONTROL, "SetVolumeResponse", "")
                }
                "GetMute" -> soapOk(RENDERING_CONTROL, "GetMuteResponse", "<CurrentMute>0</CurrentMute>")
                else -> soapOk(RENDERING_CONTROL, "${action}Response", "")
            }
        }

        private fun handleConnMgr(session: IHTTPSession): Response {
            val action = session.headers["soapaction"].orEmpty().replace("\"", "").substringAfterLast("#")
            return when (action) {
                "GetProtocolInfo" -> soapOk(
                    CONNECTION_MANAGER,
                    "GetProtocolInfoResponse",
                    "<Source></Source><Sink>http-get:*:video/*:*,http-get:*:audio/*:*,http-get:*:image/*:*</Sink>"
                )
                "GetCurrentConnectionIDs" -> soapOk(CONNECTION_MANAGER, "GetCurrentConnectionIDsResponse", "<ConnectionIDs>0</ConnectionIDs>")
                else -> soapOk(CONNECTION_MANAGER, "${action}Response", "")
            }
        }

        private fun launchMedia(url: String) {
            val lower = url.substringBefore("?").lowercase()
            val mime = when {
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") -> "image/*"
                lower.endsWith(".mp3") || lower.endsWith(".flac") || lower.endsWith(".m4a") || lower.endsWith(".aac") || lower.endsWith(".wav") -> "audio/*"
                else -> "video/*"
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(url), mime)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }.onFailure {
                Log.w(TAG, "Failed to launch cast URL $url: ${it.message}")
            }
        }

        private fun xml(text: String) = newFixedLengthResponse(Response.Status.OK, "text/xml; charset=utf-8", text)

        private fun soapOk(service: String, responseTag: String, inner: String): Response {
            val payload = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
                "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
                "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
                "<s:Body><u:$responseTag xmlns:u=\"$service\">$inner</u:$responseTag></s:Body></s:Envelope>"
            return xml(payload)
        }

        private fun deviceXml(): String = """<?xml version="1.0"?>
<root xmlns="urn:schemas-upnp-org:device-1-0">
  <specVersion><major>1</major><minor>0</minor></specVersion>
  <device>
    <deviceType>$DEVICE_TYPE</deviceType>
    <friendlyName>Nuvio TV</friendlyName>
    <manufacturer>Nuvio</manufacturer>
    <modelName>Nuvio TV DLNA Renderer</modelName>
    <UDN>uuid:$uuid</UDN>
    <serviceList>
      <service>
        <serviceType>$AV_TRANSPORT</serviceType>
        <serviceId>urn:upnp-org:serviceId:AVTransport</serviceId>
        <SCPDURL>/avtransport.xml</SCPDURL>
        <controlURL>/control/avtransport</controlURL>
        <eventSubURL>/event/avtransport</eventSubURL>
      </service>
      <service>
        <serviceType>$RENDERING_CONTROL</serviceType>
        <serviceId>urn:upnp-org:serviceId:RenderingControl</serviceId>
        <SCPDURL>/rendering.xml</SCPDURL>
        <controlURL>/control/rendering</controlURL>
        <eventSubURL>/event/rendering</eventSubURL>
      </service>
      <service>
        <serviceType>$CONNECTION_MANAGER</serviceType>
        <serviceId>urn:upnp-org:serviceId:ConnectionManager</serviceId>
        <SCPDURL>/connmgr.xml</SCPDURL>
        <controlURL>/control/connmgr</controlURL>
        <eventSubURL>/event/connmgr</eventSubURL>
      </service>
    </serviceList>
  </device>
</root>"""
    }

    private fun extractTag(xml: String, tag: String): String? {
        val regex = Regex("<(?:[a-zA-Z0-9_-]+:)?$tag[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?$tag>", RegexOption.DOT_MATCHES_ALL)
        return regex.find(xml)?.groupValues?.get(1)?.trim()
    }

    private fun unescapeXml(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private const val AV_TRANSPORT_SCPD = """<?xml version="1.0"?>
<scpd xmlns="urn:schemas-upnp-org:service-1-0"><specVersion><major>1</major><minor>0</minor></specVersion><actionList>
<action><name>SetAVTransportURI</name></action><action><name>Play</name></action><action><name>Pause</name></action>
<action><name>Stop</name></action><action><name>GetTransportInfo</name></action><action><name>GetMediaInfo</name></action>
<action><name>GetPositionInfo</name></action></actionList></scpd>"""

    private const val RENDERING_CONTROL_SCPD = """<?xml version="1.0"?>
<scpd xmlns="urn:schemas-upnp-org:service-1-0"><specVersion><major>1</major><minor>0</minor></specVersion><actionList>
<action><name>GetVolume</name></action><action><name>SetVolume</name></action><action><name>GetMute</name></action>
</actionList></scpd>"""

    private const val CONNECTION_MANAGER_SCPD = """<?xml version="1.0"?>
<scpd xmlns="urn:schemas-upnp-org:service-1-0"><specVersion><major>1</major><minor>0</minor></specVersion><actionList>
<action><name>GetProtocolInfo</name></action><action><name>GetCurrentConnectionIDs</name></action>
</actionList></scpd>"""
}
