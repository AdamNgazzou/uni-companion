package tn.horizon.unicompanion;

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
import androidx.fragment.app.Fragment;

import java.util.Locale;

import tn.horizon.unicompanion.ui.Ui;

/** CoursesScreen in features/courses.tsx: greeting, search, My courses / Discover. */
public class LearnFragment extends Fragment {
    private View root;
    private boolean discover;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_learn, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        Ui.logo(root.findViewById(R.id.logo));
        String first = activity.userName().trim().split("\\s+")[0];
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
    public void onResume() {
        super.onResume();
        // Joining a course or adding one happens in other activities; refresh on return.
        render();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden) {
            render();
        }
    }

    private void render() {
        MainActivity activity = (MainActivity) requireActivity();
        String query = ((EditText) root.findViewById(R.id.search)).getText().toString()
                .trim().toLowerCase(Locale.ROOT);
        root.findViewById(R.id.discover_hint).setVisibility(discover ? View.VISIBLE : View.GONE);
        LinearLayout list = root.findViewById(R.id.courses);
        list.removeAllViews();
        int shown = 0;
        for (Models.Course course : activity.database().courses(activity.userId())) {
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

    private View card(ViewGroup parent, Models.Course course) {
        View card = getLayoutInflater().inflate(R.layout.view_course_card, parent, false);
        ((ImageView) card.findViewById(R.id.course_icon)).setImageResource(iconFor(course.title));
        ((TextView) card.findViewById(R.id.course_title)).setText(course.title);
        TextView detail = card.findViewById(R.id.course_detail);
        detail.setText(getResources().getQuantityString(R.plurals.resources_count, course.materialCount,
                getString(R.string.admin_curated), course.materialCount));
        detail.setTextColor(requireContext().getColor(R.color.blue));
        card.setContentDescription(course.title);
        card.setOnClickListener(v -> {
            Intent intent = ((MainActivity) requireActivity()).sessionIntent(CourseActivity.class);
            intent.putExtra(Session.COURSE_ID, course.id);
            startActivity(intent);
        });
        return card;
    }

    /** Same rule as CourseCard in features/courses.tsx. */
    static int iconFor(String title) {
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
