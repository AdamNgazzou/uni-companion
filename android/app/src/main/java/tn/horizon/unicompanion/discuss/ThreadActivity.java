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
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import tn.horizon.unicompanion.model.Post;
import tn.horizon.unicompanion.ui.Ui;

/** ThreadScreen in features/community.tsx: the question, its replies, 30 a page. */
public class ThreadActivity extends BaseActivity {
    public static final String ID = "postId";
    /** Activity and My discussions open the replies page that holds the reply. */
    public static final String REPLY_PAGE = "replyPage";
    private static final int PAGE_SIZE = 30;

    private String id;
    private int page = 1;
    private Post thread;
    private boolean following;
    private int generation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thread);
        if (!readSession()) {
            return;
        }
        id = getIntent().getStringExtra(ID);
        page = Math.max(1, getIntent().getIntExtra(REPLY_PAGE, 1));
        Ui.header(this, getString(R.string.conversation));
        findViewById(R.id.reply).setOnClickListener(v -> startActivity(
                new Intent(this, ComposeActivity.class).putExtra(ComposeActivity.PARENT_ID, id)));
        findViewById(R.id.previous_page).setOnClickListener(v -> {
            page = Math.max(1, page - 1);
            loadReplies();
        });
        findViewById(R.id.next_page).setOnClickListener(v -> {
            page++;
            loadReplies();
        });
        if (account.demo()) {
            findViewById(R.id.follow_row).setVisibility(View.GONE);
        } else {
            BookmarkControl.bind(this, findViewById(R.id.bookmark), findViewById(R.id.thread_error), "thread", id);
            findViewById(R.id.follow).setOnClickListener(v -> toggleFollow());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (account != null) {
            // Coming back from the composer shows the new reply or the edit.
            loadThread();
        }
    }

    private void loadThread() {
        View state = findViewById(R.id.state);
        if (thread == null) {
            Ui.loading(state);
        }
        load(() -> repository().get("/community/posts/" + id), result -> {
            Ui.loaded(state, result.offline);
            thread = new Post(result.object());
            showThread();
            loadReplies();
            if (!account.demo()) {
                loadFollow();
            }
        }, error -> Ui.failed(state, Errors.text(this, error), v -> loadThread()));
    }

    private void showThread() {
        findViewById(R.id.thread).setVisibility(View.VISIBLE);
        findViewById(R.id.footer).setVisibility(thread.deleted ? View.GONE : View.VISIBLE);
        PostUi.identity(findViewById(R.id.identity), thread);
        ((TextView) findViewById(R.id.where)).setText(PostUi.where(this, thread));
        ((TextView) findViewById(R.id.title)).setText(thread.title);
        ((TextView) findViewById(R.id.body)).setText(thread.body);
        PostUi.votes(this, findViewById(R.id.votes), thread, false, findViewById(R.id.thread_error));
        Ui.bindNotice(findViewById(R.id.accepted), thread.acceptedReplyId == null ? null
                : getString(R.string.helpful_selected), Ui.Tone.SUCCESS);
        PostControls.bind(this, findViewById(R.id.controls), thread, this::loadThread);
        findViewById(R.id.sample).setVisibility(thread.sample ? View.VISIBLE : View.GONE);
        if (thread.deleted) {
            findViewById(R.id.follow_row).setVisibility(View.GONE);
        }
    }

    private void loadReplies() {
        View state = findViewById(R.id.replies_state);
        Ui.loading(state);
        int request = ++generation;
        load(() -> repository().get("/community/posts/" + id + "/replies?page=" + page), result -> {
            if (request != generation) {
                return;
            }
            Ui.loaded(state, result.offline);
            showReplies(new Post.Page(result.object()));
        }, error -> Ui.failed(state, Errors.text(this, error), v -> loadReplies()));
    }

    private void showReplies(Post.Page data) {
        ((TextView) findViewById(R.id.section_replies)).setText(
                getResources().getQuantityString(R.plurals.replies, data.total, data.total));
        LinearLayout list = findViewById(R.id.replies);
        list.removeAllViews();
        for (Post reply : data.posts) {
            View view = getLayoutInflater().inflate(R.layout.view_reply, list, false);
            PostUi.identity(view.findViewById(R.id.identity), reply);
            ((TextView) view.findViewById(R.id.reply_body)).setText(reply.body);
            PostUi.votes(this, view.findViewById(R.id.votes), reply, false, null);
            boolean accepted = reply.id.equals(thread.acceptedReplyId);
            Ui.bindNotice(view.findViewById(R.id.reply_notice),
                    accepted ? getString(R.string.helpful_reply) : null, Ui.Tone.SUCCESS);
            PostControls.bind(this, view.findViewById(R.id.controls), reply, this::loadThread);
            Button helpful = view.findViewById(R.id.mark_helpful);
            boolean canResolve = thread.mine && "Question".equals(thread.kind) && !thread.deleted
                    && !reply.deleted && !account.demo();
            helpful.setVisibility(canResolve ? View.VISIBLE : View.GONE);
            helpful.setText(accepted ? R.string.unmark_helpful : R.string.mark_helpful);
            helpful.setOnClickListener(v -> resolve(accepted ? null : reply.id));
            list.addView(view);
        }
        if (data.total == 0) {
            Ui.empty(list, getString(R.string.fresh_conversation), getString(R.string.fresh_conversation_body), null, null);
        }
        findViewById(R.id.paging).setVisibility(data.total > PAGE_SIZE ? View.VISIBLE : View.GONE);
        findViewById(R.id.previous_page).setEnabled(page > 1);
        findViewById(R.id.next_page).setEnabled(page * PAGE_SIZE < data.total);
        ((TextView) findViewById(R.id.page_number)).setText(getString(R.string.page_n, page));
    }

    private void resolve(String replyId) {
        load(() -> repository().send("PUT", "/community/posts/" + id + "/resolution",
                new JSONObject().put("replyId", replyId == null ? JSONObject.NULL : replyId)),
                result -> loadThread(),
                error -> Ui.bindNotice(findViewById(R.id.thread_error), Errors.text(this, error), Ui.Tone.ERROR));
    }

    private void loadFollow() {
        Button follow = findViewById(R.id.follow);
        follow.setEnabled(false);
        load(() -> repository().get("/community/posts/" + id + "/subscription"), result -> {
            following = result.object().optBoolean("following");
            follow.setText(following ? R.string.mute : R.string.follow);
            follow.setEnabled(true);
        }, error -> {
            follow.setText(R.string.retry_follow);
            follow.setEnabled(true);
        });
    }

    private void toggleFollow() {
        Button follow = findViewById(R.id.follow);
        follow.setEnabled(false);
        load(() -> repository().send("PUT", "/community/posts/" + id + "/subscription",
                new JSONObject().put("following", !following)), result -> loadFollow(), error -> {
            follow.setEnabled(true);
            Ui.bindNotice(findViewById(R.id.thread_error), Errors.text(this, error), Ui.Tone.ERROR);
        });
    }
}
