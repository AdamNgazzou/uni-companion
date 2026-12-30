package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONObject;
import org.junit.Test;

import tn.horizon.unicompanion.auth.AccessPolicy;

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
