package tn.horizon.unicompanion.data;

import java.io.IOException;

/** The server could not be reached. Only this, never an error status, falls back to the cache. */
public class OfflineException extends IOException {
    public OfflineException(String message, Throwable cause) {
        super(message, cause);
    }
}
