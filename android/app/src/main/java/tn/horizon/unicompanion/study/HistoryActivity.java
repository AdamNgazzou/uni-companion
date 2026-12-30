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
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import java.util.Arrays;
import java.util.List;

import tn.horizon.unicompanion.model.Study;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** HistoryScreen in features/study.tsx: saved sessions (searchable) and quiz results. */
public class HistoryActivity extends PageActivity {
    private boolean attempts;
    private int pageNumber = 1;
    private String search = "";
    private String courseId;
    private Page list;
    private FieldView searchField;
    private int generation;

    @Override
    protected void create(Bundle savedInstanceState) {
        courseId = getIntent().getStringExtra(Session.COURSE_ID);
        title(getString(R.string.study_history));
        Ui.hero(page.inflate(R.layout.view_hero), getString(R.string.progress_lives_here),
                getString(R.string.pick_up_session), false);
        page.chips(Arrays.asList(getString(R.string.study_sessions), getString(R.string.quiz_results)), 0, i -> {
            attempts = i == 1;
            pageNumber = 1;
            searchField.setVisibility(attempts ? View.GONE : View.VISIBLE);
            reload();
        });
        searchField = page.field(getString(R.string.find_session), InputType.TYPE_CLASS_TEXT, 100);
        searchField.input().addTextChangedListener(new TextWatcher() {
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
        LinearLayout area = new LinearLayout(this);
        area.setOrientation(LinearLayout.VERTICAL);
        page.add(area);
        list = new Page(area);
        reload();
    }

    private void reload() {
        list.clear();
        View state = list.inflate(R.layout.view_state);
        Ui.loading(state);
        String course = courseId == null ? "" : "&courseId=" + Uri.encode(courseId);
        String path = attempts ? "/quiz-attempts?page=" + pageNumber + course
                : "/study-jobs?page=" + pageNumber + "&limit=20&q=" + Uri.encode(search) + course;
        int request = ++generation;
        load(() -> repository().get(path), result -> {
            if (request != generation) {
                return;
            }
            Ui.loaded(state, result.offline);
            int shown;
            int total = result.object().optInt("total", -1);
            if (attempts) {
                List<Study.Attempt> data = Study.Attempt.list(result.object());
                shown = data.size();
                for (Study.Attempt attempt : data) {
                    list.row(R.drawable.ic_check_circle2, StudyUi.first(attempt.title, getString(R.string.practice_result)),
                            getString(R.string.n_of_m_correct, attempt.correct, attempt.total) + " · "
                                    + StudyUi.first(attempt.courseTitle, PostUi.date(attempt.createdAt)),
                            v -> startActivity(new Intent(this, AttemptActivity.class).putExtra(AttemptActivity.ID, attempt.id)));
                }
            } else {
                List<Study.Job> data = Study.Job.list(result.object());
                shown = data.size();
                for (Study.Job job : data) {
                    StudyUi.historyEntry(this, list, job);
                }
            }
            if (shown == 0) {
                list.empty(getString(R.string.first_breakthrough), getString(R.string.first_breakthrough_body), null, null);
            }
            LinearLayout paging = list.inline();
            Page row = list.in(paging);
            Button previous = row.quiet(getString(R.string.previous), 0, v -> {
                pageNumber--;
                reload();
            });
            android.widget.TextView number = row.small(getString(R.string.page_n, pageNumber));
            number.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            Button next = row.quiet(getString(R.string.next), 0, v -> {
                pageNumber++;
                reload();
            });
            for (View view : new View[] {previous, next}) {
                view.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            }
            previous.setEnabled(pageNumber > 1);
            next.setEnabled(attempts ? shown >= 20 : pageNumber * 20 < total);
        }, error -> {
            if (request == generation) {
                Ui.failed(state, Errors.text(this, error), v -> reload());
            }
        });
    }
}
