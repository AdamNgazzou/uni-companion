package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;

/**
 * Java port of mobile/src/api/client.ts: the access token in memory, the refresh token in a
 * {@link TokenStore}, and one shared refresh when several calls meet a 401 at once.
 * Calls block, so run them off the main thread.
 */
public final class ApiClient implements Backend {
    public interface SessionListener {
        /** The refresh token was refused: the person has to sign in again. */
        void onInvalidSession();
    }

    private final Object lock = new Object();
    private final String origin;
    private final Transport transport;
    private final TokenStore store;
    private volatile String access;
    /** Bumped on every sign-in and sign-out: answers to an older session are thrown away. */
    private volatile int epoch;
    /** A refresh that just failed offline is shared with the callers waiting behind it. */
    private OfflineException recentRefreshFailure;
    private long recentRefreshFailureAt;
    private volatile SessionListener listener = () -> { };

    public ApiClient(String origin, Transport transport, TokenStore store) {
        this.origin = origin;
        this.transport = transport;
        this.store = store;
    }

    public void setSessionListener(SessionListener listener) {
        this.listener = listener;
    }

    public String origin() {
        return origin;
    }

    public boolean hasSavedSession() {
        return store.get() != null;
    }

    public void signIn(String email, String password) throws OfflineException, ApiException {
        synchronized (lock) {
            clearLocked();
            JSONObject body = new JSONObject();
            put(body, "email", email.trim());
            put(body, "password", password);
            adopt((JSONObject) exchange("POST", "/accounts/login", body, null, null, false), epoch);
        }
    }

    /**
     * Signs out on this device: the tokens are forgotten, as in the React Native app. It doesn't
     * wait for the lock, so a slow refresh can't hold up the main thread; the epoch makes that
     * refresh's answer void.
     */
    public void signOut() {
        clearLocked();
    }

    @Override
    public Object request(String method, String path, JSONObject body, String idempotencyKey)
            throws OfflineException, ApiException {
        return call(method, path, body, idempotencyKey, true, false);
    }

    /** For the account pages that work signed out: register, confirmation, password reset. */
    public Object requestAnonymous(String method, String path, JSONObject body)
            throws OfflineException, ApiException {
        return call(method, path, body, null, false, false);
    }

    @Override
    public byte[] download(String path) throws OfflineException, ApiException {
        return (byte[]) call("GET", path, null, null, true, true);
    }

    private Object call(String method, String path, JSONObject body, String key, boolean authenticated,
                        boolean binary)
            throws OfflineException, ApiException {
        if (!path.startsWith("/") || path.startsWith("//") || path.contains("..")) {
            throw new IllegalArgumentException("Invalid API path");
        }
        int session = epoch;
        if (authenticated && access == null) {
            renew(null, session);
        }
        String used = access;
        try {
            return current(session, exchange(method, path, body, key, authenticated ? used : null, binary));
        } catch (ApiException e) {
            if (!authenticated || e.status != 401) {
                throw e;
            }
            renew(used, session);
            // Same method, body and Idempotency-Key, retried once with the new token.
            return current(session, exchange(method, path, body, key, access, binary));
        }
    }

    /**
     * Refreshes unless another call already replaced the token that failed, so concurrent 401s
     * share one refresh.
     */
    private void renew(String failed, int session) throws OfflineException, ApiException {
        synchronized (lock) {
            if (session != epoch) {
                throw new ApiException(401, "session_changed");
            }
            if (access != null && !Objects.equals(access, failed)) {
                return;
            }
            if (recentRefreshFailure != null && System.currentTimeMillis() - recentRefreshFailureAt < 3000) {
                throw recentRefreshFailure;
            }
            String token = store.get();
            if (token == null) {
                throw new ApiException(401, "sign_in_required");
            }
            JSONObject body = new JSONObject();
            put(body, "refreshToken", token);
            try {
                adopt((JSONObject) exchange("POST", "/accounts/refresh", body, null, null, false), session);
                recentRefreshFailure = null;
            } catch (OfflineException e) {
                recentRefreshFailure = e;
                recentRefreshFailureAt = System.currentTimeMillis();
                throw e;
            } catch (ApiException e) {
                if (e.status == 401) {
                    clearLocked();
                    listener.onInvalidSession();
                }
                throw e;
            }
        }
    }

    /** Drops an answer that arrived after the session it belongs to ended. */
    private Object current(int session, Object value) throws ApiException {
        if (session != epoch) {
            throw new ApiException(401, "session_changed");
        }
        return value;
    }

    private void adopt(JSONObject tokens, int session) throws ApiException {
        if (session != epoch) {
            throw new ApiException(401, "session_changed");
        }
        String refresh = tokens == null ? null : tokens.optString("refreshToken", null);
        String next = tokens == null ? null : tokens.optString("accessToken", null);
        if (refresh == null || next == null) {
            throw new ApiException(502, "invalid_token_response");
        }
        store.set(refresh);
        if (session != epoch) {
            // Signed out while saving: don't leave this token behind.
            store.clear();
            throw new ApiException(401, "session_changed");
        }
        access = next;
    }

    private void clearLocked() {
        epoch++;
        access = null;
        recentRefreshFailure = null;
        store.clear();
    }

    private Object exchange(String method, String path, JSONObject body, String key, String token,
                            boolean binary) throws OfflineException, ApiException {
        Map<String, String> headers = new HashMap<>();
        if (key != null) {
            headers.put("Idempotency-Key", key);
        }
        headers.put("Accept", binary ? "*/*" : "application/json");
        if (body != null) {
            headers.put("Content-Type", "application/json");
        }
        if (token != null) {
            headers.put("Authorization", "Bearer " + token);
        }
        byte[] bytes = body == null ? null : body.toString().getBytes(StandardCharsets.UTF_8);
        Transport.Response response = transport.send(method, origin + "/api/v1" + path, headers, bytes, binary);
        if (response.status >= 400) {
            throw new ApiException(response.status, problem(response.body));
        }
        if (binary) {
            return response.body;
        }
        if (response.status == 204 || response.body.length == 0) {
            return null;
        }
        try {
            return new JSONTokener(new String(response.body, StandardCharsets.UTF_8)).nextValue();
        } catch (JSONException e) {
            throw new ApiException(502, "invalid_response");
        }
    }

    /** Same order as client.ts: validation errors, then title, then message. */
    static String problem(byte[] body) {
        try {
            JSONObject problem = new JSONObject(new String(body, StandardCharsets.UTF_8));
            JSONObject errors = problem.optJSONObject("errors");
            if (errors != null) {
                StringBuilder detail = new StringBuilder();
                for (Iterator<String> keys = errors.keys(); keys.hasNext(); ) {
                    JSONArray messages = errors.optJSONArray(keys.next());
                    for (int i = 0; messages != null && i < messages.length(); i++) {
                        if (detail.length() > 0) {
                            detail.append(' ');
                        }
                        detail.append(messages.optString(i));
                    }
                }
                if (detail.length() > 0) {
                    return detail.toString();
                }
            }
            String title = problem.optString("title", "");
            if (!title.isEmpty()) {
                return title;
            }
            String message = problem.optString("message", "");
            return message.isEmpty() ? "request_failed" : message;
        } catch (JSONException e) {
            return "request_failed";
        }
    }

    static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
