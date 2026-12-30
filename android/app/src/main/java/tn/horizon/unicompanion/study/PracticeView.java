package tn.horizon.unicompanion.study;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import tn.horizon.unicompanion.data.Backend;
import tn.horizon.unicompanion.model.Study;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/**
 * PracticePlayer and PracticeWork in features/practice.tsx: objectives, one task at a time,
 * hints, the worked solution, saved attempts and AI feedback. Drafts stay on the phone until
 * an attempt is saved to the account.
 */
public final class PracticeView {
    private final BaseActivity activity;
    private final Page page;
    private final String jobId;
    private final Study.Practice practice;
    private int index;
    private Page work;
    private boolean confirmReveal;
    private boolean showStarter;
    private boolean showChecks;

    PracticeView(BaseActivity activity, Page page, String jobId, Study.Practice practice, String initialTaskId) {
        this.activity = activity;
        this.page = page;
        this.jobId = jobId;
        this.practice = practice;
        for (int i = 0; i < practice.tasks.size(); i++) {
            if (practice.tasks.get(i).id.equals(initialTaskId)) {
                index = i;
            }
        }
    }

    public void show() {
        page.title(activity.getString(R.string.your_practice_set));
        page.notice(activity.getString(R.string.practice_notice), Ui.Tone.INFO);
        page.section(activity.getString(R.string.objectives));
        for (String objective : practice.objectives) {
            page.body("• " + objective);
        }
        if (!practice.prerequisites.isEmpty()) {
            page.section(activity.getString(R.string.before_you_begin));
            for (String value : practice.prerequisites) {
                page.body("• " + value);
            }
        }
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < practice.tasks.size(); i++) {
            labels.add((i + 1) + ". " + activity.getString(practice.tasks.get(i).coding() ? R.string.lab : R.string.written));
        }
        page.chips(labels, index, chosen -> {
            index = chosen;
            confirmReveal = false;
            showStarter = false;
            showChecks = false;
            loadTask();
        });
        LinearLayout area = new LinearLayout(activity);
        area.setOrientation(LinearLayout.VERTICAL);
        page.add(area);
        work = new Page(area);
        loadTask();
    }

    private Study.Task task() {
        return practice.tasks.get(index);
    }

    private void loadTask() {
        work.clear();
        View state = work.inflate(R.layout.view_state);
        Ui.loading(state);
        String taskId = task().id;
        activity.load(() -> activity.repository().get("/practice/" + jobId + "/progress").object(), progress -> {
            if (!taskId.equals(task().id)) {
                return;
            }
            Study.TaskState taskState = Study.TaskState.find(progress, taskId);
            if (taskState == null) {
                Ui.failed(state, activity.getString(R.string.error_404), v -> loadTask());
                return;
            }
            render(taskState);
        }, error -> Ui.failed(state, Errors.text(activity, error), v -> loadTask()));
    }

    private String scope() {
        return "practice:" + jobId + ":" + task().id;
    }

    private void render(Study.TaskState state) {
        Study.Task task = task();
        work.clear();
        work.title(task.title);
        work.body(task.prompt).setTextIsSelectable(true);
        work.section(activity.getString(R.string.given_information));
        work.body(task.given).setTextIsSelectable(true);
        if (!task.steps.isEmpty()) {
            work.section(activity.getString(R.string.lab_steps));
            for (int i = 0; i < task.steps.size(); i++) {
                work.body((i + 1) + ". " + task.steps.get(i));
            }
        }
        if (task.coding()) {
            work.notice(activity.getString(R.string.coding_notice), Ui.Tone.INFO);
            if (task.runInstructions != null) {
                work.body(task.runInstructions);
            }
            work.secondary(activity.getString(showStarter ? R.string.hide_starter : R.string.show_starter), 0, v -> {
                showStarter = !showStarter;
                render(state);
            });
            if (showStarter && task.starterCode != null) {
                work.code(task.starterCode);
            }
            work.quiet(activity.getString(showChecks ? R.string.hide_expected : R.string.show_expected), 0, v -> {
                showChecks = !showChecks;
                render(state);
            });
            if (showChecks) {
                work.label(activity.getString(R.string.sample_output));
                work.code(task.expectedOutput == null ? "" : task.expectedOutput);
                for (int i = 0; i < task.checks.size(); i++) {
                    work.label(activity.getString(R.string.check_n, i + 1));
                    work.code(activity.getString(R.string.check_text, task.checks.get(i)[0], task.checks.get(i)[1]));
                }
            }
        }
        work.section(activity.getString(R.string.concepts_from_course));
        StudyUi.citations(activity, work, task.citations);
        for (int i = 0; i < state.hints.size(); i++) {
            work.notice(activity.getString(R.string.hint_n, i + 1, state.hints.get(i)), Ui.Tone.INFO);
        }
        if (state.hintLevel < state.hintCount) {
            Button hint = work.quiet(activity.getString(R.string.open_hint, state.hintLevel + 1), 0, null);
            hint.setOnClickListener(v -> mutate(hint, "/hint", body("level", state.hintLevel + 1)));
        }

        work.section(activity.getString(R.string.your_attempt));
        FieldView answer = work.field(activity.getString(task.coding() ? R.string.paste_code : R.string.write_reasoning),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                        | (task.coding() ? InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS : InputType.TYPE_TEXT_FLAG_CAP_SENTENCES),
                12000);
        JSONObject draft = Drafts.read(activity, activity.account().profile.id, scope());
        String[] key = {draft == null ? Backend.newKey() : draft.optString("requestKey", Backend.newKey())};
        String[] last = {draft == null || draft.isNull("lastAnswer") ? null : draft.optString("lastAnswer", null)};
        if (draft != null) {
            answer.setText(draft.optString("answer"));
        }
        answer.input().addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                saveDraft(answer.rawText(), key[0], last[0]);
            }
        });
        work.small(activity.getString(R.string.practice_draft_note));
        Button submit = work.primary(activity.getString(R.string.save_and_compare), 0, null);
        submit.setEnabled(state.attempts.size() < 20);
        submit.setOnClickListener(v -> {
            String text = answer.text();
            if (text.isEmpty()) {
                return;
            }
            if (last[0] != null && !last[0].equals(text)) {
                key[0] = Backend.newKey();
            }
            last[0] = text;
            saveDraft(text, key[0], text);
            submit.setEnabled(false);
            // Locked while sending, so nothing typed now is lost when the task reloads.
            answer.input().setEnabled(false);
            String draftScope = scope();
            String sentKey = key[0];
            activity.load(() -> activity.repository().send("POST", "/practice/" + jobId + "/tasks/" + task.id + "/attempts",
                    new JSONObject().put("answer", text), sentKey), result -> {
                Drafts.remove(activity, activity.account().profile.id, draftScope);
                if (task.id.equals(task().id)) {
                    loadTask();
                }
            }, error -> {
                answer.input().setEnabled(true);
                submit.setEnabled(true);
                work.notice(Errors.text(activity, error), Ui.Tone.ERROR);
            });
        });

        if (!state.solutionViewed) {
            work.quiet(activity.getString(R.string.reveal_without_submitting), 0, v -> {
                confirmReveal = true;
                render(state);
            });
            if (confirmReveal) {
                Page card = work.in(work.card(R.color.orange_soft));
                card.body(activity.getString(R.string.reveal_explained));
                Button reveal = card.primary(activity.getString(R.string.reveal_solution), 0, null);
                reveal.setOnClickListener(v -> mutate(reveal, "/solution", null));
                card.quiet(activity.getString(R.string.keep_working), 0, v -> {
                    confirmReveal = false;
                    render(state);
                });
            }
        } else {
            work.section(activity.getString(R.string.worked_solution));
            work.small(activity.getString(R.string.solution_viewed_note));
            if (state.solution != null) {
                work.body(state.solution).setTextIsSelectable(true);
            }
            if (state.solutionCode != null) {
                work.code(state.solutionCode);
            }
            work.section(activity.getString(R.string.what_to_check));
            for (String item : state.rubric) {
                work.body("• " + item);
            }
        }

        if (!state.attempts.isEmpty()) {
            work.section(activity.getString(R.string.completion_choice));
            work.small(activity.getString(state.completed ? R.string.marked_complete : R.string.mark_when_satisfied));
            Button complete = work.secondary(activity.getString(state.completed ? R.string.mark_unfinished
                    : R.string.mark_complete), 0, null);
            complete.setOnClickListener(v -> mutate(complete, "/completion", body("completed", !state.completed)));
            work.section(activity.getString(R.string.saved_attempts));
            for (JSONObject attempt : state.attempts) {
                String note = attempt.optBoolean("solutionViewedBefore") ? activity.getString(R.string.solution_already_viewed)
                        : attempt.optBoolean("hintsUsed") ? activity.getString(R.string.hints_used)
                        : activity.getString(R.string.before_hints);
                work.small(PostUi.date(attempt.optString("createdAt")) + " · " + note);
                work.body(attempt.optString("answer")).setTextIsSelectable(true);
                String attemptId = attempt.optString("id");
                Button feedback = work.secondary(activity.getString(R.string.get_feedback), 0, null);
                feedback.setOnClickListener(v -> {
                    feedback.setEnabled(false);
                    activity.load(() -> activity.repository().send("POST", "/practice/" + jobId + "/attempts/"
                            + attemptId + "/feedback", null, "feedback:" + attemptId), result -> {
                        feedback.setEnabled(true);
                        activity.startActivity(TutorActivity.forConversation(activity,
                                ((JSONObject) result).optString("id")));
                    }, error -> {
                        feedback.setEnabled(true);
                        work.notice(Errors.text(activity, error), Ui.Tone.ERROR);
                    });
                });
            }
        }
    }

    private void saveDraft(String text, String key, String lastAnswer) {
        try {
            Drafts.save(activity, activity.account().profile.id, scope(), new JSONObject().put("answer", text)
                    .put("requestKey", key).put("lastAnswer", lastAnswer == null ? JSONObject.NULL : lastAnswer));
        } catch (JSONException ignored) {
            // Only strings go in.
        }
    }

    private static JSONObject body(String key, Object value) {
        try {
            return new JSONObject().put(key, value);
        } catch (JSONException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private void mutate(Button button, String suffix, JSONObject body) {
        button.setEnabled(false);
        String taskId = task().id;
        activity.load(() -> activity.repository().send("PUT", "/practice/" + jobId + "/tasks/" + taskId + suffix, body),
                result -> {
                    confirmReveal = false;
                    if (taskId.equals(task().id)) {
                        loadTask();
                    }
                }, error -> {
                    button.setEnabled(true);
                    work.notice(Errors.text(activity, error), Ui.Tone.ERROR);
                });
    }
}
