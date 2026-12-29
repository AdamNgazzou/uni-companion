package tn.horizon.unicompanion;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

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

    private void show(int tab) {
        Fragment fragment = tab == R.id.tab_discuss ? new DiscussFragment()
                : tab == R.id.tab_you ? new YouFragment() : new LearnFragment();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.tab_content, fragment)
                .commit();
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
