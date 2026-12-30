package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;
import android.content.SharedPreferences;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Where the .NET API lives. The Expo app finds it through the Metro host; a native app needs
 * the address, so it is a setting. The emulator reaches the PC's localhost at 10.0.2.2.
 */
public final class ServerConfig {
    public static final String DEFAULT = "http://10.0.2.2:5080";
    private static final String KEY = "origin";
    private final SharedPreferences preferences;

    public ServerConfig(Context context) {
        preferences = context.getSharedPreferences("server", Context.MODE_PRIVATE);
    }

    public String origin() {
        return preferences.getString(KEY, DEFAULT);
    }

    public void setOrigin(String origin) {
        preferences.edit().putString(KEY, origin).apply();
    }

    /** Same rule as runtime.ts: an http(s) origin with no path or credentials, else null. */
    public static String normalise(String value) {
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equals("http") || scheme.equals("https")) || uri.getHost() == null
                    || uri.getUserInfo() != null || (uri.getPath() != null && !uri.getPath().isEmpty()
                    && !uri.getPath().equals("/")) || uri.getQuery() != null) {
                return null;
            }
            return scheme + "://" + uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
