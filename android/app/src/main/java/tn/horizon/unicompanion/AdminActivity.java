package tn.horizon.unicompanion;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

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
        ListView users = findViewById(R.id.users);
        users.setAdapter(new ArrayAdapter<Models.User>(
                this, android.R.layout.simple_list_item_1, database.users()));
        findViewById(R.id.add_course).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                addCourse();
            }
        });
    }

    private void addCourse() {
        if (!AccessPolicy.canAddCourse(role)) {
            finish();
            return;
        }
        EditText title = findViewById(R.id.course_title);
        EditText description = findViewById(R.id.course_description);
        String titleText = title.getText().toString().trim();
        String descriptionText = description.getText().toString().trim();
        if (titleText.length() == 0 || descriptionText.length() == 0) {
            Toast.makeText(this, R.string.course_required, Toast.LENGTH_SHORT).show();
            return;
        }
        database.addCourse(titleText, descriptionText);
        title.setText("");
        description.setText("");
        Toast.makeText(this, R.string.course_added, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }
}
