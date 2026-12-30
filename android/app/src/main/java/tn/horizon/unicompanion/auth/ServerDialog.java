package tn.horizon.unicompanion.auth;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.view.View;

import androidx.appcompat.app.AlertDialog;

import tn.horizon.unicompanion.data.ServerConfig;
import tn.horizon.unicompanion.ui.FieldView;

/** Asks for the API address. Saving a different one signs out of the previous server. */
public final class ServerDialog {
    private ServerDialog() {
    }

    public static void show(BaseActivity activity, Runnable onChanged) {
        CompanionApp app = CompanionApp.of(activity);
        View view = activity.getLayoutInflater().inflate(R.layout.dialog_server, null);
        FieldView field = view.findViewById(R.id.origin);
        field.setText(app.server().origin());
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.server_title)
                .setView(view)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.server_default, null)
                .create();
        dialog.setOnShowListener(shown -> {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(
                    v -> field.setText(ServerConfig.DEFAULT));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String origin = ServerConfig.normalise(field.text());
                if (origin == null) {
                    field.setError(activity.getString(R.string.server_invalid));
                    return;
                }
                if (!origin.equals(app.server().origin())) {
                    app.changeServer(origin);
                }
                dialog.dismiss();
                onChanged.run();
            });
        });
        dialog.show();
    }
}
