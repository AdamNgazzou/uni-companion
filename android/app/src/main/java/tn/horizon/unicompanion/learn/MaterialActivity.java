package tn.horizon.unicompanion.learn;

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
import android.widget.LinearLayout;

import tn.horizon.unicompanion.ui.Ui;

/** MaterialScreen in features/courses.tsx: one resource and the ways to study it. */
public class MaterialActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_material);
        if (!readSession()) {
            return;
        }
        Intent extras = getIntent();
        String title = extras.getStringExtra(Session.TITLE);
        Ui.header(this, getString(R.string.study_resource));
        Ui.hero(findViewById(R.id.hero), title == null ? getString(R.string.course_material) : title,
                getString(R.string.material_subtitle), false);
        LinearLayout rows = findViewById(R.id.rows);
        Ui.row(rows, R.drawable.ic_file_text, getString(R.string.read_original),
                getString(R.string.read_original_detail), v -> startActivity(
                        new Intent(this, ReaderActivity.class).putExtras(extras)));
        if (!account.demo()) {
            String courseId = extras.getStringExtra(Session.COURSE_ID);
            String materialId = extras.getStringExtra(Session.MATERIAL_ID);
            String chapterId = extras.getStringExtra(Session.CHAPTER_ID);
            Ui.row(rows, R.drawable.ic_book_open, getString(R.string.summary), getString(R.string.summary_detail),
                    v -> startActivity(StudySetupActivity.intent(this, courseId, "summary", materialId, chapterId, title, null)));
            Ui.row(rows, R.drawable.ic_message_circle, getString(R.string.course_tutor), getString(R.string.tutor_material_detail),
                    v -> startActivity(TutorActivity.forScope(this, courseId, materialId, chapterId)));
            Ui.row(rows, R.drawable.ic_help_circle, getString(R.string.quiz), getString(R.string.quiz_detail),
                    v -> startActivity(StudySetupActivity.intent(this, courseId, "quiz", materialId, chapterId, title, null)));
            Ui.row(rows, R.drawable.ic_code2, getString(R.string.exercises_labs), getString(R.string.exercises_from_pdf),
                    v -> startActivity(new Intent(this, PracticeSetupActivity.class).putExtra(Session.COURSE_ID, courseId)
                            .putExtra(Session.MATERIAL_ID, materialId)));
        }
        BookmarkControl.bind(this, findViewById(R.id.bookmark), findViewById(R.id.bookmark_error),
                "material", extras.getStringExtra(Session.MATERIAL_ID));
        Ui.bindNotice(findViewById(R.id.notice), getString(R.string.ai_caution), Ui.Tone.INFO);
    }
}
