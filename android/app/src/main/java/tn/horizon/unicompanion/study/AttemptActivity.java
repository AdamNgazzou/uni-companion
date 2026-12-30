package tn.horizon.unicompanion.study;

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

import java.util.Arrays;

import tn.horizon.unicompanion.model.Study;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** AttemptScreen in features/study.tsx: the score, every correction, and what to revisit. */
public class AttemptActivity extends PageActivity {
    public static final String ID = "attemptId";
    public static final String QUESTION = "questionId";

    private Study.Attempt attempt;
    private boolean missedOnly;
    private boolean showAll;
    private Page list;

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.little_wins));
        View state = page.inflate(R.layout.view_state);
        Ui.loading(state);
        String id = getIntent().getStringExtra(ID);
        load(() -> new Study.Attempt(repository().get("/quiz-attempts/" + id).object()), loaded -> {
            attempt = loaded;
            page.clear();
            render();
        }, error -> Ui.failed(state, Errors.text(this, error), v -> recreate()));
    }

    private void render() {
        boolean perfect = attempt.correct == attempt.total;
        Ui.hero(page.inflate(R.layout.view_hero), getString(perfect ? R.string.look_at_you_go : R.string.every_try),
                getString(R.string.score_subtitle, attempt.correct, attempt.total), true);
        Page card = page.in(page.card(R.color.blue_soft));
        card.hero(attempt.correct + " / " + attempt.total).setTextColor(getColor(R.color.blue));
        card.small(getString(R.string.correct_answers));
        card.progress(attempt.total == 0 ? 0 : attempt.correct / (float) attempt.total);
        card.small(StudyUi.first(attempt.title, getString(R.string.practice_complete))
                + (attempt.courseTitle == null ? "" : " · " + attempt.courseTitle));
        page.chips(Arrays.asList(getString(R.string.all_questions), getString(R.string.what_to_revisit)), 0, i -> {
            showAll = true;
            missedOnly = i == 1;
            renderCorrections();
        });
        android.widget.LinearLayout area = new android.widget.LinearLayout(this);
        area.setOrientation(android.widget.LinearLayout.VERTICAL);
        page.add(area);
        list = new Page(area);
        renderCorrections();
        if (attempt.correct < attempt.total) {
            page.primary(getString(R.string.retry_missed), 0, v -> startActivity(new Intent(this, JobActivity.class)
                    .putExtra(JobActivity.ID, attempt.jobId).putExtra(JobActivity.RETRY_ATTEMPT, attempt.id)));
        }
        page.primary(getString(R.string.practise_again), 0, v -> startActivity(
                new Intent(this, JobActivity.class).putExtra(JobActivity.ID, attempt.jobId)));
        page.quiet(getString(R.string.back_to_history), 0, v -> {
            startActivity(new Intent(this, HistoryActivity.class));
            finish();
        });
    }

    private void renderCorrections() {
        list.clear();
        String only = getIntent().getStringExtra(QUESTION);
        int number = 0;
        for (Study.Correction q : attempt.corrections) {
            if ((only != null && !showAll && !q.id.equals(only)) || (missedOnly && q.right())) {
                continue;
            }
            number++;
            list.title(number + ". " + q.question);
            list.notice(getString(R.string.your_answer, q.optionText(q.selectedOptionId)),
                    q.right() ? Ui.Tone.SUCCESS : Ui.Tone.ERROR);
            if (!q.right()) {
                list.label(getString(R.string.correct_answer, q.optionText(q.correctOptionId)))
                        .setTextColor(getColor(R.color.green));
            }
            list.body(q.explanation);
            StudyUi.citations(this, list, q.citations);
        }
        if (missedOnly && attempt.correct == attempt.total) {
            list.notice(getString(R.string.nothing_to_revisit), Ui.Tone.SUCCESS);
        }
    }
}
