package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONObject;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Offline reads come from the account's own saved copy, and only when the server is away. */
public class RepositoryTest {
    private static final class MemoryCache implements ResponseCache {
        final Map<String, String> json = new HashMap<>();
        final Map<String, byte[]> bytes = new HashMap<>();

        @Override
        public void put(String account, String key, String value) {
            json.put(account + "|" + key, value);
        }

        @Override
        public String get(String account, String key) {
            return json.get(account + "|" + key);
        }

        @Override
        public void putBytes(String account, String key, byte[] value) {
            bytes.put(account + "|" + key, value);
        }

        @Override
        public byte[] getBytes(String account, String key) {
            return bytes.get(account + "|" + key);
        }

        @Override
        public void clear(String account) {
            json.keySet().removeIf(key -> key.startsWith(account + "|"));
            bytes.keySet().removeIf(key -> key.startsWith(account + "|"));
        }
    }

    private static final class ScriptedBackend implements Backend {
        Object answer = new JSONObject();
        Exception failure;

        @Override
        public Object request(String method, String path, JSONObject body, String key)
                throws OfflineException, ApiException {
            if (failure instanceof OfflineException) {
                throw (OfflineException) failure;
            }
            if (failure instanceof ApiException) {
                throw (ApiException) failure;
            }
            return answer;
        }

        @Override
        public byte[] download(String path) throws OfflineException, ApiException {
            if (failure instanceof OfflineException) {
                throw (OfflineException) failure;
            }
            return new byte[] {1, 2, 3};
        }
    }

    @Test
    public void offlineReadsReturnTheSavedCopyMarkedOffline() throws Exception {
        MemoryCache cache = new MemoryCache();
        ScriptedBackend backend = new ScriptedBackend();
        backend.answer = new JSONObject().put("title", "Machine Learning");
        Repository repository = new Repository(backend, cache, "amina");
        assertFalse(repository.get("/courses/1").offline);

        backend.failure = new OfflineException("away", null);
        Repository.Result result = repository.get("/courses/1");

        assertTrue(result.offline);
        assertEquals("Machine Learning", result.object().optString("title"));
    }

    @Test
    public void errorStatusesAreNeverAnsweredFromTheCache() throws Exception {
        MemoryCache cache = new MemoryCache();
        ScriptedBackend backend = new ScriptedBackend();
        Repository repository = new Repository(backend, cache, "amina");
        repository.get("/courses/1");

        backend.failure = new ApiException(404, "not_found");
        try {
            repository.get("/courses/1");
            fail("a 404 must reach the screen");
        } catch (ApiException e) {
            assertEquals(404, e.status);
        }
    }

    @Test
    public void anotherAccountNeverSeesTheSavedCopy() throws Exception {
        MemoryCache cache = new MemoryCache();
        ScriptedBackend backend = new ScriptedBackend();
        new Repository(backend, cache, "amina").get("/courses");

        backend.failure = new OfflineException("away", null);
        try {
            new Repository(backend, cache, "sami").get("/courses");
            fail("sami has no saved copy");
        } catch (OfflineException expected) {
            // Nothing from Amina's account.
        }
    }

    @Test
    public void signOutRemovesTheAccountsCopies() throws Exception {
        MemoryCache cache = new MemoryCache();
        ScriptedBackend backend = new ScriptedBackend();
        Repository amina = new Repository(backend, cache, "amina");
        amina.get("/courses");
        amina.document("/materials/m1/content");
        new Repository(backend, cache, "sami").get("/courses");

        amina.forget();

        assertNull(cache.get("amina", "/courses"));
        assertNull(cache.getBytes("amina", "/materials/m1/content"));
        assertEquals(1, cache.json.size());
    }

    @Test
    public void writesFailOfflineInsteadOfQueueing() {
        ScriptedBackend backend = new ScriptedBackend();
        backend.failure = new OfflineException("away", null);
        Repository repository = new Repository(backend, new MemoryCache(), "amina");
        try {
            repository.send("POST", "/courses/1/join", null);
            fail("expected offline");
        } catch (OfflineException expected) {
            // The screen shows the error; nothing is stored to send later.
        } catch (ApiException e) {
            fail("offline");
        }
    }

    @Test
    public void documentsAreReadOfflineFromTheirSavedCopy() throws Exception {
        MemoryCache cache = new MemoryCache();
        ScriptedBackend backend = new ScriptedBackend();
        Repository repository = new Repository(backend, cache, "amina");
        repository.document("/materials/m1/content");

        backend.failure = new OfflineException("away", null);

        assertEquals(3, repository.document("/materials/m1/content").length);
    }
}
