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
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import tn.horizon.unicompanion.model.Post;
import tn.horizon.unicompanion.ui.CompanionButton;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/**
 * PostControls in features/forum-controls.tsx: edit or delete your own post, report or hide
 * someone else's. An administrator can also delete any contribution (the course's moderator
 * role); a student never sees that.
 */
public final class PostControls {
    private final BaseActivity activity;
    private final LinearLayout container;
    private final Post post;
    private final Runnable onChanged;
    private boolean expanded;
    private String confirm = "";

    private PostControls(BaseActivity activity, LinearLayout container, Post post, Runnable onChanged) {
        this.activity = activity;
        this.container = container;
        this.post = post;
        this.onChanged = onChanged;
    }

    public static void bind(BaseActivity activity, LinearLayout container, Post post, Runnable onChanged) {
        new PostControls(activity, container, post, onChanged).render(null, null);
    }

    private boolean canDelete() {
        return post.mine || AccessPolicy.canModerate(activity.role());
    }

    private void render(String notice, String error) {
        container.removeAllViews();
        if (post.deleted) {
            small(activity.getString(R.string.deleted_contribution));
            return;
        }
        if (post.edited) {
            small(activity.getString(R.string.edited));
        }
        boolean demo = activity.account().demo();
        // In the demo only deleting exists, and only for the author or an administrator.
        if (demo && !canDelete()) {
            return;
        }
        button(expanded ? R.string.close_options : post.mine ? R.string.manage_post : R.string.post_options,
                R.drawable.ic_more_horizontal, v -> {
                    expanded = !expanded;
                    confirm = "";
                    render(null, null);
                });
        if (expanded) {
            if (post.mine && !demo) {
                button(R.string.edit, R.drawable.ic_pencil, v -> activity.startActivity(
                        new Intent(activity, ComposeActivity.class).putExtra(ComposeActivity.EDIT_ID, post.id)));
            }
            if (canDelete()) {
                button(post.mine ? R.string.delete : R.string.moderator_delete, R.drawable.ic_trash2,
                        v -> ask("delete"));
            }
            if (!post.mine && !demo) {
                button(R.string.report, R.drawable.ic_flag, v -> ask("report"));
                button(post.anonymous ? R.string.hide_anonymous : R.string.hide_profile, 0, v -> ask("block"));
            }
        }
        FieldView reason = null;
        if ("delete".equals(confirm)) {
            body(activity.getString(post.mine ? R.string.delete_explained : R.string.moderator_delete_explained));
        } else if ("block".equals(confirm)) {
            body(activity.getString(post.anonymous ? R.string.hide_anonymous_explained : R.string.hide_profile_explained));
        } else if ("report".equals(confirm)) {
            reason = (FieldView) activity.getLayoutInflater().inflate(R.layout.view_report_field, container, false);
            container.addView(reason);
        }
        if (!confirm.isEmpty()) {
            FieldView field = reason;
            Button go = primary("delete".equals(confirm) ? R.string.confirm_delete
                    : "report".equals(confirm) ? R.string.send_report : R.string.confirm_hide);
            go.setOnClickListener(v -> act(go, field == null ? "" : field.text()));
            button(R.string.keep_as_is, 0, v -> ask(""));
        }
        if (notice != null) {
            Ui.notice(container, notice, Ui.Tone.SUCCESS);
        }
        if (error != null) {
            Ui.notice(container, error, Ui.Tone.ERROR);
        }
    }

    private void ask(String action) {
        confirm = action;
        render(null, null);
    }

    private void act(Button go, String reason) {
        String action = confirm;
        if ("report".equals(action) && reason.isEmpty()) {
            return;
        }
        if ("delete".equals(action) && !canDelete()) {
            return;
        }
        go.setEnabled(false);
        String path = "/community/posts/" + post.id + ("delete".equals(action) ? "" : "/" + action);
        activity.load(() -> activity.repository().send("delete".equals(action) ? "DELETE" : "POST", path,
                "report".equals(action) ? new JSONObject().put("reason", reason) : null), result -> {
            confirm = "";
            expanded = false;
            // Hiding someone leaves nothing to show here; a deletion is redacted in place.
            if ("block".equals(action)) {
                activity.finish();
                return;
            }
            render(activity.getString("report".equals(action) ? R.string.report_sent : R.string.deleted_notice), null);
            if (!"report".equals(action)) {
                onChanged.run();
            }
        }, failure -> render(null, Errors.text(activity, failure)));
    }

    private void small(String text) {
        TextView view = (TextView) activity.getLayoutInflater().inflate(R.layout.view_small_text, container, false);
        view.setText(text);
        container.addView(view);
    }

    private void body(String text) {
        TextView view = (TextView) activity.getLayoutInflater().inflate(R.layout.view_body_text, container, false);
        view.setText(text);
        container.addView(view);
    }

    private void button(int label, int icon, View.OnClickListener onClick) {
        CompanionButton button = (CompanionButton) activity.getLayoutInflater()
                .inflate(R.layout.view_quiet_button, container, false);
        button.setText(label);
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, icon, 0);
        button.setOnClickListener(onClick);
        container.addView(button);
    }

    private Button primary(int label) {
        Button button = (Button) activity.getLayoutInflater().inflate(R.layout.view_primary_button, container, false);
        button.setText(label);
        container.addView(button);
        return button;
    }
}
