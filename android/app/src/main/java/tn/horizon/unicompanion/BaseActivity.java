package tn.horizon.unicompanion;

import android.content.Context;
import android.content.Intent;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;

public abstract class BaseActivity extends AppCompatActivity {
    protected long userId = -1;
    protected String userName = "";
    protected String role = "";

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    protected boolean showLogout() {
        return true;
    }

    protected boolean readSession() {
        userId = getIntent().getLongExtra(Session.USER_ID, -1);
        userName = getIntent().getStringExtra(Session.NAME);
        role = getIntent().getStringExtra(Session.ROLE);
        if (userName == null) {
            userName = "";
        }
        if (role == null) {
            role = "";
        }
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
        intent.putExtra(Session.ROLE, role);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main, menu);
        MenuItem logout = menu.findItem(R.id.action_logout);
        if (logout != null) {
            logout.setVisible(showLogout());
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_english) {
            LocaleHelper.setLanguage(this, "en");
            recreate();
            return true;
        }
        if (id == R.id.action_french) {
            LocaleHelper.setLanguage(this, "fr");
            recreate();
            return true;
        }
        if (id == R.id.action_logout) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
