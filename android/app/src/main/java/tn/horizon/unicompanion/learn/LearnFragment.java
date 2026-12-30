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
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tn.horizon.unicompanion.model.Course;
import tn.horizon.unicompanion.model.Study;
import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** CoursesScreen in features/courses.tsx: greeting, search, My courses / Discover. */
public class LearnFragment extends TabFragment {
    private View root;
    private boolean discover;
    private List<Course> courses = new ArrayList<>();
    private boolean loaded;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_learn, container, false);
        Ui.logo(root.findViewById(R.id.logo));
        String first = base().account().profile.firstName();
        Ui.hero(root.findViewById(R.id.hero),
                getString(R.string.learn_hero, first.isEmpty() ? getString(R.string.friend) : first),
                getString(R.string.learn_subtitle), true);
        ((TextView) root.findViewById(R.id.section_courses)).setText(R.string.your_courses);

        EditText search = root.findViewById(R.id.search);
        View clear = root.findViewById(R.id.clear_search);
        clear.setOnClickListener(v -> search.setText(""));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                clear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                render();
            }
        });
        RadioGroup filter = root.findViewById(R.id.filter);
        filter.setOnCheckedChangeListener((group, checked) -> {
            discover = checked == R.id.filter_all;
            render();
        });
        return root;
    }

    @Override
    protected void refresh() {
        if (!base().account().demo()) {
            loadActivityAndResume();
        }
        View state = root.findViewById(R.id.state);
        if (!loaded) {
            Ui.loading(state);
        }
        load(() -> base().repository().get("/courses?limit=100"), result -> {
            loaded = true;
            courses = Course.list(result.object());
            Ui.loaded(state, result.offline);
            render();
        }, error -> {
            Ui.failed(state, Errors.text(requireContext(), error), v -> refresh());
            if (!loaded) {
                ((LinearLayout) root.findViewById(R.id.courses)).removeAllViews();
            }
        });
    }

    /** ActivityBell's unread count, and the study session to pick up (CoursesScreen). */
    private void loadActivityAndResume() {
        View bell = root.findViewById(R.id.bell);
        bell.setVisibility(View.VISIBLE);
        bell.setOnClickListener(v -> startActivity(new Intent(requireContext(), ActivityActivity.class)));
        load(() -> base().repository().get("/activity/count").object(), count -> {
            int unread = count.optInt("count");
            TextView badge = root.findViewById(R.id.bell_count);
            badge.setText(unread > 99 ? "99+" : String.valueOf(unread));
            badge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
            bell.setContentDescription(unread > 0 ? getString(R.string.activity_unread, unread) : getString(R.string.activity));
        }, error -> { });
        load(() -> Study.Job.list(base().repository().get("/study-jobs").object()), jobs -> {
            LinearLayout resume = root.findViewById(R.id.resume);
            resume.removeAllViews();
            Study.Job recent = null;
            for (Study.Job job : jobs) {
                if (Study.pending(job.state)) {
                    recent = job;
                    break;
                }
            }
            if (recent == null && !jobs.isEmpty()) {
                recent = jobs.get(0);
            }
            if (recent == null) {
                return;
            }
            Study.Job chosen = recent;
            boolean running = Study.pending(chosen.state);
            Page card = new Page(resume).in(new Page(resume).card(R.color.blue_soft));
            card.title(getString(running ? R.string.session_running : R.string.pick_up_where)).setPadding(0, 0, 0, 0);
            card.body(StudyUi.first(chosen.title, getString(R.string.saved_study_session)));
            card.small(StudyUi.first(chosen.courseTitle, "") + " · " + StudyUi.first(chosen.scopeTitle, ""));
            card.primary(getString(running ? R.string.view_progress : R.string.open_last_session), 0,
                    v -> StudyUi.open(requireContext(), chosen));
        }, error -> { });
    }

    private void render() {
        if (!loaded) {
            return;
        }
        String query = ((EditText) root.findViewById(R.id.search)).getText().toString()
                .trim().toLowerCase(Locale.ROOT);
        root.findViewById(R.id.discover_hint).setVisibility(discover ? View.VISIBLE : View.GONE);
        LinearLayout list = root.findViewById(R.id.courses);
        list.removeAllViews();
        int shown = 0;
        for (Course course : courses) {
            if ((discover || course.joined) && course.title.toLowerCase(Locale.ROOT).contains(query)) {
                list.addView(card(list, course));
                shown++;
            }
        }
        if (shown == 0) {
            boolean searching = !query.isEmpty();
            Ui.empty(list,
                    getString(searching ? R.string.no_matches : R.string.semester_starts),
                    getString(searching ? R.string.no_matches_body : R.string.semester_starts_body),
                    getString(R.string.explore_courses),
                    v -> {
                        ((EditText) root.findViewById(R.id.search)).setText("");
                        ((RadioGroup) root.findViewById(R.id.filter)).check(R.id.filter_all);
                    });
        }
    }

    private View card(ViewGroup parent, Course course) {
        View card = getLayoutInflater().inflate(R.layout.view_course_card, parent, false);
        ((ImageView) card.findViewById(R.id.course_icon)).setImageResource(iconFor(course.title));
        ((TextView) card.findViewById(R.id.course_title)).setText(course.title);
        TextView detail = card.findViewById(R.id.course_detail);
        detail.setText(getResources().getQuantityString(R.plurals.resources_count, course.materialCount,
                getString(origin(course)), course.materialCount));
        detail.setTextColor(requireContext().getColor(course.curated ? R.color.blue : R.color.muted));
        card.setContentDescription(course.title);
        card.setOnClickListener(v -> startActivity(new Intent(requireContext(), CourseActivity.class)
                .putExtra(Session.COURSE_ID, course.id)));
        return card;
    }

    /** Admin curated, recognised student course, or student-created (Badge in ui.tsx). */
    public static int origin(Course course) {
        return course.curated ? R.string.admin_curated
                : course.recognized ? R.string.recognised_student : R.string.student_created;
    }

    /** Same rule as CourseCard in features/courses.tsx. */
    public static int iconFor(String title) {
        String lower = title.toLowerCase(Locale.ROOT);
        if (lower.contains("data")) {
            return R.drawable.ic_database;
        }
        if (lower.contains("machine") || lower.contains("cloud")) {
            return R.drawable.ic_cpu;
        }
        return R.drawable.ic_book_open;
    }
}
