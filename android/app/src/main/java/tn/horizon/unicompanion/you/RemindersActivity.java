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

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.Locale;
import java.util.TimeZone;

import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/** RemindersScreen in features/learning.tsx: a daily time, a timezone, and quiet hours. */
public class RemindersActivity extends PageActivity {
    private boolean enabled;
    private View result;

    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.study_reminders));
        View state = page.inflate(R.layout.view_state);
        Ui.loading(state);
        load(() -> repository().get("/learning/reminder").object(), settings -> {
            page.clear();
            form(settings);
        }, error -> Ui.failed(state, Errors.text(this, error), v -> recreate()));
    }

    public static String time(int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60);
    }

    /** readTime(): HH:MM on a 24-hour clock, or -1. */
    public static int read(String value) {
        if (!value.matches("^([01]\\d|2[0-3]):[0-5]\\d$")) {
            return -1;
        }
        return Integer.parseInt(value.substring(0, 2)) * 60 + Integer.parseInt(value.substring(3));
    }

    private void form(JSONObject settings) {
        enabled = settings.optBoolean("enabled");
        page.body(getString(R.string.reminders_intro));
        page.row(R.drawable.ic_bell, getString(R.string.phone_notifications), getString(R.string.phone_notifications_detail),
                v -> startActivity(new Intent(this, PhoneNotificationsActivity.class)));
        page.chips(Arrays.asList(getString(R.string.off_label), getString(R.string.daily)), enabled ? 1 : 0, i -> {
            enabled = i == 1;
            Ui.bindNotice(result, null, Ui.Tone.SUCCESS);
        });
        FieldView at = page.field(getString(R.string.reminder_time), InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME, 5);
        at.setText(time(settings.optInt("minuteOfDay")));
        FieldView zone = page.field(getString(R.string.timezone), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, 100);
        zone.setText(settings.optString("timeZoneId"));
        page.small(getString(R.string.timezone_example));
        page.quiet(getString(R.string.use_phone_timezone), 0, v -> zone.setText(TimeZone.getDefault().getID()));
        page.section(getString(R.string.quiet_hours));
        FieldView from = page.field(getString(R.string.quiet_from), InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME, 5);
        from.setText(time(settings.optInt("quietStart")));
        FieldView until = page.field(getString(R.string.quiet_until), InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME, 5);
        until.setText(time(settings.optInt("quietEnd")));
        page.small(getString(R.string.quiet_hours_note));
        Button save = page.primary(getString(R.string.save_reminders), 0, null);
        result = page.notice(null, Ui.Tone.SUCCESS);
        save.setOnClickListener(v -> {
            int minute = read(at.text());
            int start = read(from.text());
            int end = read(until.text());
            if (minute < 0 || start < 0 || end < 0 || zone.text().isEmpty()) {
                Ui.bindNotice(result, getString(R.string.error_reminder), Ui.Tone.ERROR);
                return;
            }
            JSONObject body;
            try {
                body = new JSONObject().put("enabled", enabled).put("minuteOfDay", minute).put("timeZoneId", zone.text())
                        .put("quietStart", start).put("quietEnd", end);
            } catch (JSONException e) {
                return;
            }
            save.setEnabled(false);
            load(() -> repository().send("PUT", "/learning/reminder", body), saved -> {
                save.setEnabled(true);
                JSONObject value = (JSONObject) saved;
                String next = value == null || value.isNull("nextDueAt") ? null : value.optString("nextDueAt");
                Ui.bindNotice(result, value != null && value.optBoolean("enabled") && next != null
                        ? getString(R.string.reminder_saved_next, PostUi.dateTime(next), value.optString("timeZoneId"))
                        : getString(R.string.reminder_saved_off), Ui.Tone.SUCCESS);
            }, error -> {
                save.setEnabled(true);
                Ui.bindNotice(result, Errors.text(this, error), Ui.Tone.ERROR);
            });
        });
    }
}
