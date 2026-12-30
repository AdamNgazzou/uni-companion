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
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;

import tn.horizon.unicompanion.model.Post;
import tn.horizon.unicompanion.ui.FieldView;

/** MyDiscussionsScreen in features/community-personal.tsx, anonymous posts included. */
public class MyDiscussionsActivity extends PageActivity {
    private String kind = "threads";
    private String search = "";
    private ListPage list;

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.my_discussions));
        page.body(getString(R.string.my_discussions_intro));
        FieldView find = page.field(getString(R.string.find_discussion), InputType.TYPE_CLASS_TEXT, 100);
        find.input().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                search = s.toString().trim();
                list.first();
            }
        });
        page.chips(Arrays.asList(getString(R.string.my_threads), getString(R.string.my_replies)), 0, i -> {
            kind = i == 0 ? "threads" : "replies";
            list.first();
        });
        list = new ListPage(this, page, p -> "/accounts/me/discussions?kind=" + kind + "&page=" + p + "&q=" + Uri.encode(search),
                (items, data) -> {
                    JSONArray rows = data.optJSONArray("data");
                    for (int i = 0; rows != null && i < rows.length(); i++) {
                        JSONObject entry = rows.optJSONObject(i);
                        Post post = new Post(entry.optJSONObject("post"));
                        String threadId = entry.optString("threadId");
                        boolean reply = post.parentId != null;
                        String detail = (reply ? post.body.substring(0, Math.min(140, post.body.length())) + " · " : "")
                                + getString(post.anonymous ? R.string.anonymous_only_you : R.string.your_profile) + " · "
                                + (post.courseTitle == null ? getString(R.string.campus_life) : post.courseTitle);
                        items.row(post.anonymous ? R.drawable.ic_eye_off : R.drawable.ic_message_circle,
                                reply ? entry.optString("threadTitle") : post.title, detail,
                                v -> startActivity(new Intent(this, ThreadActivity.class).putExtra(ThreadActivity.ID, threadId)
                                        .putExtra(ThreadActivity.REPLY_PAGE, entry.optInt("replyPage", 1))));
                    }
                    if (rows == null || rows.length() == 0) {
                        items.empty(getString("threads".equals(kind) ? R.string.first_conversation_awaits : R.string.no_replies_yet),
                                getString(R.string.own_contributions), null, null);
                    }
                    return data.optInt("page", 1) * 20 < data.optInt("total");
                });
        list.first();
    }
}
