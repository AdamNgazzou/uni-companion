package tn.horizon.unicompanion;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import tn.horizon.unicompanion.ui.Ui;

/** ProfileScreen in features/personal.tsx. */
public class YouFragment extends Fragment {
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_you, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        Ui.header(root.findViewById(R.id.header), getString(R.string.your_corner), null);
        String role = getString(AccessPolicy.isAdmin(activity.role()) ? R.string.role_admin : R.string.role_student);
        Ui.hero(root.findViewById(R.id.hero), activity.userName(),
                getString(R.string.university) + " · " + role, true);
        ((TextView) root.findViewById(R.id.email)).setText(activity.email());
        ((TextView) root.findViewById(R.id.section_progress)).setText(R.string.make_progress);
        Ui.bindNotice(root.findViewById(R.id.notice), getString(R.string.university_notice), Ui.Tone.INFO);
        root.findViewById(R.id.sign_out).setOnClickListener(v -> activity.signOut());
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
        LinearLayout rows = root.findViewById(R.id.rows);
        rows.removeAllViews();
        int joined = activity.database().enrollmentCount(activity.userId());
        Ui.row(rows, R.drawable.ic_graduation_cap, getString(R.string.row_courses),
                getResources().getQuantityString(R.plurals.row_courses_detail, joined, joined), null);
        Ui.row(rows, R.drawable.ic_settings, getString(R.string.row_language),
                getString(R.string.language_name), this::chooseLanguage);
        if (AccessPolicy.canAddCourse(activity.role())) {
            Ui.row(rows, R.drawable.ic_shield_check, getString(R.string.row_add_course),
                    getString(R.string.row_add_course_detail),
                    v -> startActivity(activity.sessionIntent(AdminActivity.class)));
        }
    }

    /** The language menu (res/menu/language.xml), as the course chapter on menus shows. */
    private void chooseLanguage(View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenuInflater().inflate(R.menu.language, menu.getMenu());
        menu.setOnMenuItemClickListener(item -> {
            ((MainActivity) requireActivity()).setLanguage(
                    item.getItemId() == R.id.action_french ? "fr" : "en");
            return true;
        });
        menu.show();
    }
}
