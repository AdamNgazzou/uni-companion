package tn.horizon.unicompanion.data;

/** Last good responses per account, read only when the server can't be reached. */
public interface ResponseCache {
    void put(String account, String key, String json);

    String get(String account, String key);

    void putBytes(String account, String key, byte[] bytes);

    byte[] getBytes(String account, String key);

    /** Sign-out removes everything stored for that account. */
    void clear(String account);
}
