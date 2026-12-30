package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

/** Last good responses per account, read only when the server can't be reached. */
public interface ResponseCache {
    void put(String account, String key, String json);

    String get(String account, String key);

    void putBytes(String account, String key, byte[] bytes);

    byte[] getBytes(String account, String key);

    /** Sign-out removes everything stored for that account. */
    void clear(String account);
}
