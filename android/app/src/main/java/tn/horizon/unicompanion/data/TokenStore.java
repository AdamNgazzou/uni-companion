package tn.horizon.unicompanion.data;

/** Where the refresh token lives between launches. The access token stays in memory. */
public interface TokenStore {
    String get();

    void set(String refreshToken);

    void clear();
}
