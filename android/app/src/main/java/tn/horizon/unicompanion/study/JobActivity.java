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
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tn.horizon.unicompanion.data.Backend;
import tn.horizon.unicompanion.model.Study;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/**
 * JobScreen in features/study.tsx: a saved study session. While it runs it shows progress;
 * when it is ready it shows the answer or summary, the quiz, or the practice set.
 */
public class JobActivity extends PageActivity {
    public static final String ID = "jobId";
    public static final String RETRY_ATTEMPT = "retryAttemptId";
    public static final String PRACTICE_TASK = "practiceTaskId";

    private String id;
    private String retryAttemptId;
    private JobPoller poller;
    private Study.Job shown;

    @Override
    protected void create(Bundle savedInstanceState) {
        id = getIntent().getStringExtra(ID);
        retryAttemptId = getIntent().getStringExtra(RETRY_ATTEMPT);
        title(getString(R.string.lets_understand));
        poller = new JobPoller(this, id, new JobPoller.Listener() {
            @Override
            public void onJob(Study.Job job) {
                show(job);
            }

            @Override
            public void onError(Exception error) {
                if (shown == null) {
                    page.clear();
                } else if (!Study.pending(shown.state)) {
                    return;
                }
                page.notice(Errors.text(JobActivity.this, error), Ui.Tone.ERROR);
                page.secondary(getString(R.string.reconnect), 0, v -> poller.start());
            }
        });
        page.add(getLayoutInflater().inflate(R.layout.view_state, content(), false));
        Ui.loading(content().getChildAt(0));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (poller != null && account != null) {
            poller.start();
        }
    }

    @Override
    protected void onPause() {
        if (poller != null) {
            poller.stop();
        }
        super.onPause();
    }

    private void show(Study.Job job) {
        // A finished session is drawn once, so the quiz or practice keeps its state.
        if (shown != null && !Study.pending(shown.state) && shown.state.equals(job.state)) {
            return;
        }
        shown = job;
        title(getString(headerFor(job.kind)));
        page.clear();
        if ("tutor".equals(job.kind) && job.requestText("conversationId") != null) {
            page.primary(getString(R.string.open_saved_conversation), 0, v -> StudyUi.open(this, job));
        }
        if (job.stale) {
            page.notice(getString(R.string.stale_sources), Ui.Tone.INFO);
        }
        if (Study.pending(job.state)) {
            StudyUi.progress(this, page, job);
            page.quiet(getString(R.string.cancel_session), 0, v -> load(
                    () -> repository().send("POST", "/study-jobs/" + id + "/cancel", null),
                    result -> poller.start(),
                    error -> page.notice(Errors.text(this, error), Ui.Tone.ERROR)));
            return;
        }
        if (!"succeeded".equals(job.state)) {
            boolean cancelled = "cancelled".equals(job.state);
            page.empty(getString(cancelled ? R.string.session_cancelled : R.string.didnt_click),
                    cancelled ? getString(R.string.other_sessions_saved) : getString(R.string.couldnt_finish,
                            (job.errorCode == null ? "service unavailable" : job.errorCode).replace('_', ' ')),
                    getString(R.string.back_to_history), v -> {
                        startActivity(new Intent(this, HistoryActivity.class));
                        finish();
                    });
            return;
        }
        if ("quiz".equals(job.kind)) {
            showQuiz(job);
        } else if ("practice".equals(job.kind) && job.result != null && job.result.practice != null) {
            new PracticeView(this, page, id, job.result.practice, getIntent().getStringExtra(PRACTICE_TASK)).show();
        } else {
            StudyUi.article(this, page, job);
        }
    }

    private static int headerFor(String kind) {
        switch (kind) {
            case "tutor": return R.string.course_tutor;
            case "practice": return R.string.written_coding;
            case "quiz": return R.string.practice_time;
            case "summary": return R.string.your_summary;
            default: return R.string.lets_understand;
        }
    }

    // ---- Quiz (QuizSession in features/study.tsx) ----

    private List<Study.Question> questions;
    private List<Study.Question> visible;
    private final Map<String, String> answers = new HashMap<>();
    private int index;
    private String attemptKey;
    private String signature;
    private String scope;
    private boolean submitted;
    private boolean submitting;
    private Page quizArea;
    private Button next;

    private void showQuiz(Study.Job job) {
        questions = job.result == null ? new ArrayList<>() : job.result.questions;
        scope = "quiz:" + id + ":" + (retryAttemptId == null ? "full" : retryAttemptId);
        if (retryAttemptId == null) {
            startQuiz(null);
            return;
        }
        load(() -> new Study.Attempt(repository().get("/quiz-attempts/" + retryAttemptId).object()),
                this::startQuiz, error -> {
                    page.notice(Errors.text(this, error), Ui.Tone.ERROR);
                    page.secondary(getString(R.string.retry), 0, v -> {
                        page.clear();
                        showQuiz(shown);
                    });
                });
    }

    /** A retry shows only the missed questions; earlier right answers carry forward. */
    private void startQuiz(Study.Attempt prior) {
        visible = new ArrayList<>();
        for (Study.Question question : questions) {
            boolean missed = false;
            if (prior != null) {
                for (Study.Correction c : prior.corrections) {
                    if (c.id.equals(question.id)) {
                        if (c.right()) {
                            answers.put(question.id, c.selectedOptionId);
                        } else {
                            missed = true;
                        }
                    }
                }
            }
            if (prior == null || missed) {
                visible.add(question);
            }
        }
        JSONObject draft = Drafts.read(this, account.profile.id, scope);
        boolean restored = false;
        if (draft != null) {
            JSONObject saved = draft.optJSONObject("answers");
            if (saved != null) {
                for (java.util.Iterator<String> keys = saved.keys(); keys.hasNext(); ) {
                    String key = keys.next();
                    answers.put(key, saved.optString(key));
                    restored = true;
                }
            }
            String at = draft.optString("questionId");
            for (int i = 0; i < visible.size(); i++) {
                if (visible.get(i).id.equals(at)) {
                    index = i;
                }
            }
            attemptKey = draft.optString("attemptKey", null);
            signature = draft.optString("signature", null);
        }
        if (attemptKey == null) {
            attemptKey = Backend.newKey();
        }
        if (prior != null) {
            page.notice(getString(R.string.correct_carry_forward), Ui.Tone.INFO);
        }
        if (restored) {
            page.notice(getString(R.string.welcome_back_quiz), Ui.Tone.INFO);
        }
        LinearLayout area = new LinearLayout(this);
        area.setOrientation(LinearLayout.VERTICAL);
        page.add(area);
        quizArea = new Page(area);
        renderQuestion();
    }

    private void renderQuestion() {
        quizArea.clear();
        if (visible.isEmpty()) {
            return;
        }
        Study.Question question = visible.get(index);
        quizArea.small(getString(R.string.saved_on_device));
        int answered = 0;
        for (Study.Question q : visible) {
            if (answers.containsKey(q.id)) {
                answered++;
            }
        }
        quizArea.small(getString(R.string.question_of, index + 1, visible.size(), answered));
        quizArea.progress((index + 1f) / visible.size());
        quizArea.heading(question.question);
        for (int i = 0; i < question.options.size(); i++) {
            Study.Option option = question.options.get(i);
            View row = quizArea.inflate(R.layout.view_option);
            boolean chosen = option.id.equals(answers.get(question.id));
            row.setSelected(chosen);
            ((TextView) row.findViewById(R.id.option_letter)).setText(String.valueOf((char) ('A' + i)));
            ((TextView) row.findViewById(R.id.option_text)).setText(option.text);
            row.findViewById(R.id.option_check).setVisibility(chosen ? View.VISIBLE : View.INVISIBLE);
            row.setContentDescription((char) ('A' + i) + ". " + option.text
                    + (chosen ? ", " + getString(R.string.selected) : ""));
            row.setEnabled(!submitting);
            row.setOnClickListener(v -> {
                if (submitting) {
                    return;
                }
                answers.put(question.id, option.id);
                saveQuizDraft();
                renderQuestion();
            });
        }
        LinearLayout buttons = quizArea.inline();
        Page row = quizArea.in(buttons);
        Button previous = row.secondary(getString(R.string.previous), 0, v -> {
            index--;
            saveQuizDraft();
            renderQuestion();
        });
        boolean last = index == visible.size() - 1;
        next = row.primary(getString(last ? R.string.see_result : R.string.next), 0, v -> {
            if (last) {
                submitQuiz();
            } else {
                index++;
                saveQuizDraft();
                renderQuestion();
            }
        });
        for (Button button : new Button[] {previous, next}) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            params.setMarginEnd(button == previous ? Ui.dp(button, 10) : 0);
            button.setLayoutParams(params);
        }
        previous.setEnabled(index > 0 && !submitting);
        boolean allAnswered = true;
        for (Study.Question q : questions) {
            allAnswered &= answers.containsKey(q.id);
        }
        next.setEnabled(!submitting && (last ? allAnswered : answers.containsKey(question.id)));
    }

    private void saveQuizDraft() {
        if (submitted) {
            return;
        }
        try {
            JSONObject saved = new JSONObject();
            for (Map.Entry<String, String> entry : answers.entrySet()) {
                saved.put(entry.getKey(), entry.getValue());
            }
            Drafts.save(this, account.profile.id, scope, new JSONObject().put("answers", saved)
                    .put("questionId", visible.get(index).id).put("attemptKey", attemptKey)
                    .put("signature", signature == null ? JSONObject.NULL : signature));
        } catch (JSONException ignored) {
            // Only strings go in.
        }
    }

    private void submitQuiz() {
        JSONObject body;
        try {
            JSONArray list = new JSONArray();
            for (Study.Question q : questions) {
                list.put(new JSONObject().put("questionId", q.id).put("optionId", answers.get(q.id)));
            }
            body = new JSONObject().put("answers", list);
        } catch (JSONException e) {
            return;
        }
        String serialized = body.toString();
        if (signature != null && !signature.equals(serialized)) {
            attemptKey = Backend.newKey();
        }
        signature = serialized;
        saveQuizDraft();
        // Answers and navigation stay locked until the server answers, so only one attempt is sent.
        submitting = true;
        renderQuestion();
        String key = attemptKey;
        load(() -> repository().send("POST", "/quizzes/" + id + "/attempts", body, key), result -> {
            submitted = true;
            Drafts.remove(this, account.profile.id, scope);
            startActivity(new Intent(this, AttemptActivity.class)
                    .putExtra(AttemptActivity.ID, ((JSONObject) result).optString("id")));
            finish();
        }, error -> {
            submitting = false;
            renderQuestion();
            quizArea.notice(Errors.text(this, error), Ui.Tone.ERROR);
        });
    }
}
