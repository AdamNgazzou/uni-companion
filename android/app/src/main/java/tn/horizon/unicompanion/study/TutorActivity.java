package tn.horizon.unicompanion.study;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;

import tn.horizon.unicompanion.data.Backend;
import tn.horizon.unicompanion.model.Course;
import tn.horizon.unicompanion.model.Material;
import tn.horizon.unicompanion.model.Study;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/**
 * TutorScreen in features/tutor.tsx. Without a conversation id: start one for a course (or one
 * PDF or chapter) and list the saved ones. With an id: the conversation, refreshed while a
 * reply is being written.
 */
public class TutorActivity extends PageActivity {
    private static final String CONVERSATION = "conversationId";
    private static final String[] ACTIONS = {"explain", "hint", "check"};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String conversationId;
    private String courseId;
    private String materialId;
    private String chapterId;
    private String language = "en";
    private int listPage = 1;
    private String key = Backend.newKey();
    private String lastPayload;
    // Conversation state
    private Study.Conversation conversation;
    private String action = "explain";
    private int visible = 10;
    private boolean confirmDelete;
    private boolean showAttempt;
    private FieldView message;
    private boolean scrollDown = true;
    private Boolean footerBusy;
    private int pollGeneration;

    public static Intent forConversation(Context context, String id) {
        return new Intent(context, TutorActivity.class).putExtra(CONVERSATION, id);
    }

    public static Intent forScope(Context context, String courseId, String materialId, String chapterId) {
        return new Intent(context, TutorActivity.class).putExtra(Session.COURSE_ID, courseId)
                .putExtra(Session.MATERIAL_ID, materialId).putExtra(Session.CHAPTER_ID, chapterId);
    }

    @Override
    protected void create(Bundle savedInstanceState) {
        conversationId = getIntent().getStringExtra(CONVERSATION);
        courseId = blank(getIntent().getStringExtra(Session.COURSE_ID));
        materialId = blank(getIntent().getStringExtra(Session.MATERIAL_ID));
        chapterId = blank(getIntent().getStringExtra(Session.CHAPTER_ID));
        if (conversationId == null) {
            title(getString(R.string.course_conversations));
            home();
        } else {
            title(getString(R.string.course_tutor));
            ImageButton delete = (ImageButton) LayoutInflater.from(this).inflate(R.layout.view_icon_button,
                    (FrameLayout) findViewById(R.id.header_right), false);
            delete.setImageResource(R.drawable.ic_trash2);
            delete.setContentDescription(getString(R.string.delete_conversation));
            delete.setOnClickListener(v -> {
                confirmDelete = true;
                renderFooter();
            });
            ((FrameLayout) findViewById(R.id.header_right)).addView(delete);
            loadConversation();
        }
    }

    private static String blank(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    /** Polling only while the conversation is on screen. */
    @Override
    protected void onPause() {
        handler.removeCallbacksAndMessages(null);
        pollGeneration++;
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (conversationId != null && conversation != null && account != null) {
            loadConversation();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ---- Home (TutorHome) ----

    private void home() {
        page.clear();
        if (courseId != null) {
            View state = page.inflate(R.layout.view_state);
            Ui.loading(state);
            LinearLayout scopeArea = new LinearLayout(this);
            scopeArea.setOrientation(LinearLayout.VERTICAL);
            page.add(scopeArea);
            Page scope = new Page(scopeArea);
            load(() -> new Course(repository().get("/courses/" + courseId).object()), course -> {
                Ui.loaded(state, false);
                scope.title(course.title);
                String covers = getString(R.string.course_pdfs_indexed);
                if (materialId != null) {
                    covers = getString(R.string.selected_pdf);
                    for (Material material : course.materials) {
                        if (material.id.equals(materialId)) {
                            covers = material.title;
                        }
                    }
                } else if (chapterId != null) {
                    covers = getString(R.string.selected_chapter);
                }
                scope.body(covers);
                scope.chips(Arrays.asList(getString(R.string.english), getString(R.string.french)), 0,
                        i -> language = i == 1 ? "fr" : "en");
                Button start = scope.primary(getString(R.string.start_conversation), 0, null);
                start.setOnClickListener(v -> startConversation(start));
            }, error -> Ui.failed(state, Errors.text(this, error), v -> home()));
        } else {
            page.row(R.drawable.ic_book_open, getString(R.string.start_with_course), getString(R.string.start_with_course_detail),
                    v -> startActivity(new Intent(this, MainActivity.class).putExtra(Session.TAB, R.id.tab_learn)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)));
        }
        page.small(getString(R.string.tutor_memory_note));
        page.section(getString(courseId != null ? R.string.saved_in_course : R.string.your_saved_conversations));
        LinearLayout listArea = new LinearLayout(this);
        listArea.setOrientation(LinearLayout.VERTICAL);
        page.add(listArea);
        loadList(new Page(listArea));
    }

    private void startConversation(Button start) {
        JSONObject body;
        try {
            body = new JSONObject().put("language", language);
            if (materialId != null) {
                body.put("materialId", materialId);
            }
            if (chapterId != null) {
                body.put("chapterId", chapterId);
            }
        } catch (JSONException e) {
            return;
        }
        String json = body.toString();
        if (lastPayload != null && !lastPayload.equals(json)) {
            key = Backend.newKey();
        }
        lastPayload = json;
        start.setEnabled(false);
        String sent = key;
        load(() -> repository().send("POST", "/courses/" + courseId + "/tutor-conversations", body, sent), result -> {
            start.setEnabled(true);
            // The next Start makes a new conversation instead of reopening this one.
            key = Backend.newKey();
            lastPayload = null;
            startActivity(forConversation(this, ((JSONObject) result).optString("id")));
        }, error -> {
            start.setEnabled(true);
            page.notice(Errors.text(this, error), Ui.Tone.ERROR);
        });
    }

    private void loadList(Page list) {
        list.clear();
        View state = list.inflate(R.layout.view_state);
        Ui.loading(state);
        String path = "/tutor/conversations?page=" + listPage + (courseId == null ? "" : "&courseId=" + Uri.encode(courseId));
        load(() -> repository().get(path), result -> {
            Ui.loaded(state, result.offline);
            JSONObject data = result.object();
            JSONArray items = data.optJSONArray("data");
            int total = data.optInt("total");
            for (int i = 0; items != null && i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                boolean feedback = item.optBoolean("isFeedback");
                list.row(feedback ? R.drawable.ic_check_circle2 : R.drawable.ic_message_circle, item.optString("title"),
                        (feedback ? getString(R.string.practice_feedback) + " · " : "") + item.optString("courseTitle")
                                + " · " + PostUi.date(item.optString("updatedAt")),
                        v -> startActivity(forConversation(this, item.optString("id"))));
            }
            if (items == null || items.length() == 0) {
                list.empty(getString(R.string.next_question_starts), getString(R.string.next_question_body), null, null);
            }
            if (total > 20) {
                Button previous = list.quiet(getString(R.string.previous), 0, v -> {
                    listPage--;
                    loadList(list);
                });
                previous.setEnabled(listPage > 1);
                Button next = list.quiet(getString(R.string.next), 0, v -> {
                    listPage++;
                    loadList(list);
                });
                next.setEnabled(listPage * 20 < total);
            }
            if (courseId == null && total > 0) {
                list.quiet(getString(R.string.clear_history), 0, v -> confirmClear(list));
            }
        }, error -> Ui.failed(state, Errors.text(this, error), v -> loadList(list)));
    }

    private void confirmClear(Page list) {
        Page card = list.in(list.card(R.color.orange_soft));
        card.body(getString(R.string.clear_history_explained));
        Button delete = card.danger(getString(R.string.delete_all_conversations), null);
        delete.setOnClickListener(v -> {
            delete.setEnabled(false);
            load(() -> repository().send("DELETE", "/tutor/conversations", null), result -> loadList(list),
                    error -> {
                        delete.setEnabled(true);
                        card.notice(Errors.text(this, error), Ui.Tone.ERROR);
                    });
        });
        card.quiet(getString(R.string.keep_history), 0, v -> loadList(list));
    }

    // ---- Conversation ----

    private void loadConversation() {
        handler.removeCallbacksAndMessages(null);
        int generation = ++pollGeneration;
        load(() -> new Study.Conversation(repository().get("/tutor/conversations/" + conversationId).object()), loaded -> {
            if (generation != pollGeneration) {
                return;
            }
            conversation = loaded;
            renderConversation();
            // Rebuild the composer only when sending becomes possible or not, so typing isn't lost.
            boolean busy = conversation.busy();
            if (footerBusy == null || footerBusy != busy) {
                footerBusy = busy;
                renderFooter();
            }
            if (conversation.busy()) {
                // A reply is being written: check again, as the RN LiveTurn polls its job.
                handler.postDelayed(this::loadConversation, 2500);
            }
        }, error -> {
            page.clear();
            View state = page.inflate(R.layout.view_state);
            Ui.failed(state, Errors.text(this, error), v -> loadConversation());
        });
    }

    private void renderConversation() {
        page.clear();
        page.small(conversation.courseTitle + " · " + conversation.scopeTitle + " · "
                + getString("fr".equals(conversation.language) ? R.string.french : R.string.english));
        if (conversation.feedback) {
            page.notice(getString(R.string.formative_feedback_notice), Ui.Tone.INFO);
        }
        if (conversation.practice != null) {
            if (conversation.practice.optBoolean("usesEarlierSources")) {
                page.notice(getString(R.string.earlier_sources), Ui.Tone.INFO);
            }
            page.secondary(getString(R.string.view_task_attempt), 0, v -> startActivity(new Intent(this, JobActivity.class)
                    .putExtra(JobActivity.ID, conversation.practice.optString("jobId"))
                    .putExtra(JobActivity.PRACTICE_TASK, conversation.practice.optString("taskId"))));
            page.quiet(getString(showAttempt ? R.string.hide_saved_attempt : R.string.show_saved_attempt), 0, v -> {
                showAttempt = !showAttempt;
                renderConversation();
            });
            if (showAttempt) {
                page.in(page.card(R.color.orange_soft)).body(conversation.practice.optString("answer")).setTextIsSelectable(true);
            }
        }
        if (conversation.turns.isEmpty()) {
            page.empty(getString(R.string.compose_heading), getString(R.string.tutor_empty_body), null, null);
        }
        int from = Math.max(0, conversation.turns.size() - visible);
        if (from > 0) {
            page.quiet(getString(R.string.show_earlier), 0, v -> {
                visible += 10;
                scrollDown = false;
                renderConversation();
            });
        }
        for (Study.Turn turn : conversation.turns.subList(from, conversation.turns.size())) {
            Page mine = page.in(page.card(R.color.blue_soft));
            mine.small(getString(R.string.you_action, actionLabel(turn.action))).setTextColor(getColor(R.color.blue));
            mine.body(turn.question).setTextIsSelectable(true);
            reply(turn);
        }
        page.quiet(getString(R.string.refresh_messages), R.drawable.ic_refresh_cw, v -> loadConversation());
        page.quiet(getString(R.string.your_saved_conversations), 0,
                v -> startActivity(forScope(this, conversation.courseId, null, null)));
        if (scrollDown) {
            scrollToEnd();
            scrollDown = false;
        }
    }

    private String actionLabel(String value) {
        return getString("check".equals(value) ? R.string.check_reasoning : "hint".equals(value) ? R.string.hint : R.string.explain);
    }

    /** ReplyContent: the live reply, the answer with its sources, or what went wrong. */
    private void reply(Study.Turn turn) {
        page.small(getString(conversation.feedback ? R.string.ai_formative : R.string.tutor_ai_aid))
                .setTextColor(getColor(R.color.blue));
        if (Study.pending(turn.state)) {
            page.body(StudyUi.first(turn.stage, getString(R.string.preparing_reply)));
            page.quiet(getString(R.string.stop_reply), 0, v -> load(
                    () -> repository().send("POST", "/study-jobs/" + turn.jobId + "/cancel", null),
                    result -> loadConversation(), error -> page.notice(Errors.text(this, error), Ui.Tone.ERROR)));
            return;
        }
        if ("succeeded".equals(turn.state) && turn.result != null) {
            if (turn.result.insufficientEvidence && turn.result.paragraphs.isEmpty()) {
                page.notice(getString(R.string.not_enough_evidence), Ui.Tone.INFO);
            }
            for (Study.Paragraph p : turn.result.paragraphs) {
                if (p.basis != null) {
                    page.small(getString("saved_work".equals(p.basis) ? R.string.based_saved_work : R.string.based_sources));
                }
                page.study(p.text);
                StudyUi.citations(this, page, p.citations);
            }
            return;
        }
        page.notice("cancelled".equals(turn.state) ? getString(R.string.reply_stopped)
                : getString(R.string.reply_failed, (turn.errorCode == null ? "service unavailable" : turn.errorCode)
                .replace('_', ' ')), Ui.Tone.ERROR);
        if (conversation.turns.size() < conversation.turnLimit) {
            page.quiet(getString(R.string.try_again_question), 0, v -> {
                action = turn.action;
                renderFooter();
                if (message != null) {
                    message.setText(turn.question);
                }
            });
        }
    }

    private void renderFooter() {
        footer.clear();
        showFooter(true);
        if (confirmDelete) {
            footer.body(getString(R.string.delete_conversation_explained));
            Button delete = footer.danger(getString(R.string.delete_this_conversation), null);
            delete.setOnClickListener(v -> {
                delete.setEnabled(false);
                load(() -> repository().send("DELETE", "/tutor/conversations/" + conversationId, null), result -> {
                    startActivity(forScope(this, conversation == null ? null : conversation.courseId, null, null));
                    finish();
                }, error -> {
                    delete.setEnabled(true);
                    footer.notice(Errors.text(this, error), Ui.Tone.ERROR);
                });
            });
            footer.quiet(getString(R.string.keep_conversation), 0, v -> {
                confirmDelete = false;
                renderFooter();
            });
            return;
        }
        if (conversation == null) {
            return;
        }
        if (conversation.turns.size() >= conversation.turnLimit) {
            footer.notice(getString(R.string.error_turn_limit), Ui.Tone.INFO);
            return;
        }
        int selected = Arrays.asList(ACTIONS).indexOf(action);
        footer.chips(Arrays.asList(getString(R.string.explain), getString(R.string.hint), getString(R.string.check_reasoning)),
                Math.max(0, selected), i -> {
                    action = ACTIONS[i];
                    message.input().setHint(hintFor(action));
                });
        String typed = message == null ? "" : message.rawText();
        message = footer.field(getString(R.string.your_message),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, 2000);
        message.input().setMinLines(2);
        message.input().setMaxLines(5);
        message.input().setHint(hintFor(action));
        message.setText(typed);
        boolean busy = conversation.busy();
        Button send = footer.primary(getString(busy ? R.string.reply_in_progress : R.string.send_message), R.drawable.ic_send, null);
        send.setEnabled(!busy);
        send.setOnClickListener(v -> send(send));
    }

    private int hintFor(String value) {
        return "hint".equals(value) ? R.string.hint_placeholder : "check".equals(value) ? R.string.check_placeholder
                : R.string.explain_placeholder;
    }

    private void send(Button send) {
        String text = message.text();
        if (text.isEmpty() || conversation.busy()) {
            return;
        }
        JSONObject body;
        try {
            body = new JSONObject().put("question", text).put("action", action);
        } catch (JSONException e) {
            return;
        }
        String json = body.toString();
        if (lastPayload != null && !lastPayload.equals(json)) {
            key = Backend.newKey();
        }
        lastPayload = json;
        send.setEnabled(false);
        message.input().setEnabled(false);
        String sent = key;
        load(() -> repository().send("POST", "/tutor/conversations/" + conversationId + "/turns", body, sent), result -> {
            message.input().setEnabled(true);
            message.setText("");
            key = Backend.newKey();
            lastPayload = null;
            scrollDown = true;
            loadConversation();
        }, error -> {
            send.setEnabled(true);
            message.input().setEnabled(true);
            footer.notice(Errors.text(this, error), Ui.Tone.ERROR);
        });
    }
}
