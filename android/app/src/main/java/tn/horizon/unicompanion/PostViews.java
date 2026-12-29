package tn.horizon.unicompanion;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import tn.horizon.unicompanion.ui.Ui;

/** One discussion message (view_post.xml), used in a course and in the Discuss tab. */
final class PostViews {
    private PostViews() {
    }

    static View inflate(ViewGroup parent, Models.Post post, boolean canDelete, View.OnClickListener onDelete) {
        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.view_post, parent, false);
        ((TextView) row.findViewById(R.id.post_avatar)).setText(Ui.initial(post.author));
        ((TextView) row.findViewById(R.id.post_author)).setText(post.author);
        ((TextView) row.findViewById(R.id.post_body)).setText(post.body);
        TextView course = row.findViewById(R.id.post_course);
        if (post.courseTitle != null) {
            course.setText(post.courseTitle);
            course.setVisibility(View.VISIBLE);
        }
        View delete = row.findViewById(R.id.post_delete);
        delete.setVisibility(canDelete ? View.VISIBLE : View.GONE);
        delete.setOnClickListener(onDelete);
        return row;
    }
}
