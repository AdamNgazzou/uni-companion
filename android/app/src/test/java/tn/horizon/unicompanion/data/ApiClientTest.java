package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** The token rules of mobile/src/api/client.ts, ported to ApiClient. */
public class ApiClientTest {
    private static final String TOKENS = "{\"accessToken\":\"access-2\",\"refreshToken\":\"refresh-2\",\"expiresIn\":900}";

    @Test
    public void signInKeepsTheRefreshTokenAndSendsTheAccessToken() throws Exception {
        MemoryTokenStore store = new MemoryTokenStore(null);
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> path.equals("/accounts/login")
                ? FakeTransport.json(200, TOKENS)
                : FakeTransport.json(200, "{\"id\":\"u1\"}"));
        ApiClient api = new ApiClient("http://server", transport, store);

        api.signIn("  amina@horizon.tn ", "secret");
        api.get("/accounts/me");

        assertEquals("refresh-2", store.get());
        assertTrue(transport.calls.get(1).endsWith("Bearer access-2"));
    }

    @Test
    public void anExpiredAccessTokenIsRefreshedOnceAndTheCallRetried() throws Exception {
        MemoryTokenStore store = new MemoryTokenStore("refresh-1");
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> {
            if (path.equals("/accounts/refresh")) {
                return FakeTransport.json(200, TOKENS);
            }
            boolean fresh = "Bearer access-2".equals(headers.get("Authorization"));
            return fresh ? FakeTransport.json(200, "{\"ok\":true}") : FakeTransport.json(401, "{}");
        });
        ApiClient api = new ApiClient("http://server", transport, store);

        assertTrue(api.get("/courses").optBoolean("ok"));
        assertEquals(1, transport.refreshes.get());
        assertEquals("refresh-2", store.get());
    }

    @Test
    public void concurrentCallsShareOneRefresh() throws Exception {
        MemoryTokenStore store = new MemoryTokenStore("refresh-1");
        CountDownLatch release = new CountDownLatch(1);
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> {
            if (path.equals("/accounts/refresh")) {
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return FakeTransport.json(200, TOKENS);
            }
            return FakeTransport.json(200, "{}");
        });
        ApiClient api = new ApiClient("http://server", transport, store);
        List<Thread> threads = new ArrayList<>();
        AtomicBoolean failed = new AtomicBoolean();
        for (int i = 0; i < 4; i++) {
            Thread thread = new Thread(() -> {
                try {
                    api.get("/courses");
                } catch (Exception e) {
                    failed.set(true);
                }
            });
            threads.add(thread);
            thread.start();
        }
        Thread.sleep(200);
        release.countDown();
        for (Thread thread : threads) {
            thread.join(5000);
        }

        assertFalse(failed.get());
        assertEquals(1, transport.refreshes.get());
    }

    @Test
    public void aRefusedRefreshTokenSignsOutAndTellsTheApp() {
        MemoryTokenStore store = new MemoryTokenStore("refresh-1");
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> FakeTransport.json(401, "{}"));
        ApiClient api = new ApiClient("http://server", transport, store);
        AtomicBoolean told = new AtomicBoolean();
        api.setSessionListener(() -> told.set(true));

        try {
            api.get("/courses");
            fail("expected 401");
        } catch (ApiException e) {
            assertEquals(401, e.status);
        } catch (OfflineException e) {
            fail("not offline");
        }
        assertNull(store.get());
        assertTrue(told.get());
    }

    @Test
    public void withoutASavedSessionNothingIsSent() throws Exception {
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> FakeTransport.json(200, "{}"));
        ApiClient api = new ApiClient("http://server", transport, new MemoryTokenStore(null));
        try {
            api.get("/courses");
            fail("expected sign_in_required");
        } catch (ApiException e) {
            assertEquals("sign_in_required", e.code);
        }
        assertTrue(transport.calls.isEmpty());
    }

    @Test
    public void anUnreachableServerIsOfflineNotAnError() {
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> FakeTransport.json(200, TOKENS));
        transport.offline = true;
        ApiClient api = new ApiClient("http://server", transport, new MemoryTokenStore("refresh-1"));
        try {
            api.get("/courses");
            fail("expected offline");
        } catch (OfflineException expected) {
            // The repository falls back to its saved copy only for this.
        } catch (ApiException e) {
            fail("offline must not be an ApiException");
        }
    }

    @Test
    public void signOutForgetsTheTokens() throws Exception {
        MemoryTokenStore store = new MemoryTokenStore(null);
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> FakeTransport.json(200, TOKENS));
        ApiClient api = new ApiClient("http://server", transport, store);
        api.signIn("a@horizon.tn", "secret");

        api.signOut();

        assertNull(store.get());
        assertFalse(api.hasSavedSession());
    }

    @Test
    public void theIdempotencyKeyTravelsWithTheRetry() throws Exception {
        List<String> keys = new ArrayList<>();
        java.util.concurrent.atomic.AtomicInteger posts = new java.util.concurrent.atomic.AtomicInteger();
        FakeTransport transport = new FakeTransport((method, path, headers, body) -> {
            if (path.equals("/accounts/refresh")) {
                return FakeTransport.json(200, TOKENS);
            }
            keys.add(headers.get("Idempotency-Key"));
            // The first attempt meets an expired token; the retry succeeds.
            return posts.getAndIncrement() == 0 ? FakeTransport.json(401, "{}") : FakeTransport.json(201, "{\"id\":\"p1\"}");
        });
        ApiClient api = new ApiClient("http://server", transport, new MemoryTokenStore("refresh-1"));

        Object created = api.request("POST", "/community/posts", new org.json.JSONObject().put("body", "hi"), "android-key-1");

        assertEquals("p1", ((org.json.JSONObject) created).optString("id"));
        assertEquals(2, keys.size());
        assertEquals("android-key-1", keys.get(0));
        assertEquals("android-key-1", keys.get(1));
    }

    @Test
    public void validationProblemsBecomeTheErrorText() {
        String detail = ApiClient.problem(("{\"title\":\"Bad\",\"errors\":{\"Email\":[\"Email is taken.\"]}}")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals("Email is taken.", detail);
        assertEquals("request_failed", ApiClient.problem(new byte[0]));
    }
}
