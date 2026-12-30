package tn.horizon.unicompanion.app;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.content.Context;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import tn.horizon.unicompanion.data.Account;
import tn.horizon.unicompanion.data.Repository;

public abstract class BaseActivity extends AppCompatActivity {
    protected Account account;
    protected String role = "";

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    /** False, and back to sign-in, when nobody is signed in (or the session just ended). */
    protected boolean readSession() {
        account = CompanionApp.of(this).account();
        if (account == null) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return false;
        }
        role = account.profile.role();
        return true;
    }

    /** A refused refresh or a sign-out elsewhere ends this screen's session. */
    @Override
    protected void onResume() {
        super.onResume();
        if (account != null && app().account() != account) {
            account = null;
            readSession();
        }
    }

    public Account account() {
        return account;
    }

    public Repository repository() {
        return account.repository;
    }

    public String role() {
        return role;
    }

    public CompanionApp app() {
        return CompanionApp.of(this);
    }

    /** Back to sign-in with a fresh task, so Back can't return to a signed-in screen. */
    public void signOut() {
        app().signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    public void setLanguage(String language) {
        LocaleHelper.setLanguage(this, language);
        recreate();
    }

    /** Runs {@code work} off the main thread and delivers to this screen while it exists. */
    public <T> void load(Tasks.Work<T> work, Tasks.Done<T> done, Tasks.Failed failed) {
        Tasks.run(this, app(), work, done, failed);
    }
}
