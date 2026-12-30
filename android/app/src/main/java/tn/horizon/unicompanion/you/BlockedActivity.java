package tn.horizon.unicompanion.you;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONObject;

import tn.horizon.unicompanion.ui.Ui;

/** BlockedScreen in features/community-personal.tsx: hidden profiles, tap to show again. */
public class BlockedActivity extends PageActivity {
    private ListPage list;

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.hidden_participants));
        page.body(getString(R.string.hidden_intro));
        list = new ListPage(this, page, p -> "/community/blocks?page=" + p, (items, data) -> {
            JSONArray rows = data.optJSONArray("data");
            for (int i = 0; rows != null && i < rows.length(); i++) {
                JSONObject item = rows.optJSONObject(i);
                items.row(R.drawable.ic_eye_off, item.optString("label"), getString(R.string.tap_to_show), v -> load(
                        () -> repository().send("DELETE", "/community/blocks/" + item.optString("id"), null),
                        r -> list.reload(), e -> items.notice(Errors.text(this, e), Ui.Tone.ERROR)));
            }
            if (rows == null || rows.length() == 0) {
                items.empty(getString(R.string.nothing_hidden), getString(R.string.nothing_hidden_body), null, null);
            }
            return data.optBoolean("hasMore");
        });
        list.first();
    }
}
