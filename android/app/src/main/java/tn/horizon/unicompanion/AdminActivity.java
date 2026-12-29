package tn.horizon.unicompanion;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/** Administrator only: add an admin-curated course to SQLite and see the accounts. */
public class AdminActivity extends BaseActivity {
    private CompanionDb database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        if (!readSession()) {
            return;
        }
        if (!AccessPolicy.canAddCourse(role)) {
            Toast.makeText(this, R.string.not_admin, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        database = new CompanionDb(this);
        Ui.header(this, getString(R.string.new_course));
        Ui.hero(findViewById(R.id.hero), getString(R.string.admin_hero), getString(R.string.admin_subtitle), true);
        ((TextView) findViewById(R.id.section_users)).setText(R.string.users);
        LinearLayout users = findViewById(R.id.users);
        for (Models.User user : database.users()) {
            Ui.row(users, AccessPolicy.isAdmin(user.role) ? R.drawable.ic_shield_check : R.drawable.ic_user_round,
                    user.name, user.email + " · " + getString(AccessPolicy.isAdmin(user.role)
                            ? R.string.role_admin : R.string.role_student), null);
        }
        findViewById(R.id.add_course).setOnClickListener(view -> addCourse());
    }

    private void addCourse() {
        if (!AccessPolicy.canAddCourse(role)) {
            finish();
            return;
        }
        FieldView title = findViewById(R.id.course_title);
        FieldView description = findViewById(R.id.course_description);
        if (title.text().isEmpty() || description.text().isEmpty()) {
            Ui.bindNotice(findViewById(R.id.result), getString(R.string.course_required), Ui.Tone.ERROR);
            return;
        }
        database.addCourse(title.text(), description.text());
        title.setText("");
        description.setText("");
        Ui.bindNotice(findViewById(R.id.result), getString(R.string.course_added), Ui.Tone.SUCCESS);
    }

    @Override
    protected void onDestroy() {
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }
}
