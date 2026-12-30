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
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import tn.horizon.unicompanion.data.Backend;
import tn.horizon.unicompanion.model.Course;
import tn.horizon.unicompanion.model.Material;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** PracticeSetupScreen in features/practice.tsx: written tasks and Python labs from one PDF. */
public class PracticeSetupActivity extends PageActivity {
    private static final String[] MODES = {"written", "coding", "mixed"};
    private static final String[] LEVELS = {"guided", "standard", "challenge"};
    private static final int[] MINUTES = {15, 30, 45};

    private String courseId;
    private String materialId;
    private String mode = "mixed";
    private String difficulty = "guided";
    private int minutes = 30;
    private String language = "en";
    private String key = Backend.newKey();
    private String lastPayload;
    private Page materials;
    private TextView modeNote;
    private FieldView topic;
    private Button generate;
    private List<Material> available = new ArrayList<>();
    private boolean sending;

    @Override
    protected void create(Bundle savedInstanceState) {
        courseId = getIntent().getStringExtra(Session.COURSE_ID);
        materialId = getIntent().getStringExtra(Session.MATERIAL_ID);
        title(getString(R.string.create_practice));
        page.title(getString(R.string.put_into_practice));
        page.body(getString(R.string.practice_intro));
        page.section(getString(R.string.choose_indexed_pdf));
        page.small(getString(R.string.practice_sources_note));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        page.add(list);
        materials = new Page(list);
        page.section(getString(R.string.practice_type));
        page.chips(Arrays.asList(getString(R.string.written), getString(R.string.coding_lab), getString(R.string.mixed)), 2, i -> {
            mode = MODES[i];
            renderModeNote();
        });
        modeNote = page.small("");
        renderModeNote();
        topic = page.field(getString(R.string.topic_optional), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, 1000);
        topic.input().setHint(R.string.topic_hint);
        page.section(getString(R.string.how_much_guidance));
        page.chips(Arrays.asList(getString(R.string.guided), getString(R.string.standard), getString(R.string.challenge)), 0,
                i -> difficulty = LEVELS[i]);
        page.section(getString(R.string.estimated_time));
        page.chips(Arrays.asList(getString(R.string.n_min, 15), getString(R.string.n_min, 30), getString(R.string.n_min, 45)), 1,
                i -> minutes = MINUTES[i]);
        page.chips(Arrays.asList(getString(R.string.english), getString(R.string.french)), 0, i -> language = i == 1 ? "fr" : "en");
        page.small(getString(R.string.practice_generated_note));
        generate = page.primary(getString(R.string.generate_practice), 0, v -> start());
        generate.setEnabled(false);
        loadCourse();
    }

    private void renderModeNote() {
        modeNote.setText(getString("written".equals(mode) ? R.string.mode_written
                : "coding".equals(mode) ? R.string.mode_coding : R.string.mode_mixed) + " " + getString(R.string.labs_local));
    }

    private void loadCourse() {
        materials.clear();
        View state = materials.inflate(R.layout.view_state);
        Ui.loading(state);
        load(() -> new Course(repository().get("/courses/" + courseId).object()), course -> {
            available = new ArrayList<>();
            for (Material material : course.materials) {
                if (material.pdf() && material.indexed) {
                    available.add(material);
                }
            }
            renderMaterials();
        }, error -> Ui.failed(state, Errors.text(this, error), v -> loadCourse()));
    }

    private void renderMaterials() {
        materials.clear();
        Material selected = null;
        for (Material material : available) {
            boolean chosen = material.id.equals(materialId);
            if (chosen) {
                selected = material;
            }
            View row = materials.row(chosen ? R.drawable.ic_check_circle2 : R.drawable.ic_file_text, material.title, null, v -> {
                materialId = material.id;
                renderMaterials();
            });
            row.setSelected(chosen);
            row.findViewById(R.id.row_chevron).setVisibility(View.GONE);
        }
        if (available.isEmpty()) {
            materials.empty(getString(R.string.no_indexed_pdf), getString(R.string.no_indexed_pdf_body), null, null);
        }
        if (selected != null) {
            materials.notice(getString(R.string.practice_source, selected.title), Ui.Tone.INFO);
        }
        generate.setEnabled(selected != null && !sending);
    }

    private void start() {
        JSONObject request;
        try {
            request = new JSONObject().put("kind", "practice").put("language", language).put("materialId", materialId)
                    .put("practice", new JSONObject().put("mode", mode).put("difficulty", difficulty).put("minutes", minutes));
            if (!topic.text().isEmpty()) {
                request.put("question", topic.text());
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
        generate.setEnabled(false);
        String sent = key;
        load(() -> repository().send("POST", "/courses/" + courseId + "/study-jobs", request, sent), job -> {
            startActivity(new Intent(this, JobActivity.class).putExtra(JobActivity.ID, ((JSONObject) job).optString("id")));
            finish();
        }, error -> {
            sending = false;
            generate.setEnabled(true);
            page.notice(Errors.text(this, error), Ui.Tone.ERROR);
            scrollToEnd();
        });
    }
}
