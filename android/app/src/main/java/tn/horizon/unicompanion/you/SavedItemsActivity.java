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

import org.json.JSONArray;
import org.json.JSONObject;

import tn.horizon.unicompanion.ui.Ui;

/** SavedItemsScreen in features/community-personal.tsx: bookmarked threads and resources. */
public class SavedItemsActivity extends PageActivity {
    private ListPage list;

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.saved_items));
        page.body(getString(R.string.saved_items_intro));
        list = new ListPage(this, page, p -> "/bookmarks?page=" + p, (items, data) -> {
            JSONArray rows = data.optJSONArray("data");
            for (int i = 0; rows != null && i < rows.length(); i++) {
                JSONObject item = rows.optJSONObject(i);
                boolean thread = "thread".equals(item.optString("kind"));
                items.row(thread ? R.drawable.ic_message_circle : R.drawable.ic_file_text, item.optString("title"),
                        getString(thread ? R.string.saved_discussion : R.string.saved_resource), v -> open(item));
                items.quiet(getString(R.string.remove_bookmark), 0, v -> load(() -> repository().send("DELETE",
                        "/bookmarks/" + item.optString("kind") + "/" + item.optString("targetId"), null),
                        r -> list.reload(), e -> items.notice(Errors.text(this, e), Ui.Tone.ERROR)));
            }
            if (rows == null || rows.length() == 0) {
                items.empty(getString(R.string.keep_close), getString(R.string.keep_close_body), null, null);
            }
            return data.optBoolean("hasMore");
        });
        list.first();
    }

    private void open(JSONObject item) {
        if ("thread".equals(item.optString("kind"))) {
            PostUi.openThread(this, item.optString("targetId"));
        } else if ("application/pdf".equals(item.optString("contentType")) && !item.isNull("currentVersionId")) {
            startActivity(new Intent(this, MaterialActivity.class)
                    .putExtra(Session.MATERIAL_ID, item.optString("targetId"))
                    .putExtra(Session.COURSE_ID, item.optString("courseId"))
                    .putExtra(Session.VERSION_ID, item.optString("currentVersionId"))
                    .putExtra(Session.TITLE, item.optString("title")));
        } else {
            startActivity(new Intent(this, CourseActivity.class).putExtra(Session.COURSE_ID, item.optString("courseId")));
        }
    }
}
