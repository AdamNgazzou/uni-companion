package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Reads go to the backend and, for a server account, are kept per account. When the server
 * can't be reached the last saved copy is returned and marked offline. Error statuses are
 * never answered from the cache, and writes are never queued: offline they fail.
 */
public final class Repository {
    public static final class Result {
        public final Object value;
        public final boolean offline;

        Result(Object value, boolean offline) {
            this.value = value;
            this.offline = offline;
        }

        public JSONObject object() {
            return (JSONObject) value;
        }
    }

    private final Backend backend;
    private final ResponseCache cache;
    private final String account;
    private volatile boolean closed;

    /** {@code cache} is null for the demo, which is already local. */
    public Repository(Backend backend, ResponseCache cache, String account) {
        this.backend = backend;
        this.cache = cache;
        this.account = account;
    }

    public Backend backend() {
        return backend;
    }

    public Result get(String path) throws OfflineException, ApiException {
        try {
            Object value = backend.request("GET", path, null);
            if (cache != null && value != null && !closed) {
                cache.put(account, path, value.toString());
            }
            return new Result(value, false);
        } catch (OfflineException e) {
            String saved = cache == null ? null : cache.get(account, path);
            if (saved == null) {
                throw e;
            }
            try {
                return new Result(new JSONTokener(saved).nextValue(), true);
            } catch (JSONException broken) {
                throw e;
            }
        }
    }

    public Object send(String method, String path, JSONObject body) throws OfflineException, ApiException {
        return backend.request(method, path, body, null);
    }

    public Object send(String method, String path, JSONObject body, String idempotencyKey)
            throws OfflineException, ApiException {
        return backend.request(method, path, body, idempotencyKey);
    }

    public byte[] document(String path) throws OfflineException, ApiException {
        try {
            byte[] bytes = backend.download(path);
            if (cache != null && !closed) {
                cache.putBytes(account, path, bytes);
            }
            return bytes;
        } catch (OfflineException e) {
            byte[] saved = cache == null ? null : cache.getBytes(account, path);
            if (saved == null) {
                throw e;
            }
            return saved;
        }
    }

    /** Sign-out: removes the account's copies, and late answers are no longer saved. */
    public void forget() {
        closed = true;
        if (cache != null) {
            cache.clear(account);
        }
    }
}
