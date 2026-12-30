package com.nuvio.tv.ui.screens.player

/**
 * Bridges Activity-level dispatchKeyEvent volume keys straight to the active player
 * so Bluetooth software volume works regardless of which Compose child has focus.
 */
object BluetoothVolumeBridge {
    /** Returns the new volume percentage (0..100) if consumed, or null to pass through to Android. */
    @Volatile
    var handler: ((keyCode: Int, isRepeat: Boolean) -> Int?)? = null
}
