package tn.horizon.unicompanion.discuss;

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
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

import tn.horizon.unicompanion.data.Backend;
import tn.horizon.unicompanion.model.Course;
import tn.horizon.unicompanion.model.Post;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/**
 * Composer in features/community.tsx: start a conversation, reply, or edit your own post.
 * The text is saved as a draft while typing; the same request key is reused on retry so a
 * slow network can't post twice.
 */
public class ComposeActivity extends BaseActivity {
    public static final String PARENT_ID = "parentId";
    public static final String EDIT_ID = "editId";

    private String parentId;
    private String editId;
    private String scope;
    private String courseId = "";
    private String kind = "Question";
    private boolean anonymous;
    private boolean anonymousOriginally;
    private String requestKey = Backend.newKey();
    private String lastPayload;
    private boolean confirmDiscard;
    private boolean ready;
    private boolean editingReply;
    private FieldView title;
    private FieldView body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_compose);
        if (!readSession()) {
            return;
        }
        Intent intent = getIntent();
        parentId = intent.getStringExtra(PARENT_ID);
        editId = intent.getStringExtra(EDIT_ID);
        String course = intent.getStringExtra(Session.COURSE_ID);
        courseId = course == null ? "" : course;
        scope = editId != null ? "edit:" + editId : parentId != null ? "reply:" + parentId
                : "new:" + (courseId.isEmpty() ? "campus" : courseId);
        title = findViewById(R.id.title);
        body = findViewById(R.id.body);

        boolean replying = parentId != null;
        Ui.header(this, getString(editId != null ? R.string.edit_contribution
                : replying ? R.string.your_reply : R.string.start_conversation));
        ((TextView) findViewById(R.id.heading)).setText(replying ? R.string.reply_heading : R.string.compose_heading);
        body.setLabel(getString(replying ? R.string.your_reply : R.string.your_message));
        ((Button) findViewById(R.id.submit)).setText(editId != null ? R.string.save_changes
                : replying ? R.string.post_reply : R.string.post_to_campus);
        title.setVisibility(replying ? View.GONE : View.VISIBLE);
        findViewById(R.id.new_thread).setVisibility(replying || editId != null ? View.GONE : View.VISIBLE);
        findViewById(R.id.anonymous).setVisibility(editId != null ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.section_where)).setText(R.string.where_belongs);

        ((RadioGroup) findViewById(R.id.kinds)).setOnCheckedChangeListener((group, checked) -> {
            kind = checked == R.id.kind_tip ? "Study tip" : checked == R.id.kind_discussion ? "Discussion" : "Question";
            saveDraft();
        });
        findViewById(R.id.anonymous).setOnClickListener(v -> {
            anonymous = !anonymous;
            renderAnonymous();
            saveDraft();
        });
        findViewById(R.id.submit).setOnClickListener(v -> submit());
        findViewById(R.id.discard).setOnClickListener(v -> discard());
        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                renderCount();
                saveDraft();
            }
        };
        title.input().addTextChangedListener(watcher);
        body.input().addTextChangedListener(watcher);

        if (replying) {
            load(() -> repository().get("/community/posts/" + parentId), result -> {
                TextView to = findViewById(R.id.replying_to);
                to.setText(getString(R.string.replying_to, new Post(result.object()).title));
                to.setVisibility(View.VISIBLE);
            }, error -> showError(Errors.text(this, error)));
        }
        if (editId != null) {
            load(() -> repository().get("/community/posts/" + editId + "/entry"), result -> {
                Post post = new Post(result.object());
                if (!post.mine || post.deleted) {
                    showError(getString(R.string.cannot_edit));
                    findViewById(R.id.submit).setEnabled(false);
                    return;
                }
                anonymousOriginally = post.anonymous;
                editingReply = post.parentId != null;
                title.setVisibility(editingReply ? View.GONE : View.VISIBLE);
                restore(post.title, post.body);
            }, error -> showError(Errors.text(this, error)));
        } else {
            restore("", "");
        }
        if (!replying && editId == null) {
            loadCourses();
        }
    }

    /** The saved draft wins over the starting text, as in the React Native composer. */
    private void restore(String initialTitle, String initialBody) {
        JSONObject draft = Drafts.read(this, account.profile.id, scope);
        if (draft != null) {
            title.setText(draft.optString("title"));
            body.setText(draft.optString("body"));
            kind = draft.optString("kind", kind);
            courseId = draft.optString("courseId", courseId);
            anonymous = draft.optBoolean("anonymous");
            requestKey = draft.optString("requestKey", requestKey);
            lastPayload = draft.isNull("lastPayload") ? null : draft.optString("lastPayload", null);
        } else {
            title.setText(initialTitle);
            body.setText(initialBody);
        }
        ((RadioGroup) findViewById(R.id.kinds)).check("Study tip".equals(kind) ? R.id.kind_tip
                : "Discussion".equals(kind) ? R.id.kind_discussion : R.id.kind_question);
        ready = true;
        renderAnonymous();
        renderCount();
        Ui.bindNotice(findViewById(R.id.edit_note), editId == null ? null : getString(
                anonymousOriginally ? R.string.edit_keeps_anonymous : R.string.edit_keeps_profile), Ui.Tone.INFO);
    }

    private void loadCourses() {
        load(() -> repository().get("/courses?limit=100"), result -> {
            RadioGroup group = findViewById(R.id.courses);
            group.setOnCheckedChangeListener(null);
            group.removeAllViews();
            List<Course> courses = Course.list(result.object());
            // Demo threads always belong to a course; there is no campus-wide feed in SQLite.
            if (account.demo()) {
                if (courseId.isEmpty() && !courses.isEmpty()) {
                    courseId = courses.get(0).id;
                }
            } else {
                group.addView(chip(group, getString(R.string.campus_life), ""));
            }
            for (Course course : courses) {
                group.addView(chip(group, course.title, course.id));
            }
            group.setOnCheckedChangeListener((radio, checked) -> {
                RadioButton chosen = radio.findViewById(checked);
                courseId = chosen == null ? "" : (String) chosen.getTag();
                saveDraft();
            });
        }, error -> showError(Errors.text(this, error)));
    }

    private RadioButton chip(RadioGroup group, String label, String id) {
        RadioButton chip = (RadioButton) getLayoutInflater().inflate(R.layout.view_chip, group, false);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(id);
        chip.setChecked(id.equals(courseId));
        return chip;
    }

    private void renderAnonymous() {
        View toggle = findViewById(R.id.anonymous);
        toggle.setActivated(anonymous);
        toggle.setContentDescription(getString(R.string.post_anonymously) + ", "
                + getString(anonymous ? R.string.on : R.string.off));
        ((ImageView) findViewById(R.id.anonymous_icon)).setImageResource(
                anonymous ? R.drawable.ic_eye_off : R.drawable.ic_user_round);
        findViewById(R.id.anonymous_check).setVisibility(anonymous ? View.VISIBLE : View.INVISIBLE);
        ((TextView) findViewById(R.id.anonymous_detail)).setText(anonymous
                ? getString(R.string.shown_anonymous) : getString(R.string.shown_as, account.profile.displayName));
        findViewById(R.id.anonymous_note).setVisibility(anonymous ? View.VISIBLE : View.GONE);
    }

    private void renderCount() {
        ((TextView) findViewById(R.id.count)).setText(getString(R.string.char_count, body.rawText().length(), 8000));
    }

    private JSONObject draft() throws JSONException {
        return new JSONObject().put("title", title.rawText()).put("body", body.rawText()).put("kind", kind)
                .put("courseId", courseId).put("anonymous", anonymous).put("requestKey", requestKey)
                .put("lastPayload", lastPayload == null ? JSONObject.NULL : lastPayload);
    }

    private void saveDraft() {
        if (!ready) {
            return;
        }
        try {
            Drafts.save(this, account.profile.id, scope, draft());
        } catch (JSONException ignored) {
            // Only plain strings and booleans go in; this can't happen.
        }
    }

    private void submit() {
        boolean replying = parentId != null;
        String text = body.text();
        boolean needsTitle = !replying && !editingReply;
        if (text.isEmpty() || (needsTitle && title.text().isEmpty())) {
            showError(getString(R.string.compose_required));
            return;
        }
        JSONObject payload;
        try {
            payload = editId != null ? new JSONObject().put("title", editingReply ? JSONObject.NULL : title.text()).put("body", text)
                    : new JSONObject().put("body", text).put("isAnonymous", anonymous);
            if (!replying && editId == null) {
                payload.put("title", title.text()).put("kind", kind)
                        .put("courseId", courseId.isEmpty() ? JSONObject.NULL : courseId);
            }
        } catch (JSONException e) {
            return;
        }
        // A changed message gets a new key; an unchanged retry reuses the old one.
        String serialized = payload.toString();
        if (lastPayload != null && !lastPayload.equals(serialized)) {
            requestKey = Backend.newKey();
        }
        lastPayload = serialized;
        saveDraft();
        String key = requestKey;
        String path = editId != null ? "/community/posts/" + editId
                : replying ? "/community/posts/" + parentId + "/replies" : "/community/posts";
        Button submit = findViewById(R.id.submit);
        submit.setEnabled(false);
        load(() -> repository().send(editId != null ? "PATCH" : "POST", path, payload, key), result -> {
            ready = false;
            Drafts.remove(this, account.profile.id, scope);
            if (editId == null && !replying && result instanceof JSONObject) {
                PostUi.openThread(this, ((JSONObject) result).optString("id"));
            }
            finish();
        }, error -> {
            submit.setEnabled(true);
            showError(Errors.text(this, error));
        });
    }

    private void discard() {
        if (!confirmDiscard) {
            confirmDiscard = true;
            ((Button) findViewById(R.id.discard)).setText(R.string.confirm_discard);
            return;
        }
        confirmDiscard = false;
        ((Button) findViewById(R.id.discard)).setText(R.string.discard_draft);
        Drafts.remove(this, account.profile.id, scope);
        ready = false;
        title.setText("");
        body.setText("");
        requestKey = Backend.newKey();
        lastPayload = null;
        ready = true;
    }

    private void showError(String message) {
        Ui.bindNotice(findViewById(R.id.error), message, Ui.Tone.ERROR);
    }
}
