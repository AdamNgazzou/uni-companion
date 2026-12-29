package tn.horizon.unicompanion;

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
