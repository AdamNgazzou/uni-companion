package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

/** Where the refresh token lives between launches. The access token stays in memory. */
public interface TokenStore {
    String get();

    void set(String refreshToken);

    void clear();
}
