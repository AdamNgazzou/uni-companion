package tn.horizon.unicompanion;

import android.content.Context;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

public abstract class BaseActivity extends AppCompatActivity {
    protected long userId = -1;
    protected String userName = "";
    protected String email = "";
    protected String role = "";

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    protected boolean readSession() {
        userId = getIntent().getLongExtra(Session.USER_ID, -1);
        userName = valueOrEmpty(getIntent().getStringExtra(Session.NAME));
        email = valueOrEmpty(getIntent().getStringExtra(Session.EMAIL));
        role = valueOrEmpty(getIntent().getStringExtra(Session.ROLE));
        if (userId < 0) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return false;
        }
        return true;
    }

    protected void copySession(Intent intent) {
        intent.putExtra(Session.USER_ID, userId);
        intent.putExtra(Session.NAME, userName);
        intent.putExtra(Session.EMAIL, email);
        intent.putExtra(Session.ROLE, role);
    }

    /** Explicit intent to another screen, carrying the signed-in person. */
    public Intent sessionIntent(Class<?> screen) {
        Intent intent = new Intent(this, screen);
        copySession(intent);
        return intent;
    }

    public long userId() {
        return userId;
    }

    public String userName() {
        return userName;
    }

    public String email() {
        return email;
    }

    public String role() {
        return role;
    }

    /** Back to sign-in with a fresh task, so Back can't return to a signed-in screen. */
    public void signOut() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    public void setLanguage(String language) {
        LocaleHelper.setLanguage(this, language);
        recreate();
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
