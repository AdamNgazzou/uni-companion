package tn.horizon.unicompanion.data;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

/** HttpURLConnection with the React Native client's timeouts: 25 s, or 60 s for documents. */
public final class HttpTransport implements Transport {
    /** Same mobile limit as the React Native reader. */
    static final int MAX_DOCUMENT_BYTES = 32 * 1024 * 1024;

    @Override
    public Response send(String method, String url, Map<String, String> headers, byte[] body, boolean binary)
            throws OfflineException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            int timeout = binary ? 60000 : 25000;
            connection.setConnectTimeout(Math.min(timeout, 10000));
            connection.setReadTimeout(timeout);
            connection.setRequestMethod(method);
            connection.setUseCaches(false);
            for (Map.Entry<String, String> header : headers.entrySet()) {
                connection.setRequestProperty(header.getKey(), header.getValue());
            }
            if (body != null) {
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(body.length);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body);
                }
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            return new Response(status, stream == null ? null : read(stream));
        } catch (IOException e) {
            throw new OfflineException("Could not reach " + url, e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static byte[] read(InputStream stream) throws IOException {
        try (InputStream in = stream; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                if (out.size() > MAX_DOCUMENT_BYTES) {
                    throw new IOException("Response larger than the 32 MB mobile limit");
                }
            }
            return out.toByteArray();
        }
    }
}
