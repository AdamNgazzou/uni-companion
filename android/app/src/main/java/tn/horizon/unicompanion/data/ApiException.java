package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

/** The server answered with an error status. {@code code} is its message or problem title. */
public class ApiException extends Exception {
    public final int status;
    public final String code;

    public ApiException(int status, String code) {
        super(status + " " + code);
        this.status = status;
        this.code = code;
    }
}
