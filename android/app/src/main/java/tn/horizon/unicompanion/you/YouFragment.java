package tn.horizon.unicompanion.you;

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
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tn.horizon.unicompanion.data.Account;
import tn.horizon.unicompanion.ui.Ui;

/** ProfileScreen in features/personal.tsx. */
public class YouFragment extends TabFragment {
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.fragment_you, container, false);
        Account account = base().account();
        Ui.header(root.findViewById(R.id.header), getString(R.string.your_corner), null);
        String subtitle = account.profile.university.isEmpty() ? getString(R.string.university)
                : account.profile.university;
        if (account.demo()) {
            subtitle += " · " + getString(R.string.demo_mode);
        }
        Ui.hero(root.findViewById(R.id.hero), account.profile.displayName, subtitle, true);
        ((TextView) root.findViewById(R.id.email)).setText(account.profile.email);
        ((TextView) root.findViewById(R.id.section_progress)).setText(R.string.make_progress);
        Ui.bindNotice(root.findViewById(R.id.notice), getString(R.string.university_notice), Ui.Tone.INFO);
        root.findViewById(R.id.sign_out).setOnClickListener(v -> base().signOut());
        return root;
    }

    @Override
    protected void refresh() {
        Account account = base().account();
        LinearLayout rows = root.findViewById(R.id.rows);
        rows.removeAllViews();
        if (!account.demo()) {
            // features/personal.tsx, in its order.
            open(rows, R.drawable.ic_graduation_cap, R.string.your_learning, R.string.your_learning_detail, ProgressActivity.class);
            open(rows, R.drawable.ic_bell, R.string.activity, R.string.activity_detail, ActivityActivity.class);
            open(rows, R.drawable.ic_message_circle, R.string.my_discussions, R.string.my_discussions_detail, MyDiscussionsActivity.class);
            open(rows, R.drawable.ic_bookmark, R.string.saved_items, R.string.saved_items_detail, SavedItemsActivity.class);
            if (AccessPolicy.canModerate(base().role())) {
                open(rows, R.drawable.ic_flag, R.string.community_reports, R.string.community_reports_detail, ReportsActivity.class);
            }
            open(rows, R.drawable.ic_sparkle, R.string.course_conversations, R.string.course_conversations_detail, TutorActivity.class);
            open(rows, R.drawable.ic_history, R.string.study_history, R.string.study_history_detail, HistoryActivity.class);
            open(rows, R.drawable.ic_settings, R.string.account_settings, R.string.account_settings_detail, SettingsActivity.class);
        }
        Ui.row(rows, R.drawable.ic_settings, getString(R.string.row_language),
                getString(R.string.language_name), this::chooseLanguage);
        if (!account.demo()) {
            Ui.row(rows, R.drawable.ic_external_link, getString(R.string.row_server),
                    base().app().server().origin(), v -> ServerDialog.show(base(), base()::signOut));
        }
        if (AccessPolicy.canAddCourse(base().role())) {
            Ui.row(rows, R.drawable.ic_shield_check, getString(R.string.row_add_course),
                    getString(R.string.row_add_course_detail),
                    v -> startActivity(new Intent(requireContext(), AdminActivity.class)));
        }
    }

    private void open(LinearLayout rows, int icon, int title, int detail, Class<?> screen) {
        Ui.row(rows, icon, getString(title), getString(detail), v -> startActivity(new Intent(requireContext(), screen)));
    }

    /** The language menu (res/menu/language.xml), as the course chapter on menus shows. */
    private void chooseLanguage(View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenuInflater().inflate(R.menu.language, menu.getMenu());
        menu.setOnMenuItemClickListener(item -> {
            base().setLanguage(item.getItemId() == R.id.action_french ? "fr" : "en");
            return true;
        });
        menu.show();
    }
}
