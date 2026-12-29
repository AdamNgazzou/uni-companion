package tn.horizon.unicompanion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends BaseActivity {
    private CompanionDb database;
    private List<Models.Course> courses = new ArrayList<Models.Course>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        if (!readSession()) {
            return;
        }
        database = new CompanionDb(this);
        Button admin = findViewById(R.id.admin);
        admin.setVisibility(AccessPolicy.isAdmin(role) ? View.VISIBLE : View.GONE);
        admin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!AccessPolicy.canAddCourse(role)) {
                    return;
                }
                Intent intent = new Intent(HomeActivity.this, AdminActivity.class);
                copySession(intent);
                startActivity(intent);
            }
        });
        ListView list = findViewById(R.id.courses);
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                Intent intent = new Intent(HomeActivity.this, CourseActivity.class);
                copySession(intent);
                intent.putExtra(Session.COURSE_ID, courses.get(position).id);
                startActivity(intent);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (userId < 0 || database == null) {
            return;
        }
        TextView welcome = findViewById(R.id.welcome);
        String roleLabel = AccessPolicy.isAdmin(role) ? getString(R.string.role_admin) : getString(R.string.role_student);
        welcome.setText(getString(R.string.welcome, userName, roleLabel));
        courses = database.courses();
        ListView list = findViewById(R.id.courses);
        list.setAdapter(new ArrayAdapter<Models.Course>(this, android.R.layout.simple_list_item_1, courses));
    }

    @Override
    protected void onDestroy() {
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }
}
