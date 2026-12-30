package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

final class MemoryTokenStore implements TokenStore {
    volatile String value;

    MemoryTokenStore(String value) {
        this.value = value;
    }

    @Override
    public String get() {
        return value;
    }

    @Override
    public void set(String refreshToken) {
        value = refreshToken;
    }

    @Override
    public void clear() {
        value = null;
    }
}
