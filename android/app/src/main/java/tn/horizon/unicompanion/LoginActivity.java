package tn.horizon.unicompanion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/** features/auth-screen.tsx: the welcome page, then sign-in against the local SQLite accounts. */
public class LoginActivity extends BaseActivity {
    private static final String SIGNING_IN = "signingIn";

    private CompanionDb database;
    private FieldView emailInput;
    private FieldView passwordInput;
    private View error;
    private boolean signingIn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        database = new CompanionDb(this);
        Ui.logo(findViewById(R.id.logo));
        emailInput = findViewById(R.id.email);
        passwordInput = findViewById(R.id.password);
        error = findViewById(R.id.error);
        Ui.bindNotice(findViewById(R.id.demo), getString(R.string.demo_accounts), Ui.Tone.INFO);

        findViewById(R.id.start).setOnClickListener(v -> showSignIn(true));
        findViewById(R.id.have_account).setOnClickListener(v -> showSignIn(true));
        findViewById(R.id.back).setOnClickListener(v -> showSignIn(false));
        findViewById(R.id.login).setOnClickListener(v -> login());
        passwordInput.input().setOnEditorActionListener((TextView view, int action, android.view.KeyEvent event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                login();
                return true;
            }
            return false;
        });
        showSignIn(savedInstanceState != null && savedInstanceState.getBoolean(SIGNING_IN));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(SIGNING_IN, signingIn);
    }

    @Override
    public void onBackPressed() {
        if (signingIn) {
            showSignIn(false);
        } else {
            super.onBackPressed();
        }
    }

    private void showSignIn(boolean show) {
        signingIn = show;
        findViewById(R.id.welcome).setVisibility(show ? View.GONE : View.VISIBLE);
        findViewById(R.id.sign_in).setVisibility(show ? View.VISIBLE : View.GONE);
        findViewById(R.id.start).setVisibility(show ? View.GONE : View.VISIBLE);
        findViewById(R.id.have_account).setVisibility(show ? View.GONE : View.VISIBLE);
        findViewById(R.id.login).setVisibility(show ? View.VISIBLE : View.GONE);
        findViewById(R.id.back).setVisibility(show ? View.VISIBLE : View.GONE);
        Ui.bindNotice(error, null, Ui.Tone.ERROR);
    }

    private void login() {
        String address = emailInput.text();
        String password = passwordInput.rawText();
        Models.User user = address.isEmpty() || password.isEmpty() ? null : database.findUser(address, password);
        if (user == null) {
            Ui.bindNotice(error, getString(R.string.login_error), Ui.Tone.ERROR);
            return;
        }
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(Session.USER_ID, user.id);
        intent.putExtra(Session.NAME, user.name);
        intent.putExtra(Session.EMAIL, user.email);
        intent.putExtra(Session.ROLE, user.role);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        database.close();
        super.onDestroy();
    }
}
