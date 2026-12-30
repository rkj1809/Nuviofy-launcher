package com.nuvio.vpn.android;

import android.content.Context;
import android.content.SharedPreferences;
import com.nuvio.vpn.core.ProtectionMode;
import com.nuvio.vpn.core.VpnPreferences;
import java.io.IOException;

/**
 * One-click VPN toggle for the Home top bar. Remembers the last active non-OFF
 * protection mode (defaulting to APP_WIDE) so toggling OFF and back ON restores
 * the exact mode the user had configured.
 */
public final class VpnQuickToggle {
    public enum Result { ON, OFF, NO_PROFILE, ERROR }

    private static final String PREFS = "vpn_quick_toggle";
    private static final String KEY_LAST_MODE = "last_mode";

    private VpnQuickToggle() { }

    public static boolean hasSelectedProfile(Context context) {
        try {
            String id = new AndroidVpnSettings(context.getApplicationContext()).read().getSelectedProfileId();
            return id != null && !id.isEmpty();
        } catch (IOException e) {
            return false;
        }
    }

    public static Result toggle(Context context) {
        Context app = context.getApplicationContext();
        try {
            AndroidVpnSettings settings = new AndroidVpnSettings(app);
            VpnPreferences current = settings.read();
            ProtectionMode mode = current.getMode();
            SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

            if (mode != ProtectionMode.OFF) {
                prefs.edit().putString(KEY_LAST_MODE, mode.name()).apply();
                settings.saveMode(ProtectionMode.OFF);
                VpnConnectionService.settingsChanged(app, true);
                if (VpnConnectionService.isRunning()) {
                    VpnConnectionService.disconnect(app);
                }
                return Result.OFF;
            }

            String selectedId = current.getSelectedProfileId();
            if (selectedId == null || selectedId.isEmpty()) {
                return Result.NO_PROFILE;
            }

            ProtectionMode target = ProtectionMode.APP_WIDE;
            String savedName = prefs.getString(KEY_LAST_MODE, null);
            if (savedName != null) {
                try {
                    ProtectionMode parsed = ProtectionMode.valueOf(savedName);
                    if (parsed != ProtectionMode.OFF) {
                        target = parsed;
                    }
                } catch (IllegalArgumentException ignored) {
                    target = ProtectionMode.APP_WIDE;
                }
            }

            if (!settings.saveMode(target)) {
                return Result.NO_PROFILE;
            }
            VpnConnectionService.settingsChanged(app, true);
            return Result.ON;
        } catch (Exception e) {
            return Result.ERROR;
        }
    }
}
