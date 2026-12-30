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
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;

import org.json.JSONException;
import org.json.JSONObject;

import tn.horizon.unicompanion.ui.Ui;

/** ActivitySettingsScreen in features/activity.tsx: what reaches the in-app inbox. */
public class ActivitySettingsActivity extends PageActivity {
    private static final String[] KEYS = {"replies", "followedThreads", "studyJobs", "upvotes"};
    private static final int[] LABELS = {R.string.pref_replies, R.string.pref_followed, R.string.pref_study, R.string.pref_upvotes};

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.activity_preferences));
        View state = page.inflate(R.layout.view_state);
        Ui.loading(state);
        load(() -> repository().get("/activity/preferences").object(), values -> {
            page.clear();
            form(values);
        }, error -> Ui.failed(state, Errors.text(this, error), v -> recreate()));
    }

    private void form(JSONObject values) {
        page.body(getString(R.string.preferences_intro));
        for (int i = 0; i < KEYS.length; i++) {
            String key = KEYS[i];
            View row = page.row(values.optBoolean(key) ? R.drawable.ic_check_circle2 : R.drawable.ic_plus, getString(LABELS[i]), null, null);
            row.setClickable(true);
            row.setOnClickListener(v -> {
                try {
                    values.put(key, !values.optBoolean(key));
                } catch (JSONException ignored) {
                    return;
                }
                ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(values.optBoolean(key)
                        ? R.drawable.ic_check_circle2 : R.drawable.ic_plus);
                row.setContentDescription(getString(LABELS[java.util.Arrays.asList(KEYS).indexOf(key)]) + ", "
                        + getString(values.optBoolean(key) ? R.string.on : R.string.off));
            });
            row.setContentDescription(getString(LABELS[i]) + ", " + getString(values.optBoolean(key) ? R.string.on : R.string.off));
        }
        Button save = page.primary(getString(R.string.save_preferences), 0, null);
        View result = page.notice(null, Ui.Tone.SUCCESS);
        save.setOnClickListener(v -> {
            save.setEnabled(false);
            load(() -> repository().send("PUT", "/activity/preferences", values), r -> {
                save.setEnabled(true);
                Ui.bindNotice(result, getString(R.string.preferences_saved), Ui.Tone.SUCCESS);
            }, error -> {
                save.setEnabled(true);
                Ui.bindNotice(result, Errors.text(this, error), Ui.Tone.ERROR);
            });
        });
        page.small(getString(R.string.preferences_inbox_note));
    }
}
