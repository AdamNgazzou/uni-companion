package tn.horizon.unicompanion;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AccessPolicyTest {
    @Test
    public void studentCannotModerateOrAddCourses() {
        assertFalse(AccessPolicy.canModerate(AccessPolicy.STUDENT));
        assertFalse(AccessPolicy.canAddCourse(AccessPolicy.STUDENT));
        assertTrue(AccessPolicy.canEnroll(AccessPolicy.STUDENT));
        assertFalse(AccessPolicy.isAdmin(AccessPolicy.STUDENT));
    }

    @Test
    public void administratorCanModerateAndAddCourses() {
        assertTrue(AccessPolicy.canModerate(AccessPolicy.ADMIN));
        assertTrue(AccessPolicy.canAddCourse(AccessPolicy.ADMIN));
        assertTrue(AccessPolicy.isAdmin(AccessPolicy.ADMIN));
    }

    @Test
    public void unknownRoleHasNoPrivileges() {
        assertFalse(AccessPolicy.canModerate(null));
        assertFalse(AccessPolicy.canAddCourse(""));
        assertFalse(AccessPolicy.canEnroll("teacher"));
    }
}
