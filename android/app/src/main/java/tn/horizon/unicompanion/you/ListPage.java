package tn.horizon.unicompanion.you;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import tn.horizon.unicompanion.ui.Page;
import tn.horizon.unicompanion.ui.Ui;

/**
 * A paged list on a {@link PageActivity}: loads {@code path(page)}, lets the screen draw each
 * response, and adds Previous / Page n / Next (Pager in community-personal.tsx).
 */
public final class ListPage {
    public interface Path {
        String at(int page);
    }

    public interface Draw {
        /** Draws the items and returns whether a next page exists. */
        boolean draw(Page list, JSONObject data);
    }

    private final PageActivity activity;
    private final Page list;
    private final Path path;
    private final Draw draw;
    private int page = 1;
    private int generation;

    ListPage(PageActivity activity, Page parent, Path path, Draw draw) {
        this.activity = activity;
        LinearLayout area = new LinearLayout(activity);
        area.setOrientation(LinearLayout.VERTICAL);
        parent.add(area);
        this.list = new Page(area);
        this.path = path;
        this.draw = draw;
    }

    public void first() {
        page = 1;
        reload();
    }

    public void reload() {
        list.clear();
        View state = list.inflate(R.layout.view_state);
        Ui.loading(state);
        int request = ++generation;
        String at = path.at(page);
        activity.load(() -> activity.repository().get(at), result -> {
            if (request != generation) {
                return;
            }
            Ui.loaded(state, result.offline);
            boolean more = draw.draw(list, result.object());
            if (page == 1 && !more) {
                return;
            }
            LinearLayout row = list.inline();
            Page pager = list.in(row);
            Button previous = pager.quiet(activity.getString(R.string.previous), 0, v -> {
                page--;
                reload();
            });
            TextView number = pager.small(activity.getString(R.string.page_n, page));
            number.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            Button next = pager.quiet(activity.getString(R.string.next), 0, v -> {
                page++;
                reload();
            });
            for (View button : new View[] {previous, next}) {
                button.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            }
            previous.setEnabled(page > 1);
            next.setEnabled(more);
        }, error -> {
            if (request == generation) {
                Ui.failed(state, Errors.text(activity, error), v -> reload());
            }
        });
    }
}
