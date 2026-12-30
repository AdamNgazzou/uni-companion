package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

/** The signed-in person: who they are and where their data comes from. */
public final class Account {
    public enum Mode { SERVER, DEMO }

    public final Mode mode;
    public final Profile profile;
    public final Repository repository;

    public Account(Mode mode, Profile profile, Repository repository) {
        this.mode = mode;
        this.profile = profile;
        this.repository = repository;
    }

    public boolean demo() {
        return mode == Mode.DEMO;
    }
}
