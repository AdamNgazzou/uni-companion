package tn.horizon.unicompanion.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/** Refresh token in EncryptedSharedPreferences (Android Keystore), like expo-secure-store. */
public final class SecureTokenStore implements TokenStore {
    private static final String KEY = "refreshToken";
    private final SharedPreferences preferences;

    public SecureTokenStore(Context context) {
        try {
            MasterKey key = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            preferences = EncryptedSharedPreferences.create(context, "secure-session", key,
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
        preferences.edit().remove(KEY).commit();
    }
}
