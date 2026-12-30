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
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;

import tn.horizon.unicompanion.data.Backend;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** RevisionScreen in features/learning.tsx: missed questions and saved concepts. */
public class RevisionActivity extends PageActivity {
    private static final String[] STATES = {"active", "snoozed", "dismissed"};

    private String state = "active";
    private int pageNumber = 1;
    private String search = "";
    private Page form;
    private Page list;
    private int generation;

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.revision_queue));
        page.body(getString(R.string.revision_intro));
        page.chips(Arrays.asList(getString(R.string.to_revisit), getString(R.string.snoozed), getString(R.string.dismissed)), 0, i -> {
            state = STATES[i];
            pageNumber = 1;
            reload();
        });
        FieldView find = page.field(getString(R.string.find_concept), InputType.TYPE_CLASS_TEXT, 100);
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
                pageNumber = 1;
                reload();
            }
        });
        Button add = page.secondary(getString(R.string.save_concept), 0, null);
        form = new Page(addArea());
        add.setOnClickListener(v -> {
            boolean open = form.root().getChildCount() == 0;
            add.setText(open ? R.string.close_new_concept : R.string.save_concept);
            form.clear();
            if (open) {
                conceptForm(add);
            }
        });
        list = new Page(addArea());
        page.row(R.drawable.ic_bell, getString(R.string.study_reminders), getString(R.string.daily_time),
                v -> startActivity(new Intent(this, RemindersActivity.class)));
        reload();
    }

    private LinearLayout addArea() {
        LinearLayout area = new LinearLayout(this);
        area.setOrientation(LinearLayout.VERTICAL);
        page.add(area);
        return area;
    }

    private void conceptForm(Button toggle) {
        Page card = form.in(form.card(R.color.blue_soft));
        card.section(getString(R.string.concept_to_revisit));
        FieldView title = card.field(getString(R.string.concept), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 160);
        FieldView topic = card.field(getString(R.string.topic_optional), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 80);
        FieldView note = card.field(getString(R.string.note_optional),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 2000);
        String[] key = {Backend.newKey(), null};
        Button save = card.primary(getString(R.string.save_concept_button), 0, null);
        save.setOnClickListener(v -> {
            if (title.text().isEmpty()) {
                title.setError(getString(R.string.fill_fields));
                return;
            }
            JSONObject body;
            try {
                body = new JSONObject().put("title", title.text()).put("topic", topic.text()).put("note", note.text());
            } catch (JSONException e) {
                return;
            }
            if (key[1] != null && !key[1].equals(body.toString())) {
                key[0] = Backend.newKey();
            }
            key[1] = body.toString();
            save.setEnabled(false);
            load(() -> repository().send("POST", "/learning/revision", body, key[0]), result -> {
                form.clear();
                toggle.setText(R.string.save_concept);
                pageNumber = 1;
                reload();
            }, error -> {
                save.setEnabled(true);
                card.notice(Errors.text(this, error), Ui.Tone.ERROR);
            });
        });
    }

    private void reload() {
        list.clear();
        View status = list.inflate(R.layout.view_state);
        Ui.loading(status);
        String path = "/learning/revision?state=" + state + "&page=" + pageNumber + "&q=" + Uri.encode(search);
        int request = ++generation;
        load(() -> repository().get(path), result -> {
            if (request != generation) {
                return;
            }
            Ui.loaded(status, result.offline);
            JSONObject data = result.object();
            JSONArray cards = data.optJSONArray("data");
            for (int i = 0; cards != null && i < cards.length(); i++) {
                item(cards.optJSONObject(i));
            }
            if (cards == null || cards.length() == 0) {
                list.empty(getString("active".equals(state) ? R.string.space_to_learn : R.string.nothing_here),
                        getString(!search.isEmpty() ? R.string.no_matching_items
                                : "active".equals(state) ? R.string.revision_empty_active : R.string.revision_empty_other), null, null);
            }
            int total = data.optInt("total");
            if (total > 20) {
                Button previous = list.quiet(getString(R.string.previous), 0, v -> {
                    pageNumber--;
                    reload();
                });
                previous.setEnabled(pageNumber > 1);
                Button next = list.quiet(getString(R.string.next), 0, v -> {
                    pageNumber++;
                    reload();
                });
                next.setEnabled(pageNumber * 20 < total);
            }
        }, error -> {
            if (request == generation) {
                Ui.failed(status, Errors.text(this, error), v -> reload());
            }
        });
    }

    /** RevisionItem: the card, its correction link, label editing, snooze and dismiss. */
    private void item(JSONObject card) {
        Page c = list.in(list.card(R.color.blue_soft));
        String courseTitle = card.isNull("courseTitle") ? "" : card.optString("courseTitle");
        c.small(getString("quiz".equals(card.optString("kind")) ? R.string.missed_question : R.string.concept_by_you)
                + (courseTitle.isEmpty() ? "" : " · " + courseTitle));
        c.title(card.optString("title"));
        if (!card.optString("topic").isEmpty()) {
            c.label(card.optString("topic"));
        }
        if (!card.optString("note").isEmpty()) {
            c.body(card.optString("note")).setTextIsSelectable(true);
        }
        if ("snoozed".equals(card.optString("state")) && !card.isNull("snoozedUntil")) {
            c.small(getString(R.string.back_in_queue, PostUi.date(card.optString("snoozedUntil"))));
        }
        if (!card.isNull("attemptId") && !card.optString("attemptId").isEmpty()) {
            c.secondary(getString(R.string.review_question), 0, v -> startActivity(new Intent(this, AttemptActivity.class)
                    .putExtra(AttemptActivity.ID, card.optString("attemptId"))
                    .putExtra(AttemptActivity.QUESTION, card.optString("questionId"))));
        }
        LinearLayout editArea = new LinearLayout(this);
        editArea.setOrientation(LinearLayout.VERTICAL);
        Button edit = c.quiet(getString(R.string.edit_topic_notes), 0, null);
        c.add(editArea);
        Page editor = new Page(editArea);
        edit.setOnClickListener(v -> {
            boolean open = editArea.getChildCount() == 0;
            edit.setText(open ? R.string.keep_labels : R.string.edit_topic_notes);
            editor.clear();
            if (!open) {
                return;
            }
            FieldView label = editor.field(getString(R.string.your_label), InputType.TYPE_CLASS_TEXT, 160);
            label.setText(card.optString("title"));
            FieldView topic = editor.field(getString(R.string.topic), InputType.TYPE_CLASS_TEXT, 80);
            topic.setText(card.optString("topic"));
            FieldView note = editor.field(getString(R.string.your_note), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE, 2000);
            note.setText(card.optString("note"));
            if (!card.isNull("originalQuestion") && !card.optString("originalQuestion").isEmpty()) {
                editor.notice(getString(R.string.original_question, card.optString("originalQuestion")), Ui.Tone.INFO);
            }
            Button save = editor.primary(getString(R.string.save_labels), 0, null);
            save.setOnClickListener(x -> update(card, card.optString("state"), 0, label.text(), topic.text(), note.text(), save, c));
        });
        if ("active".equals(card.optString("state"))) {
            Button snooze = c.quiet(getString(R.string.snooze_day), 0, null);
            snooze.setOnClickListener(v -> update(card, "snoozed", 1, null, null, null, snooze, c));
            Button dismiss = c.quiet(getString(R.string.dismiss), 0, null);
            dismiss.setOnClickListener(v -> update(card, "dismissed", 0, null, null, null, dismiss, c));
        } else {
            Button back = c.quiet(getString(R.string.return_to_queue), 0, null);
            back.setOnClickListener(v -> update(card, "active", 0, null, null, null, back, c));
        }
    }

    private void update(JSONObject card, String next, int snoozeDays, String title, String topic, String note,
                        Button button, Page container) {
        JSONObject body;
        try {
            body = new JSONObject().put("title", title != null ? title : card.optString("title"))
                    .put("topic", topic != null ? topic : card.optString("topic"))
                    .put("note", note != null ? note : card.optString("note")).put("state", next);
            if (snoozeDays > 0) {
                body.put("snoozeDays", snoozeDays);
            }
        } catch (JSONException e) {
            return;
        }
        button.setEnabled(false);
        load(() -> repository().send("PUT", "/learning/revision/" + Uri.encode(card.optString("key")), body),
                result -> reload(), error -> {
                    button.setEnabled(true);
                    container.notice(Errors.text(this, error), Ui.Tone.ERROR);
                });
    }
}
