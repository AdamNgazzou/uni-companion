package tn.horizon.unicompanion.data;

final class MemoryTokenStore implements TokenStore {
    volatile String value;

    MemoryTokenStore(String value) {
        this.value = value;
    }

    @Override
    public String get() {
        return value;
    }

    @Override
    public void set(String refreshToken) {
        value = refreshToken;
    }

    @Override
    public void clear() {
        value = null;
    }
}
