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
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.List;

import tn.horizon.unicompanion.data.Backend;
import tn.horizon.unicompanion.model.Course;
import tn.horizon.unicompanion.model.Material;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** StudySetupScreen in features/study.tsx: a summary or a quiz over a document or chapter. */
public class StudySetupActivity extends PageActivity {
    private static final String KIND = "kind";
    private static final String LANGUAGE = "language";

    private String courseId;
    private String kind;
    private String materialId;
    private String chapterId;
    private String language = "en";
    private int count = 5;
    private boolean chapter;
    private Course course;
    private String key = Backend.newKey();
    private String lastPayload;
    private FieldView question;
    private Button start;
    private Page sources;
    private boolean ready;
    private boolean sending;

    public static Intent intent(Context context, String courseId, String kind, String materialId, String chapterId,
                         String title, String language) {
        return new Intent(context, StudySetupActivity.class)
                .putExtra(Session.COURSE_ID, courseId).putExtra(KIND, kind)
                .putExtra(Session.MATERIAL_ID, materialId).putExtra(Session.CHAPTER_ID, chapterId)
                .putExtra(Session.TITLE, title).putExtra(LANGUAGE, language);
    }

    @Override
    protected void create(Bundle savedInstanceState) {
        Intent extras = getIntent();
        courseId = extras.getStringExtra(Session.COURSE_ID);
        String requested = extras.getStringExtra(KIND);
        kind = Arrays.asList("answer", "summary", "quiz").contains(requested) ? requested : "answer";
        materialId = blank(extras.getStringExtra(Session.MATERIAL_ID));
        chapterId = blank(extras.getStringExtra(Session.CHAPTER_ID));
        language = "fr".equals(extras.getStringExtra(LANGUAGE)) ? "fr" : "en";
        // Opened for a chapter alone (from a chapter summary): cover the chapter.
        chapter = chapterId != null && materialId == null;
        boolean answer = "answer".equals(kind);
        title(getString(answer ? R.string.ask_companion : "summary".equals(kind) ? R.string.summary : R.string.little_practice));
        Ui.hero(page.inflate(R.layout.view_hero), getString(answer ? R.string.what_hasnt_clicked
                        : "summary".equals(kind) ? R.string.big_picture : R.string.see_what_stuck),
                StudyUi.first(extras.getStringExtra(Session.TITLE), getString(R.string.grounded_course)), true);
        if (answer) {
            question = page.field(getString(R.string.your_question),
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 2000);
            question.input().setHint(R.string.question_hint);
        }
        page.section(getString(R.string.study_language));
        page.chips(Arrays.asList(getString(R.string.english), getString(R.string.french)),
                "fr".equals(language) ? 1 : 0, i -> language = i == 1 ? "fr" : "en");
        if (!answer && chapterId != null) {
            page.section(getString(R.string.cover_what));
            page.chips(Arrays.asList(getString(R.string.this_document), getString(R.string.this_section)), chapter ? 1 : 0, i -> {
                chapter = i == 1;
                renderSources();
            });
        }
        page.section(getString(R.string.sources_for_session));
        android.widget.LinearLayout list = new android.widget.LinearLayout(this);
        list.setOrientation(android.widget.LinearLayout.VERTICAL);
        page.add(list);
        sources = new Page(list);
        if ("quiz".equals(kind)) {
            page.section(getString(R.string.how_many));
            page.chips(Arrays.asList(getString(R.string.n_questions, 5), getString(R.string.n_questions, 10)), 0,
                    i -> count = i == 1 ? 10 : 5);
        }
        page.notice(getString(R.string.session_saved_server), Ui.Tone.INFO);
        start = footer.primary(getString(answer ? R.string.help_me_understand
                : "summary".equals(kind) ? R.string.build_summary : R.string.lets_practise), R.drawable.ic_arrow_right, v -> start());
        showFooter(true);
        start.setEnabled(false);
        loadCourse();
    }

    private static String blank(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private void loadCourse() {
        sources.clear();
        android.view.View state = sources.inflate(R.layout.view_state);
        Ui.loading(state);
        load(() -> new Course(repository().get("/courses/" + courseId).object()), loaded -> {
            course = loaded;
            renderSources();
        }, error -> Ui.failed(state, Errors.text(this, error), v -> loadCourse()));
    }

    /** sourceScope(): a chapter's PDFs, one PDF, or the whole course. */
    private List<Material> included() {
        List<Material> result = new java.util.ArrayList<>();
        for (Material material : course.materials) {
            if (chapter && chapterId != null ? chapterId.equals(material.lessonId)
                    : materialId == null || material.id.equals(materialId)) {
                result.add(material);
            }
        }
        return result;
    }

    private void renderSources() {
        if (course == null) {
            return;
        }
        sources.clear();
        // Every included PDF must be indexed: the server refuses a scope still processing.
        boolean anyPdf = false;
        boolean allIndexed = true;
        for (Material material : included()) {
            sources.small(material.title + " · " + getString(!material.pdf() ? R.string.not_used_pdf_only
                    : material.indexed ? R.string.indexed_pdf : R.string.indexing_pending));
            if (material.pdf()) {
                anyPdf = true;
                allIndexed &= material.indexed;
            }
        }
        ready = "answer".equals(kind) || (anyPdf && allIndexed);
        start.setEnabled(ready && !sending);
    }

    private void start() {
        JSONObject request;
        try {
            request = new JSONObject().put("kind", kind).put("language", language);
            if ("answer".equals(kind)) {
                String text = question.text();
                if (text.isEmpty()) {
                    question.setError(getString(R.string.fill_fields));
                    return;
                }
                request.put("question", text);
            }
            if (chapter && chapterId != null) {
                request.put("chapterId", chapterId);
            } else if (materialId != null) {
                request.put("materialId", materialId);
            }
            if ("quiz".equals(kind)) {
                request.put("count", count);
            }
        } catch (JSONException e) {
            return;
        }
        String json = request.toString();
        if (lastPayload != null && !lastPayload.equals(json)) {
            key = Backend.newKey();
        }
        lastPayload = json;
        sending = true;
        start.setEnabled(false);
        String sent = key;
        load(() -> repository().send("POST", "/courses/" + courseId + "/study-jobs", request, sent), job -> {
            startActivity(new Intent(this, JobActivity.class).putExtra(JobActivity.ID, ((JSONObject) job).optString("id")));
            finish();
        }, error -> {
            sending = false;
            start.setEnabled(ready);
            page.notice(Errors.text(this, error), Ui.Tone.ERROR);
            scrollToEnd();
        });
    }
}
