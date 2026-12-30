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
import android.widget.Button;

import org.json.JSONArray;
import org.json.JSONObject;

import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** ReportsScreen in features/community-personal.tsx. Administrators only. */
public class ReportsActivity extends PageActivity {
    private ListPage list;

    @Override
    protected void create(Bundle savedInstanceState) {
        if (!AccessPolicy.canModerate(role)) {
            finish();
            return;
        }
        title(getString(R.string.community_reports));
        page.body(getString(R.string.reports_intro));
        list = new ListPage(this, page, p -> "/community/reports?page=" + p, (items, data) -> {
            JSONArray rows = data.optJSONArray("data");
            for (int i = 0; rows != null && i < rows.length(); i++) {
                JSONObject item = rows.optJSONObject(i);
                items.title(StudyUi.first(item.optString("title"), getString(R.string.reported_reply)));
                items.body(item.optString("body"));
                items.notice(getString(R.string.report_reason_line, item.optString("reason")), Ui.Tone.INFO);
                items.quiet(getString(R.string.open_conversation), 0, v -> PostUi.openThread(this, item.optString("threadId")));
                review(items, items.primary(getString(R.string.remove_reported), 0, null), item, "remove");
                review(items, items.quiet(getString(R.string.dismiss_report), 0, null), item, "dismiss");
            }
            if (rows == null || rows.length() == 0) {
                items.empty(getString(R.string.no_open_reports), getString(R.string.no_open_reports_body), null, null);
            }
            return rows != null && rows.length() == 20;
        });
        list.first();
    }

    private void review(Page items, Button button, JSONObject item, String action) {
        button.setOnClickListener(v -> {
            if (!AccessPolicy.canModerate(role)) {
                return;
            }
            button.setEnabled(false);
            load(() -> repository().send("PUT", "/community/reports/" + item.optString("id"),
                    new JSONObject().put("action", action)), r -> list.reload(), e -> {
                button.setEnabled(true);
                items.notice(Errors.text(this, e), Ui.Tone.ERROR);
            });
        });
    }
}
