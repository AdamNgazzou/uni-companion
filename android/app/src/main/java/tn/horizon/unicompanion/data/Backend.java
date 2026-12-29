package tn.horizon.unicompanion.data;

import org.json.JSONObject;

import java.util.UUID;

/**
 * The /api/v1 contract as the screens use it. {@link ApiClient} talks to the .NET server;
 * {@link DemoBackend} answers the same paths from the course app's SQLite data for the oral.
 * Results are JSONObject, JSONArray or null (204).
 */
public interface Backend {
    /**
     * {@code idempotencyKey} goes in the Idempotency-Key header, which creating posts, study
     * sessions and tutor turns require; a retry with the same key never creates a second one.
     */
    Object request(String method, String path, JSONObject body, String idempotencyKey)
            throws OfflineException, ApiException;

    default Object request(String method, String path, JSONObject body) throws OfflineException, ApiException {
        return request(method, path, body, null);
    }

    /** Raw bytes of a document, such as a PDF. */
    byte[] download(String path) throws OfflineException, ApiException;

    /** newKey() in runtime.ts: unique and within the server's allowed characters. */
    static String newKey() {
        return "android-" + UUID.randomUUID();
    }

    default JSONObject get(String path) throws OfflineException, ApiException {
        return (JSONObject) request("GET", path, null);
    }
}
