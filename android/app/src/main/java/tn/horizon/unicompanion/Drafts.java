package tn.horizon.unicompanion;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Composer drafts on this phone, per account and per conversation, like community/drafts.ts.
 * Signing out clears them.
 */
final class Drafts {
    private Drafts() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("drafts", Context.MODE_PRIVATE);
    }

    static JSONObject read(Context context, String account, String scope) {
        String json = store(context).getString(account + "|" + scope, null);
        try {
            return json == null ? null : new JSONObject(json);
        } catch (JSONException e) {
            return null;
        }
    }

    static void save(Context context, String account, String scope, JSONObject draft) {
        store(context).edit().putString(account + "|" + scope, draft.toString()).apply();
    }

    static void remove(Context context, String account, String scope) {
        store(context).edit().remove(account + "|" + scope).apply();
    }

    static void clearAll(Context context) {
        store(context).edit().clear().apply();
    }
}
