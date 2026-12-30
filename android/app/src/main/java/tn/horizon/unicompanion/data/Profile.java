package tn.horizon.unicompanion.data;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import tn.horizon.unicompanion.auth.AccessPolicy;

/** GET /accounts/me. */
public final class Profile {
    public final String id;
    public final String email;
    public final String displayName;
    public final String university;
    public final boolean admin;
    private final JSONObject source;

    private Profile(JSONObject source) {
        this.source = source;
        id = source.optString("id");
        email = source.optString("email");
        displayName = source.optString("displayName");
        university = source.optString("university");
        JSONArray roles = source.optJSONArray("roles");
        boolean isAdmin = false;
        for (int i = 0; roles != null && i < roles.length(); i++) {
            isAdmin |= "Admin".equals(roles.optString(i));
        }
        admin = isAdmin;
    }

    public static Profile from(JSONObject json) {
        return new Profile(json);
    }

    public static Profile parse(String json) throws JSONException {
        return new Profile(new JSONObject(json));
    }

    public String role() {
        return admin ? AccessPolicy.ADMIN : AccessPolicy.STUDENT;
    }

    public String firstName() {
        String trimmed = displayName.trim();
        return trimmed.isEmpty() ? "" : trimmed.split("\\s+")[0];
    }

    public String json() {
        return source.toString();
    }
}
