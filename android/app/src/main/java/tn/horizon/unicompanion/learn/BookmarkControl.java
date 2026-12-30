package tn.horizon.unicompanion.learn;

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

import tn.horizon.unicompanion.ui.Ui;

/** BookmarkControl in features/forum-controls.tsx: Save for later / Remove from saved items. */
public final class BookmarkControl {
    private final BaseActivity activity;
    private final Button button;
    private final View error;
    private final String path;
    private boolean saved;

    private BookmarkControl(BaseActivity activity, Button button, View error, String kind, String id) {
        this.activity = activity;
        this.button = button;
        this.error = error;
        this.path = "/bookmarks/" + kind + "/" + id;
    }

    /** Bookmarks live on the server, so the demo hides the button. */
    public static void bind(BaseActivity activity, Button button, View error, String kind, String id) {
        if (activity.account().demo()) {
            button.setVisibility(View.GONE);
            return;
        }
        BookmarkControl control = new BookmarkControl(activity, button, error, kind, id);
        button.setOnClickListener(v -> control.toggle());
        control.reload();
    }

    private void reload() {
        button.setEnabled(false);
        activity.load(() -> activity.repository().get(path), result -> {
            saved = result.object().optBoolean("saved");
            render();
        }, failure -> {
            button.setEnabled(true);
            Ui.bindNotice(error, Errors.text(activity, failure), Ui.Tone.ERROR);
        });
    }

    private void toggle() {
        button.setEnabled(false);
        Ui.bindNotice(error, null, Ui.Tone.ERROR);
        activity.load(() -> activity.repository().send(saved ? "DELETE" : "PUT", path, null), result -> reload(),
                failure -> {
                    button.setEnabled(true);
                    Ui.bindNotice(error, Errors.text(activity, failure), Ui.Tone.ERROR);
                });
    }

    private void render() {
        button.setEnabled(true);
        button.setText(saved ? R.string.remove_saved : R.string.save_for_later);
    }
}
