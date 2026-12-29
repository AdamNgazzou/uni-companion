package tn.horizon.unicompanion;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.List;

import tn.horizon.unicompanion.ui.Ui;

/** Discuss tab: the newest messages from every course space. */
public class DiscussFragment extends Fragment {
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_discuss, container, false);
        Ui.header(root.findViewById(R.id.header), getString(R.string.discuss_title), null);
        Ui.hero(root.findViewById(R.id.hero), getString(R.string.discuss_hero),
                getString(R.string.discuss_subtitle), true);
        return root;
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden) {
            refresh();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        MainActivity activity = (MainActivity) requireActivity();
        LinearLayout list = root.findViewById(R.id.posts);
        list.removeAllViews();
        List<Models.Post> posts = activity.database().recentPosts(50);
        for (Models.Post post : posts) {
            View row = PostViews.inflate(list, post, false, null);
            row.setOnClickListener(v -> {
                Intent intent = activity.sessionIntent(CourseActivity.class);
                intent.putExtra(Session.COURSE_ID, post.courseId);
                startActivity(intent);
            });
            list.addView(row);
        }
        if (posts.isEmpty()) {
            Ui.empty(list, getString(R.string.discuss_empty), getString(R.string.discuss_empty_body),
                    null, null);
        }
    }
}
