package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Answers by path, records every call, and can play the server going away. */
final class FakeTransport implements Transport {
    interface Handler {
        Response answer(String method, String path, Map<String, String> headers, String body) throws OfflineException;
    }

    final List<String> calls = Collections.synchronizedList(new ArrayList<>());
    final AtomicInteger refreshes = new AtomicInteger();
    volatile boolean offline;
    private final Handler handler;

    FakeTransport(Handler handler) {
        this.handler = handler;
    }

    @Override
    public Response send(String method, String url, Map<String, String> headers, byte[] body, boolean binary)
            throws OfflineException {
        String path = url.substring(url.indexOf("/api/v1") + "/api/v1".length());
        calls.add(method + " " + path + " " + headers.getOrDefault("Authorization", "-"));
        if (offline) {
            throw new OfflineException("offline", null);
        }
        if (path.equals("/accounts/refresh")) {
            refreshes.incrementAndGet();
        }
        return handler.answer(method, path, headers, body == null ? null : new String(body, StandardCharsets.UTF_8));
    }

    static Response json(int status, String body) {
        return new Response(status, body.getBytes(StandardCharsets.UTF_8));
    }
}
