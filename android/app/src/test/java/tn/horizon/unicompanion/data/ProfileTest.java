package tn.horizon.unicompanion.data;

import org.json.JSONObject;
import org.junit.Test;

import tn.horizon.unicompanion.AccessPolicy;

import static org.junit.Assert.assertEquals;

/** The server's roles decide the app's role checks. */
public class ProfileTest {
    @Test
    public void adminRoleMakesAnAdministrator() throws Exception {
        Profile profile = Profile.from(new JSONObject(
                "{\"id\":\"u2\",\"displayName\":\"Sami Trabelsi\",\"roles\":[\"Student\",\"Admin\"]}"));
        assertEquals(AccessPolicy.ADMIN, profile.role());
        assertEquals("Sami", profile.firstName());
    }

    @Test
    public void everyoneElseIsAStudent() throws Exception {
        assertEquals(AccessPolicy.STUDENT, Profile.from(new JSONObject("{\"roles\":[\"Student\"]}")).role());
        assertEquals(AccessPolicy.STUDENT, Profile.from(new JSONObject("{}")).role());
    }
}
