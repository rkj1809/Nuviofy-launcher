package com.nuvio.tv.ui.screens.newflix

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BtConnectedBlue = Color(0xFF60A5FA)
private val BtConnectedGreen = Color(0xFF4ADE80)

private data class PairedBtEntry(
    val address: String,
    val name: String,
    val device: BluetoothDevice,
    val isAudio: Boolean,
    val isConnected: Boolean
)

private fun hasBtPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

private fun bluetoothAdapter(context: Context): BluetoothAdapter? {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    return manager?.adapter
}

private fun isAudioClass(device: BluetoothDevice): Boolean = runCatching {
    val cls = device.bluetoothClass ?: return false
    when (cls.majorDeviceClass) {
        BluetoothClass.Device.Major.AUDIO_VIDEO -> true
        else -> cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
            cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER ||
            cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
            cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO ||
            cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO
    }
}.getOrDefault(false)

@SuppressLint("MissingPermission")
private fun isDeviceConnected(device: BluetoothDevice, a2dpConnectedAddresses: Set<String>): Boolean {
    if (device.address in a2dpConnectedAddresses) return true
    return runCatching {
        val m = device.javaClass.getMethod("isConnected")
        m.invoke(device) as? Boolean ?: false
    }.getOrDefault(false)
}

@SuppressLint("MissingPermission")
private fun readPairedDevices(
    context: Context,
    a2dpProxy: BluetoothA2dp?
): List<PairedBtEntry> {
    if (!hasBtPermission(context)) return emptyList()
    val adapter = bluetoothAdapter(context) ?: return emptyList()
    if (!adapter.isEnabled) return emptyList()

    val connectedAddrs = runCatching {
        a2dpProxy?.connectedDevices?.mapNotNull { it.address }?.toSet().orEmpty()
    }.getOrDefault(emptySet())

    return runCatching {
        adapter.bondedDevices.orEmpty().map { dev ->
            val audio = isAudioClass(dev)
            val connected = isDeviceConnected(dev, connectedAddrs)
            val safeName = runCatching { dev.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: dev.address
            PairedBtEntry(
                address = dev.address,
                name = safeName,
                device = dev,
                isAudio = audio,
                isConnected = connected
            )
        }.sortedWith(
            compareByDescending<PairedBtEntry> { it.isAudio }
                .thenByDescending { it.isConnected }
                .thenBy { it.name.lowercase() }
        )
    }.getOrDefault(emptyList())
}

private fun toggleA2dpConnection(a2dp: BluetoothA2dp?, device: BluetoothDevice, connect: Boolean): Boolean {
    if (a2dp == null) return false
    return runCatching {
        val methodName = if (connect) "connect" else "disconnect"
        val method = a2dp.javaClass.getMethod(methodName, BluetoothDevice::class.java)
        method.invoke(a2dp, device) as? Boolean ?: false
    }.getOrDefault(false)
}

private fun openSystemBluetoothSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/**
 * Compact circular Bluetooth button sitting beside the VPN toggle in NewflixTopNav.
 * Opens a flat pure-black OLED dialog listing paired Bluetooth devices for quick connect/disconnect.
 */
@Composable
fun NewflixBluetoothChip() {
    val context = LocalContext.current
    val adapter = remember { bluetoothAdapter(context) } ?: return

    var a2dpProxy by remember { mutableStateOf<BluetoothA2dp?>(null) }
    var btEnabled by remember { mutableStateOf(runCatching { adapter.isEnabled }.getOrDefault(false)) }
    var pairedDevices by remember { mutableStateOf<List<PairedBtEntry>>(emptyList()) }
    var showDialog by remember { mutableStateOf(false) }

    val refreshState = remember(context, adapter) {
        { proxy: BluetoothA2dp? ->
            btEnabled = runCatching { adapter.isEnabled }.getOrDefault(false)
            pairedDevices = if (btEnabled) readPairedDevices(context, proxy) else emptyList()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            refreshState(a2dpProxy)
            showDialog = true
        } else {
            openSystemBluetoothSettings(context)
        }
    }

    DisposableEffect(context, adapter) {
        val listener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile == BluetoothProfile.A2DP && proxy is BluetoothA2dp) {
                    a2dpProxy = proxy
                    refreshState(proxy)
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.A2DP) {
                    a2dpProxy = null
                    refreshState(null)
                }
            }
        }
        val proxyBound = if (hasBtPermission(context)) {
            runCatching { adapter.getProfileProxy(context, listener, BluetoothProfile.A2DP) }.getOrDefault(false)
        } else false

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshState(a2dpProxy)
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }
        refreshState(a2dpProxy)

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            if (proxyBound) {
                a2dpProxy?.let { runCatching { adapter.closeProfileProxy(BluetoothProfile.A2DP, it) } }
            }
        }
    }

    val connectedAudio = pairedDevices.any { it.isConnected && it.isAudio }
    val connectedAny = pairedDevices.any { it.isConnected }
    val icon = when {
        !btEnabled -> Icons.Default.BluetoothDisabled
        connectedAny -> Icons.Default.BluetoothConnected
        else -> Icons.Default.Bluetooth
    }
    val tint = when {
        !btEnabled -> NewflixColors.TextMuted
        connectedAudio -> BtConnectedBlue
        connectedAny -> NewflixColors.TextPrimary
        else -> NewflixColors.TextSecondary
    }
    val description = when {
        !btEnabled -> "Bluetooth off, press to open Bluetooth settings"
        connectedAudio -> "Bluetooth audio connected, press to switch device"
        else -> "Bluetooth devices"
    }

    Surface(
        onClick = {
            if (!hasBtPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                refreshState(a2dpProxy)
                showDialog = true
            }
        },
        modifier = Modifier
            .size(38.dp)
            .semantics { contentDescription = description },
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = NewflixColors.KeyFill
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = CircleShape)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (showDialog) {
        NewflixBluetoothDialog(
            btEnabled = btEnabled,
            devices = pairedDevices,
            a2dpProxy = a2dpProxy,
            onRefresh = { refreshState(a2dpProxy) },
            onOpenSystemSettings = {
                showDialog = false
                openSystemBluetoothSettings(context)
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun NewflixBluetoothDialog(
    btEnabled: Boolean,
    devices: List<PairedBtEntry>,
    a2dpProxy: BluetoothA2dp?,
    onRefresh: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val firstFocus = remember { FocusRequester() }
    var statusText by remember { mutableStateOf<String?>(null) }
    var busyAddress by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .width(460.dp)
                .background(NewflixColors.Surface, RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFF2A2A2A), RoundedCornerShape(16.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = null,
                    tint = if (btEnabled) BtConnectedBlue else NewflixColors.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Bluetooth devices",
                    color = NewflixColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!btEnabled) {
                Text(
                    text = "Bluetooth is turned off. Open System Bluetooth Settings to turn it on.",
                    color = NewflixColors.TextSecondary,
                    fontSize = 14.sp
                )
            } else if (devices.isEmpty()) {
                Text(
                    text = "No paired devices found. Open System Bluetooth Settings to pair a speaker or headphones.",
                    color = NewflixColors.TextSecondary,
                    fontSize = 14.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(devices, key = { _, d -> d.address }) { idx, entry ->
                        val isBusy = busyAddress == entry.address
                        val shape = RoundedCornerShape(12.dp)
                        Surface(
                            onClick = {
                                if (busyAddress != null) return@Surface
                                if (!entry.isAudio) {
                                    onOpenSystemSettings()
                                    return@Surface
                                }
                                busyAddress = entry.address
                                val wantConnect = !entry.isConnected
                                statusText = if (wantConnect) "Connecting to ${entry.name}…" else "Disconnecting ${entry.name}…"
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        toggleA2dpConnection(a2dpProxy, entry.device, connect = wantConnect)
                                    }
                                    if (!ok) {
                                        statusText = "Couldn't switch ${entry.name} — try System Settings"
                                        busyAddress = null
                                    } else {
                                        delay(900)
                                        onRefresh()
                                        statusText = null
                                        busyAddress = null
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier),
                            shape = ClickableSurfaceDefaults.shape(shape),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = Color(0xFF1C1C1C),
                                focusedContainerColor = NewflixColors.KeyFill
                            ),
                            border = ClickableSurfaceDefaults.border(
                                border = if (entry.isConnected) {
                                    Border(BorderStroke(1.dp, BtConnectedGreen.copy(alpha = 0.55f)), shape = shape)
                                } else Border.None,
                                focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = shape)
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        entry.isAudio -> if (entry.name.contains("head", ignoreCase = true) ||
                                            entry.name.contains("bud", ignoreCase = true) ||
                                            entry.name.contains("pod", ignoreCase = true)
                                        ) Icons.Default.Headphones else Icons.Default.Speaker
                                        else -> Icons.Default.Bluetooth
                                    },
                                    contentDescription = null,
                                    tint = if (entry.isConnected) BtConnectedGreen else NewflixColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.name,
                                        color = NewflixColors.TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            isBusy -> if (entry.isConnected) "Disconnecting…" else "Connecting…"
                                            entry.isConnected -> "Connected · OK to disconnect"
                                            entry.isAudio -> "Paired · OK to connect"
                                            else -> "Paired · Open Settings"
                                        },
                                        color = when {
                                            entry.isConnected -> BtConnectedGreen
                                            else -> NewflixColors.TextSecondary
                                        },
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!statusText.isNullOrBlank()) {
                Text(
                    text = statusText.orEmpty(),
                    color = NewflixColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val btnShape = RoundedCornerShape(22.dp)
                Surface(
                    onClick = onOpenSystemSettings,
                    modifier = Modifier
                        .weight(1f)
                        .then(if (!btEnabled || devices.isEmpty()) Modifier.focusRequester(firstFocus) else Modifier),
                    shape = ClickableSurfaceDefaults.shape(btnShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = NewflixColors.KeyFill,
                        focusedContainerColor = NewflixColors.PillActive
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border.None,
                        focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = btnShape)
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = NewflixColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Pair / Settings",
                            color = NewflixColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onDismiss,
                    shape = ClickableSurfaceDefaults.shape(btnShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = NewflixColors.KeyFill,
                        focusedContainerColor = Color.White,
                        contentColor = NewflixColors.TextPrimary,
                        focusedContentColor = Color.Black
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border.None,
                        focusedBorder = Border(BorderStroke(NewflixDimens.FocusStroke, NewflixColors.FocusBorder), shape = btnShape)
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
                ) {
                    Text(
                        text = "Close",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
