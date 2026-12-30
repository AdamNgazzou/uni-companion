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
import android.text.InputType;
import android.view.View;
import android.widget.Button;

import org.json.JSONObject;

import tn.horizon.unicompanion.data.Profile;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/** SettingsScreen in features/personal.tsx: name, hidden people, activity, password. */
public class SettingsActivity extends PageActivity {
    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.account_settings));
        page.section(getString(R.string.your_profile_section));
        FieldView name = page.field(getString(R.string.your_name), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, 80);
        name.setText(account.profile.displayName);
        Button saveName = page.primary(getString(R.string.save_name), 0, null);
        View nameResult = page.notice(null, Ui.Tone.SUCCESS);
        saveName.setOnClickListener(v -> {
            String value = name.text();
            if (value.isEmpty()) {
                return;
            }
            saveName.setEnabled(false);
            load(() -> {
                repository().send("PATCH", "/accounts/me", new JSONObject().put("displayName", value));
                return app().signedInToServer(Profile.from(repository().get("/accounts/me").object()));
            }, updated -> {
                account = updated;
                saveName.setEnabled(true);
                Ui.bindNotice(nameResult, getString(R.string.name_saved), Ui.Tone.SUCCESS);
            }, error -> {
                saveName.setEnabled(true);
                Ui.bindNotice(nameResult, Errors.text(this, error), Ui.Tone.ERROR);
            });
        });
        page.row(R.drawable.ic_eye_off, getString(R.string.hidden_participants), getString(R.string.hidden_detail),
                v -> startActivity(new Intent(this, BlockedActivity.class)));
        page.row(R.drawable.ic_bell, getString(R.string.activity_preferences), getString(R.string.activity_preferences_detail),
                v -> startActivity(new Intent(this, ActivitySettingsActivity.class)));
        page.row(R.drawable.ic_bell, getString(R.string.phone_notifications), getString(R.string.phone_notifications_detail),
                v -> startActivity(new Intent(this, PhoneNotificationsActivity.class)));
        page.section(getString(R.string.change_password));
        int password = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        FieldView current = page.field(getString(R.string.current_password), password, 128);
        FieldView next = page.field(getString(R.string.new_password), password, 128);
        page.small(getString(R.string.password_change_rule));
        Button update = page.secondary(getString(R.string.update_password), 0, null);
        View passwordResult = page.notice(null, Ui.Tone.ERROR);
        update.setOnClickListener(v -> {
            if (current.rawText().isEmpty() || next.rawText().length() < 12) {
                Ui.bindNotice(passwordResult, getString(R.string.password_rule), Ui.Tone.ERROR);
                return;
            }
            update.setEnabled(false);
            String from = current.rawText();
            String to = next.rawText();
            load(() -> repository().send("POST", "/accounts/change-password",
                    new JSONObject().put("currentPassword", from).put("newPassword", to)), r -> signOut(), error -> {
                update.setEnabled(true);
                Ui.bindNotice(passwordResult, Errors.text(this, error), Ui.Tone.ERROR);
            });
        });
    }
}
