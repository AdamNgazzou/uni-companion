package tn.horizon.unicompanion;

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
