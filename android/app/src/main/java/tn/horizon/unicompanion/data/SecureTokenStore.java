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

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.security.GeneralSecurityException;

/** Refresh token in EncryptedSharedPreferences (Android Keystore), like expo-secure-store. */
public final class SecureTokenStore implements TokenStore {
    private static final String KEY = "refreshToken";
    private final SharedPreferences preferences;

    public SecureTokenStore(Context context) {
        try {
            String key = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            preferences = EncryptedSharedPreferences.create("secure-session", key, context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("secure_storage_unavailable", e);
        }
    }

    @Override
    public String get() {
        return preferences.getString(KEY, null);
    }

    @Override
    public void set(String refreshToken) {
        if (!preferences.edit().putString(KEY, refreshToken).commit()) {
            throw new IllegalStateException("secure_storage_unavailable");
        }
    }

    @Override
    public void clear() {
        if (!preferences.edit().remove(KEY).commit()) {
            throw new IllegalStateException("secure_storage_unavailable");
        }
    }
}
