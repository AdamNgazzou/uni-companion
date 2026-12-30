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

public class PasswordHasherTest {
    @Test
    public void samePasswordKeepsTheSameHash() {
        assertEquals(PasswordHasher.sha256("Student123"), PasswordHasher.sha256("Student123"));
    }

    @Test
    public void aDifferentPasswordDoesNotMatch() {
        assertFalse(PasswordHasher.sha256("Student123").equals(PasswordHasher.sha256("Admin123")));
    }

    @Test
    public void hashIsNotThePasswordItself() {
        assertFalse("Student123".equals(PasswordHasher.sha256("Student123")));
        assertEquals(64, PasswordHasher.sha256("Student123").length());
    }
}
