package tn.horizon.unicompanion.auth;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

/**
 * Role rules with no Android dependency, so the oral's permission checks can be unit-tested.
 */
public final class AccessPolicy {
    public static final String ADMIN = "admin";
    public static final String STUDENT = "student";

    private AccessPolicy() {
    }

    public static boolean isAdmin(String role) {
        return ADMIN.equals(role);
    }

    public static boolean canModerate(String role) {
        return isAdmin(role);
    }

    public static boolean canAddCourse(String role) {
        return isAdmin(role);
    }

    public static boolean canEnroll(String role) {
        return STUDENT.equals(role) || ADMIN.equals(role);
    }
}
