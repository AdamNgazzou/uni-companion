package tn.horizon.unicompanion.app;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/** A signed-in screen on activity_page.xml whose content is built with {@link Page}. */
public abstract class PageActivity extends BaseActivity {
    protected Page page;
    protected Page footer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_page);
        if (!readSession()) {
            return;
        }
        page = new Page(findViewById(R.id.content));
        footer = new Page(findViewById(R.id.footer));
        create(savedInstanceState);
    }

    /** Called once the session is known. */
    protected abstract void create(Bundle savedInstanceState);

    protected void title(CharSequence title) {
        Ui.header(this, title);
    }

    /** Shows the footer when it has content. */
    protected void showFooter(boolean visible) {
        findViewById(R.id.footer).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    protected void scrollToEnd() {
        View scroll = findViewById(R.id.scroll);
        scroll.post(() -> ((android.widget.ScrollView) scroll).fullScroll(View.FOCUS_DOWN));
    }

    protected LinearLayout content() {
        return findViewById(R.id.content);
    }
}
