package tn.horizon.unicompanion;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import tn.horizon.unicompanion.ui.Ui;

/**
 * PhoneNotificationsScreen in features/phone-notifications.tsx. Remote push in the RN app goes
 * through Expo's service; this Android build has no push credentials, so it says so plainly and
 * points to the in-app inbox.
 */
public class PhoneNotificationsActivity extends PageActivity {
    @Override
    protected void create(Bundle savedInstanceState) {
        title(getString(R.string.phone_notifications));
        page.body(getString(R.string.phone_intro));
        page.notice(getString(R.string.phone_unavailable), Ui.Tone.INFO);
        page.section(getString(R.string.private_previews));
        page.body(getString(R.string.private_previews_body));
        page.row(R.drawable.ic_bell, getString(R.string.activity), getString(R.string.open_inbox),
                v -> startActivity(new Intent(this, ActivityActivity.class)));
        page.quiet(getString(R.string.android_settings), R.drawable.ic_external_link, v -> openSettings());
    }

    /** The notification page from Android 8; the app's details page before that. */
    private void openSettings() {
        Intent intent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            page.notice(getString(R.string.error_404), Ui.Tone.ERROR);
        }
    }
}
