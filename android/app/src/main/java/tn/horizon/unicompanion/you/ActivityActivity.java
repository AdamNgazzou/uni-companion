package tn.horizon.unicompanion.you;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;

import tn.horizon.unicompanion.ui.Ui;

/** ActivityScreen in features/activity.tsx: replies, study results and reminders. */
public class ActivityActivity extends PageActivity {
    private boolean unread;
    private ListPage list;

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.activity));
        ImageButton settings = (ImageButton) getLayoutInflater().inflate(R.layout.view_icon_button,
                (FrameLayout) findViewById(R.id.header_right), false);
        settings.setImageResource(R.drawable.ic_settings);
        settings.setContentDescription(getString(R.string.activity_preferences));
        settings.setOnClickListener(v -> startActivity(new Intent(this, ActivitySettingsActivity.class)));
        ((FrameLayout) findViewById(R.id.header_right)).addView(settings);
        page.body(getString(R.string.activity_intro));
        page.chips(Arrays.asList(getString(R.string.all), getString(R.string.unread)), 0, i -> {
            unread = i == 1;
            list.first();
        });
        list = new ListPage(this, page, p -> "/activity?unread=" + unread + "&page=" + p, (items, data) -> {
            if (data.optInt("unreadCount") > 0) {
                Button readAll = items.quiet(getString(R.string.mark_all_read), 0, null);
                readAll.setOnClickListener(v -> {
                    readAll.setEnabled(false);
                    load(() -> repository().send("PUT", "/activity/read-all", null), r -> list.reload(), e -> {
                        readAll.setEnabled(true);
                        items.notice(Errors.text(this, e), Ui.Tone.ERROR);
                    });
                });
            }
            JSONArray rows = data.optJSONArray("data");
            for (int i = 0; rows != null && i < rows.length(); i++) {
                JSONObject item = rows.optJSONObject(i);
                boolean read = !item.isNull("readAt") && !item.optString("readAt").isEmpty();
                String when = (read ? "" : getString(R.string.unread_prefix)) + PostUi.date(item.optString("updatedAt"));
                android.view.View row = items.row(iconFor(item.optString("kind")), item.optString("title"),
                        item.optString("detail") + "\n" + when, v -> open(item.optString("id")));
                row.setContentDescription((read ? getString(R.string.read) : getString(R.string.unread)) + ". "
                        + item.optString("title") + ". " + item.optString("detail"));
            }
            if (rows == null || rows.length() == 0) {
                items.empty(getString(unread ? R.string.all_caught_up : R.string.activity_starts),
                        getString(R.string.activity_empty_body), null, null);
            }
            items.quiet(getString(R.string.refresh_activity), R.drawable.ic_refresh_cw, v -> list.reload());
            return data.optInt("page", 1) * 20 < data.optInt("total");
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null) {
            list.reload();
        }
    }

    private static int iconFor(String kind) {
        switch (kind) {
            case "revision_reminder": return R.drawable.ic_bell;
            case "reply": return R.drawable.ic_message_circle;
            case "upvote": return R.drawable.ic_arrow_up;
            case "study_failed": return R.drawable.ic_alert_circle;
            default: return R.drawable.ic_check_circle2;
        }
    }

    /** openActivity(): find where it points, mark it read, then go there. */
    private void open(String id) {
        load(() -> {
            JSONObject destination = repository().get("/activity/" + id + "/destination").object();
            repository().send("PUT", "/activity/" + id + "/read", null);
            return destination;
        }, destination -> {
            String kind = destination.optString("kind");
            String target = destination.optString("id");
            if ("revision".equals(kind)) {
                startActivity(new Intent(this, RevisionActivity.class));
            } else if ("study".equals(kind)) {
                startActivity(new Intent(this, JobActivity.class).putExtra(JobActivity.ID, target));
            } else {
                startActivity(new Intent(this, ThreadActivity.class).putExtra(ThreadActivity.ID, target)
                        .putExtra(ThreadActivity.REPLY_PAGE, destination.optInt("replyPage", 1)));
            }
        }, error -> page.notice(Errors.text(this, error), Ui.Tone.ERROR));
    }
}
