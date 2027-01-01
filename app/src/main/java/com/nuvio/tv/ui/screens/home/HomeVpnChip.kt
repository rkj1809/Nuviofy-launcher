package com.nuvio.tv.ui.screens.home

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.ui.components.NuvioOverlayButton
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.vpn.android.VpnPlaybackProtection
import com.nuvio.vpn.android.VpnProfilesActivity
import com.nuvio.vpn.android.VpnQuickToggle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** True while a VPN network is up (this app's tunnel or any other VPN on the device). */
@Composable
internal fun rememberVpnStatus(): Pair<Boolean, Boolean> {
    val context = LocalContext.current
    var active by remember { mutableStateOf(false) }
    var validated by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val vpns = mutableMapOf<Network, Boolean>()
        fun update() {
            active = vpns.isNotEmpty()
            validated = vpns.values.any { it }
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val ok = runCatching {
                    cm?.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
                }.getOrDefault(false)
                vpns[network] = ok
                update()
            }
            override fun onCapabilitiesChanged(network: Network, nc: NetworkCapabilities) {
                vpns[network] = nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                update()
            }
            override fun onLost(network: Network) {
                vpns.remove(network)
                update()
            }
        }
        val registered = runCatching {
            cm?.registerNetworkCallback(
                NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                    .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    .build(),
                callback
            )
        }.isSuccess
        onDispose { if (registered) runCatching { cm?.unregisterNetworkCallback(callback) } }
    }
    return active to validated
}

@Composable
internal fun rememberVpnActive(): Boolean = rememberVpnStatus().first

/**
 * True while the VPN is switched on in settings (any mode). In playback-only mode there is no tunnel on
 * Home, so this is what tells you the VPN is set to protect playback. Read from disk, so off the main thread.
 */
@Composable
internal fun rememberVpnConfigured(): Boolean {
    var configured by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)
        fun refresh() {
            scope.launch {
                configured = withContext(Dispatchers.IO) {
                    runCatching { VpnPlaybackProtection.isOn() }.getOrDefault(false)
                }
            }
        }
        refresh()
        val observer = runCatching { VpnPlaybackProtection.observeSettings { refresh() } }.getOrNull()
        onDispose {
            runCatching { observer?.close() }
            scope.cancel()
        }
    }
    return configured
}

/** True when a VPN profile is selected so the Home top bar toggle stays available even while turned off. */
@Composable
internal fun rememberVpnHasProfile(): Boolean {
    val context = LocalContext.current
    var hasProfile by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)
        fun refresh() {
            scope.launch {
                hasProfile = withContext(Dispatchers.IO) {
                    runCatching { VpnQuickToggle.hasSelectedProfile(context) }.getOrDefault(false)
                }
            }
        }
        refresh()
        val observer = runCatching { VpnPlaybackProtection.observeSettings { refresh() } }.getOrNull()
        onDispose {
            runCatching { observer?.close() }
            scope.cancel()
        }
    }
    return hasProfile
}

/**
 * Interactive VPN toggle button in the Home top bar (sits right beside Settings).
 * Green "VPN" when connected; blue "VPN · play" when armed for playback/connecting;
 * muted "VPN Off" when disabled with a profile ready. Hidden only if no profile is set up and no VPN is active.
 */
@Composable
fun HomeVpnChip() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (connected, validated) = rememberVpnStatus()
    val configured = rememberVpnConfigured()
    val hasProfile = rememberVpnHasProfile()
    var toggling by remember { mutableStateOf(false) }

    if (!connected && !configured && !hasProfile) return

    val description = when {
        toggling -> "Toggling VPN"
        connected && !validated -> "VPN connected but internet or DNS is not validated, press to turn off"
        connected -> "VPN connected, press to turn off"
        configured -> "VPN enabled, press to turn off"
        else -> "VPN off, press to turn on"
    }

    NuvioOverlayButton(
        onClick = {
            if (toggling) return@NuvioOverlayButton
            toggling = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { VpnQuickToggle.toggle(context) }.getOrDefault(VpnQuickToggle.Result.ERROR)
                }
                toggling = false
                if (result == VpnQuickToggle.Result.NO_PROFILE) {
                    runCatching {
                        context.startActivity(
                            Intent(context, VpnProfilesActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
        },
        modifier = Modifier.semantics { contentDescription = description }
    ) {
        HomeVpnBadge(connected = connected, enabled = configured, toggling = toggling, validated = validated)
    }
}

/** The chip's inner icon & label, also shown in Settings' preview of the bar. */
@Composable
internal fun HomeVpnBadge(
    connected: Boolean,
    enabled: Boolean = true,
    toggling: Boolean = false,
    validated: Boolean = true
) {
    val tint = when {
        toggling -> NuvioTheme.skin.overlayInk.copy(alpha = 0.75f)
        connected && !validated -> Color(0xFFFBBF24)
        connected -> Color(0xFF4ADE80)
        enabled -> Color(0xFF60A5FA)
        else -> NuvioTheme.skin.overlayInk.copy(alpha = 0.65f)
    }
    val label = when {
        toggling -> "VPN…"
        connected && !validated -> "VPN · DNS"
        connected -> "VPN"
        enabled -> "VPN · play"
        else -> "VPN Off"
    }
    val icon = if (connected || enabled) Icons.Default.Lock else Icons.Default.Shield
    Row(
        modifier = Modifier.padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
