package tn.horizon.unicompanion.learn;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/** Administrator only: add a course (POST /courses) and, in the demo, see the accounts. */
public class AdminActivity extends BaseActivity {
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
        Ui.header(this, getString(R.string.new_course));
        Ui.hero(findViewById(R.id.hero), getString(R.string.admin_hero), getString(R.string.admin_subtitle), true);
        TextView usersTitle = findViewById(R.id.section_users);
        LinearLayout users = findViewById(R.id.users);
        if (account.demo()) {
            usersTitle.setText(R.string.users);
            for (Models.User user : app().database().users()) {
                Ui.row(users, AccessPolicy.isAdmin(user.role) ? R.drawable.ic_shield_check : R.drawable.ic_user_round,
                        user.name, user.email + " · " + getString(AccessPolicy.isAdmin(user.role)
                                ? R.string.role_admin : R.string.role_student), null);
            }
        } else {
            usersTitle.setVisibility(View.GONE);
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
        View result = findViewById(R.id.result);
        if (title.text().isEmpty() || description.text().isEmpty()) {
            Ui.bindNotice(result, getString(R.string.course_required), Ui.Tone.ERROR);
            return;
        }
        Button button = findViewById(R.id.add_course);
        button.setEnabled(false);
        String titleText = title.text();
        String descriptionText = description.text();
        load(() -> repository().send("POST", "/courses",
                new JSONObject().put("title", titleText).put("description", descriptionText)), created -> {
            button.setEnabled(true);
            title.setText("");
            description.setText("");
            Ui.bindNotice(result, getString(R.string.course_added), Ui.Tone.SUCCESS);
        }, error -> {
            button.setEnabled(true);
            Ui.bindNotice(result, Errors.text(this, error), Ui.Tone.ERROR);
        });
    }
}
