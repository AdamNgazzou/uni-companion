package tn.horizon.unicompanion.app;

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

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * The three tabs of (tabs)/_layout.tsx. Each tab is a Fragment so the tab bar stays put
 * while its content changes; every other screen is its own Activity.
 */
public class MainActivity extends BaseActivity {
    private BottomNavigationView tabs;
    private String pendingCourse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (!readSession()) {
            return;
        }
        tabs = findViewById(R.id.tabs);
        tabs.setOnItemSelectedListener(item -> {
            show(item.getItemId());
            return true;
        });
        tabs.setOnItemReselectedListener(item -> { });
        if (savedInstanceState == null) {
            open(getIntent());
        }
    }

    /** A course's "Course discussions" row comes back here with the Discuss tab and its course. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        open(intent);
    }

    private void open(Intent intent) {
        int tab = intent.getIntExtra(Session.TAB, R.id.tab_learn);
        String course = intent.getStringExtra(Session.COURSE_ID);
        if (tab == R.id.tab_discuss && course != null) {
            DiscussFragment discuss = (DiscussFragment) getSupportFragmentManager().findFragmentByTag(tag(tab));
            if (discuss != null) {
                discuss.filterCourse(course);
            } else {
                pendingCourse = course;
            }
        }
        if (tabs.getSelectedItemId() != tab) {
            tabs.setSelectedItemId(tab);
        } else {
            show(tab);
        }
    }

    /** Tabs are added once and then shown or hidden, so each keeps its search and scroll. */
    private void show(int tab) {
        FragmentManager fragments = getSupportFragmentManager();
        FragmentTransaction transaction = fragments.beginTransaction();
        for (int id : new int[] {R.id.tab_learn, R.id.tab_discuss, R.id.tab_you}) {
            Fragment fragment = fragments.findFragmentByTag(tag(id));
            if (id == tab && fragment == null) {
                transaction.add(R.id.tab_content, create(id), tag(id));
            } else if (id == tab) {
                transaction.show(fragment);
            } else if (fragment != null) {
                transaction.hide(fragment);
            }
        }
        transaction.commit();
    }

    private Fragment create(int tab) {
        if (tab == R.id.tab_discuss) {
            DiscussFragment discuss = new DiscussFragment();
            if (pendingCourse != null) {
                discuss.setArguments(DiscussFragment.forCourse(pendingCourse));
                pendingCourse = null;
            }
            return discuss;
        }
        return tab == R.id.tab_you ? new YouFragment() : new LearnFragment();
    }

    private static String tag(int tab) {
        return "tab-" + tab;
    }
}
