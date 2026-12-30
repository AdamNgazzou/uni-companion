package tn.horizon.unicompanion.discuss;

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
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import tn.horizon.unicompanion.model.Course;
import tn.horizon.unicompanion.model.Post;
import tn.horizon.unicompanion.ui.Ui;

/** DiscussionFeed in features/community.tsx: course, sort and kind filters, 15 threads a page. */
public class DiscussFragment extends TabFragment {
    private static final String COURSE = "course";
    private static final int PAGE_SIZE = 15;

    private View root;
    private String courseId = "";
    private String sort = "recent";
    private String kind = "";
    private int page = 1;
    private boolean coursesLoaded;
    private List<Course> courses;
    private int generation;

    public static Bundle forCourse(String courseId) {
        Bundle arguments = new Bundle();
        arguments.putString(COURSE, courseId);
        return arguments;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_discuss, container, false);
        if (getArguments() != null) {
            courseId = getArguments().getString(COURSE, "");
        }
        Ui.header(root.findViewById(R.id.header), getString(R.string.discuss_title), null);
        root.findViewById(R.id.start).setOnClickListener(v -> startActivity(
                new Intent(requireContext(), ComposeActivity.class).putExtra(Session.COURSE_ID, courseId)));
        ((RadioGroup) root.findViewById(R.id.sort)).setOnCheckedChangeListener((group, checked) -> {
            sort = checked == R.id.sort_top ? "top" : "recent";
            page = 1;
            loadPosts();
        });
        ((RadioGroup) root.findViewById(R.id.kinds)).setOnCheckedChangeListener((group, checked) -> {
            kind = checked == R.id.kind_question ? "Question" : checked == R.id.kind_tip ? "Study tip"
                    : checked == R.id.kind_discussion ? "Discussion" : "";
            page = 1;
            loadPosts();
        });
        root.findViewById(R.id.previous_page).setOnClickListener(v -> {
            page = Math.max(1, page - 1);
            loadPosts();
        });
        root.findViewById(R.id.next_page).setOnClickListener(v -> {
            page++;
            loadPosts();
        });
        return root;
    }

    /** Opened from a course's "Course discussions" row. */
    public void filterCourse(String id) {
        courseId = id;
        page = 1;
        if (root != null) {
            renderCourses(null);
            loadPosts();
        }
    }

    @Override
    protected void refresh() {
        if (!coursesLoaded) {
            load(() -> base().repository().get("/courses?limit=100"), result -> {
                coursesLoaded = true;
                renderCourses(Course.list(result.object()));
            }, error -> renderCourses(null));
        }
        loadPosts();
    }

    private void renderCourses(@Nullable List<Course> loaded) {
        if (loaded != null) {
            courses = loaded;
        }
        RadioGroup group = root.findViewById(R.id.courses);
        group.setOnCheckedChangeListener(null);
        group.removeAllViews();
        group.addView(chip(group, View.generateViewId(), getString(R.string.all_campus), courseId.isEmpty(), ""));
        if (courses != null) {
            for (Course course : courses) {
                group.addView(chip(group, View.generateViewId(), course.title, course.id.equals(courseId), course.id));
            }
        }
        group.setOnCheckedChangeListener((radio, checked) -> {
            RadioButton chosen = radio.findViewById(checked);
            courseId = chosen == null ? "" : (String) chosen.getTag();
            page = 1;
            loadPosts();
        });
    }

    private RadioButton chip(RadioGroup group, int id, String label, boolean checked, String tag) {
        RadioButton chip = (RadioButton) getLayoutInflater().inflate(R.layout.view_chip, group, false);
        chip.setId(id);
        chip.setText(label);
        chip.setTag(tag);
        chip.setChecked(checked);
        return chip;
    }

    private void loadPosts() {
        View state = root.findViewById(R.id.state);
        Ui.loading(state);
        String path = "/community/posts?sort=" + sort + "&page=" + page
                + (courseId.isEmpty() ? "" : "&courseId=" + Uri.encode(courseId))
                + (kind.isEmpty() ? "" : "&kind=" + Uri.encode(kind));
        int request = ++generation;
        load(() -> base().repository().get(path), result -> {
            if (request != generation) {
                return;
            }
            Ui.loaded(state, result.offline);
            render(new Post.Page(result.object()));
        }, error -> {
            if (request != generation) {
                return;
            }
            Ui.failed(state, Errors.text(requireContext(), error), v -> loadPosts());
            ((LinearLayout) root.findViewById(R.id.posts)).removeAllViews();
            root.findViewById(R.id.paging).setVisibility(View.GONE);
        });
    }

    private void render(Post.Page data) {
        ((TextView) root.findViewById(R.id.total)).setText(
                getResources().getQuantityString(R.plurals.threads, data.total, data.total));
        boolean sample = false;
        LinearLayout list = root.findViewById(R.id.posts);
        list.removeAllViews();
        for (Post post : data.posts) {
            sample |= post.sample;
            list.addView(preview(list, post));
        }
        root.findViewById(R.id.sample_note).setVisibility(sample ? View.VISIBLE : View.GONE);
        if (data.total == 0) {
            Ui.empty(list, getString(R.string.first_to_ask), getString(R.string.first_to_ask_body), null, null);
        }
        boolean paged = data.total > PAGE_SIZE;
        root.findViewById(R.id.paging).setVisibility(paged ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.previous_page).setEnabled(page > 1);
        root.findViewById(R.id.next_page).setEnabled(page * PAGE_SIZE < data.total);
        ((TextView) root.findViewById(R.id.page_number)).setText(String.valueOf(page));
    }

    private View preview(ViewGroup parent, Post post) {
        View view = getLayoutInflater().inflate(R.layout.view_thread_preview, parent, false);
        PostUi.identity(view.findViewById(R.id.identity), post);
        TextView where = view.findViewById(R.id.preview_where);
        where.setText(PostUi.where(requireContext(), post));
        ((TextView) view.findViewById(R.id.preview_title)).setText(post.title);
        ((TextView) view.findViewById(R.id.preview_body)).setText(post.body);
        View open = view.findViewById(R.id.preview_open);
        open.setContentDescription(getString(R.string.open_discussion, post.title));
        open.setOnClickListener(v -> PostUi.openThread(requireContext(), post.id));
        PostUi.votes(base(), view.findViewById(R.id.votes), post, true, null);
        return view;
    }
}
