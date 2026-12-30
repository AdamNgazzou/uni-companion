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
import android.view.View;

import org.json.JSONObject;

import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** ProgressScreen in features/learning.tsx: real activity counts, revision and reminders. */
public class ProgressActivity extends PageActivity {
    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.your_learning));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (account != null) {
            render();
        }
    }

    private String amount(int plural, int count) {
        return getResources().getQuantityString(plural, count, count);
    }

    private void render() {
        page.clear();
        Ui.hero(page.inflate(R.layout.view_hero), getString(R.string.small_steps), getString(R.string.small_steps_body), false);
        View state = page.inflate(R.layout.view_state);
        Ui.loading(state);
        android.widget.LinearLayout area = new android.widget.LinearLayout(this);
        area.setOrientation(android.widget.LinearLayout.VERTICAL);
        page.add(area);
        Page counts = new Page(area);
        load(() -> repository().get("/learning/progress"), result -> {
            Ui.loaded(state, result.offline);
            JSONObject c = result.object();
            Page card = counts.in(counts.card(R.color.blue_soft));
            card.title(getString(R.string.attempted, amount(R.plurals.quizzes, c.optInt("quizzesAttempted"))));
            card.body(getString(R.string.quiz_attempts_line, amount(R.plurals.quiz_attempts, c.optInt("quizAttempts"))));
            card.body(getString(R.string.attempted, amount(R.plurals.written_tasks, c.optInt("writtenTasksAttempted"))));
            card.body(getString(R.string.attempted, amount(R.plurals.coding_labs, c.optInt("codingLabsAttempted"))));
            card.small(getString(R.string.submissions_line, amount(R.plurals.submissions, c.optInt("practiceAttempts")),
                    amount(R.plurals.tasks, c.optInt("assistedTasks"))));
            counts.row(R.drawable.ic_check_circle2, getString(R.string.marked_by_you, amount(R.plurals.tasks, c.optInt("selfCompletedTasks"))),
                    getString(R.string.marked_by_you_detail), v -> startActivity(new Intent(this, HistoryActivity.class)));
            counts.row(R.drawable.ic_sparkle, amount(R.plurals.feedback_conversations, c.optInt("feedbackConversations")),
                    getString(R.string.formative_on_saved), v -> startActivity(new Intent(this, TutorActivity.class)));
            counts.row(R.drawable.ic_history, amount(R.plurals.saved_sessions, c.optInt("savedSessions")),
                    getString(R.string.saved_sessions_detail), v -> startActivity(new Intent(this, HistoryActivity.class)));
        }, error -> Ui.failed(state, Errors.text(this, error), v -> render()));
        View revisionRow = page.row(R.drawable.ic_book_open, getString(R.string.revision_queue), getString(R.string.revision_queue_detail),
                v -> startActivity(new Intent(this, RevisionActivity.class)));
        load(() -> repository().get("/learning/revision").object(), revision -> Ui.rowDetail(revisionRow,
                getString(R.string.revision_due, revision.optInt("dueCount"))), error -> { });
        page.row(R.drawable.ic_bell, getString(R.string.study_reminders), getString(R.string.study_reminders_detail),
                v -> startActivity(new Intent(this, RemindersActivity.class)));
        page.notice(getString(R.string.scores_note), Ui.Tone.INFO);
    }
}
