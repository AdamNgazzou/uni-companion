package tn.horizon.unicompanion;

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
    private CompanionDb database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (!readSession()) {
            return;
        }
        database = new CompanionDb(this);
        BottomNavigationView tabs = findViewById(R.id.tabs);
        tabs.setOnItemSelectedListener(item -> {
            show(item.getItemId());
            return true;
        });
        tabs.setOnItemReselectedListener(item -> { });
        if (savedInstanceState == null) {
            show(R.id.tab_learn);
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

    private static Fragment create(int tab) {
        return tab == R.id.tab_discuss ? new DiscussFragment()
                : tab == R.id.tab_you ? new YouFragment() : new LearnFragment();
    }

    private static String tag(int tab) {
        return "tab-" + tab;
    }

    /** Shared by the tab fragments; closed with the activity. */
    public CompanionDb database() {
        return database;
    }

    @Override
    protected void onDestroy() {
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }
}
