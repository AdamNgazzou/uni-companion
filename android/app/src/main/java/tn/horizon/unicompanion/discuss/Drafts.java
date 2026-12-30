package tn.horizon.unicompanion.discuss;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Composer drafts on this phone, per account and per conversation, like community/drafts.ts.
 * Signing out clears them.
 */
public final class Drafts {
    private Drafts() {
    }

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("drafts", Context.MODE_PRIVATE);
    }

    public static JSONObject read(Context context, String account, String scope) {
        String json = store(context).getString(account + "|" + scope, null);
        try {
            return json == null ? null : new JSONObject(json);
        } catch (JSONException e) {
            return null;
        }
    }

    public static void save(Context context, String account, String scope, JSONObject draft) {
        store(context).edit().putString(account + "|" + scope, draft.toString()).apply();
    }

    public static void remove(Context context, String account, String scope) {
        store(context).edit().remove(account + "|" + scope).apply();
    }

    public static void clearAll(Context context) {
        store(context).edit().clear().apply();
    }
}
