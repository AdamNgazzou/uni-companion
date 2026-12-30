package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import java.io.IOException;

/** The server could not be reached. Only this, never an error status, falls back to the cache. */
public class OfflineException extends IOException {
    public OfflineException(String message, Throwable cause) {
        super(message, cause);
    }
}
