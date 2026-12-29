package tn.horizon.unicompanion;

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
        BookmarkControl.bind(this, findViewById(R.id.bookmark), findViewById(R.id.bookmark_error),
                "material", extras.getStringExtra(Session.MATERIAL_ID));
        Ui.bindNotice(findViewById(R.id.notice), getString(R.string.ai_caution), Ui.Tone.INFO);
    }
}
