package tn.horizon.unicompanion.data;

import java.util.Map;

/** One HTTP exchange. The app uses {@link HttpTransport}; tests use a fake. */
public interface Transport {
    Response send(String method, String url, Map<String, String> headers, byte[] body, boolean binary)
            throws OfflineException;

    final class Response {
        public final int status;
        public final byte[] body;

        public Response(int status, byte[] body) {
            this.status = status;
            this.body = body == null ? new byte[0] : body;
        }
    }
}
