package tn.horizon.unicompanion.auth;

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
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;

import org.json.JSONException;
import org.json.JSONObject;

import tn.horizon.unicompanion.data.ApiClient;
import tn.horizon.unicompanion.data.ApiException;
import tn.horizon.unicompanion.data.OfflineException;
import tn.horizon.unicompanion.data.Profile;
import tn.horizon.unicompanion.ui.FieldView;
import tn.horizon.unicompanion.ui.Ui;

/**
 * features/auth-screen.tsx. Signs in to the .NET server; when the server can't be reached, or
 * doesn't know the address, the course app's demo accounts still work from SQLite.
 */
public class LoginActivity extends BaseActivity {
    private enum Mode { WELCOME, LOGIN, REGISTER, VERIFY, FORGOT, RESET }

    private static final String MODE = "mode";

    private Mode mode = Mode.WELCOME;
    private FieldView email;
    private FieldView name;
    private FieldView password;
    private FieldView code;
    private Button submit;
    private boolean busy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CompanionApp app = CompanionApp.of(this);
        if (app.account() != null) {
            openApp();
            return;
        }
        setContentView(R.layout.activity_login);
        Ui.logo(findViewById(R.id.logo));
        email = findViewById(R.id.email);
        name = findViewById(R.id.name);
        password = findViewById(R.id.password);
        code = findViewById(R.id.code);
        submit = findViewById(R.id.submit);
        Ui.bindNotice(findViewById(R.id.demo), getString(R.string.demo_accounts), Ui.Tone.INFO);

        findViewById(R.id.start).setOnClickListener(v -> change(Mode.REGISTER));
        findViewById(R.id.have_account).setOnClickListener(v -> change(Mode.LOGIN));
        findViewById(R.id.back).setOnClickListener(v -> change(Mode.WELCOME));
        findViewById(R.id.forgot).setOnClickListener(v -> change(Mode.FORGOT));
        findViewById(R.id.resend).setOnClickListener(v -> change(Mode.VERIFY));
        findViewById(R.id.have_code).setOnClickListener(v -> change(Mode.RESET));
        findViewById(R.id.to_login).setOnClickListener(v -> change(Mode.LOGIN));
        findViewById(R.id.server).setOnClickListener(v -> ServerDialog.show(this, this::showServer));
        submit.setOnClickListener(v -> submit());
        password.input().setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        showServer();
        Mode saved = savedInstanceState == null ? Mode.WELCOME
                : Mode.valueOf(savedInstanceState.getString(MODE, Mode.WELCOME.name()));
        render(saved);
        if (savedInstanceState == null && app.api().hasSavedSession()) {
            restore();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(MODE, mode.name());
    }

    @Override
    public void onBackPressed() {
        if (mode != Mode.WELCOME) {
            change(Mode.WELCOME);
        } else {
            super.onBackPressed();
        }
    }

    /** A saved server session: reopen it, or open its offline copy when the server is away. */
    private void restore() {
        CompanionApp app = CompanionApp.of(this);
        setBusy(true);
        Tasks.run(this, app, () -> {
            try {
                return app.signedInToServer(Profile.from(app.api().get("/accounts/me")));
            } catch (OfflineException e) {
                Profile last = app.lastProfile();
                if (last == null) {
                    throw e;
                }
                return app.signedInToServer(last);
            }
        }, account -> openApp(), error -> {
            setBusy(false);
            if (!(error instanceof ApiException && ((ApiException) error).status == 401)) {
                Ui.bindNotice(findViewById(R.id.session_error), Errors.text(this, error), Ui.Tone.ERROR);
            }
        });
    }

    private void change(Mode next) {
        password.setText("");
        code.setText("");
        render(next);
    }

    private void render(Mode next) {
        mode = next;
        boolean welcome = mode == Mode.WELCOME;
        show(R.id.welcome, welcome);
        show(R.id.form, !welcome);
        show(R.id.back, !welcome);
        show(R.id.start, welcome);
        show(R.id.have_account, welcome);
        show(R.id.submit, !welcome);
        boolean needsPassword = mode == Mode.LOGIN || mode == Mode.REGISTER || mode == Mode.RESET;
        name.setVisibility(mode == Mode.REGISTER ? View.VISIBLE : View.GONE);
        password.setVisibility(needsPassword ? View.VISIBLE : View.GONE);
        show(R.id.password_rule, needsPassword && mode != Mode.LOGIN);
        code.setVisibility(mode == Mode.RESET ? View.VISIBLE : View.GONE);
        show(R.id.forgot, mode == Mode.LOGIN);
        show(R.id.resend, mode == Mode.LOGIN);
        show(R.id.demo, mode == Mode.LOGIN);
        show(R.id.have_code, mode == Mode.FORGOT);
        show(R.id.to_login, !welcome && mode != Mode.LOGIN);
        Ui.bindNotice(findViewById(R.id.error), null, Ui.Tone.ERROR);
        Ui.bindNotice(findViewById(R.id.notice), null, Ui.Tone.SUCCESS);
        if (!welcome) {
            Ui.hero(findViewById(R.id.hero), getString(title()), getString(subtitle()), true);
            password.setLabel(getString(mode == Mode.RESET ? R.string.new_password : R.string.password));
            submit.setText(action());
        }
    }

    private int title() {
        switch (mode) {
            case REGISTER: return R.string.register_hero;
            case VERIFY: return R.string.verify_hero;
            case FORGOT: return R.string.forgot_hero;
            case RESET: return R.string.reset_hero;
            default: return R.string.login_hero;
        }
    }

    private int subtitle() {
        switch (mode) {
            case REGISTER: return R.string.register_subtitle;
            case VERIFY: return R.string.verify_subtitle;
            default: return R.string.login_subtitle;
        }
    }

    private int action() {
        switch (mode) {
            case REGISTER: return R.string.create_account;
            case VERIFY: return R.string.resend_confirmation;
            case FORGOT: return R.string.send_reset_code;
            case RESET: return R.string.update_password;
            default: return R.string.login;
        }
    }

    private void submit() {
        if (busy) {
            return;
        }
        String address = email.text();
        String secret = password.rawText();
        boolean needsPassword = mode == Mode.LOGIN || mode == Mode.REGISTER || mode == Mode.RESET;
        if (address.isEmpty() || (needsPassword && secret.isEmpty())
                || (mode == Mode.REGISTER && name.text().isEmpty())
                || (mode == Mode.RESET && code.text().isEmpty())) {
            Ui.bindNotice(findViewById(R.id.error), getString(R.string.fill_fields), Ui.Tone.ERROR);
            return;
        }
        CompanionApp app = CompanionApp.of(this);
        setBusy(true);
        Ui.bindNotice(findViewById(R.id.error), null, Ui.Tone.ERROR);
        Ui.bindNotice(findViewById(R.id.notice), null, Ui.Tone.SUCCESS);
        if (mode == Mode.LOGIN) {
            Tasks.run(this, app, () -> signIn(app, address, secret), account -> openApp(), this::failed);
            return;
        }
        Mode sent = mode;
        String nameText = name.text();
        String codeText = code.text();
        Tasks.run(this, app, () -> {
            ApiClient api = app.api();
            JSONObject body = new JSONObject().put("email", address);
            String path;
            if (sent == Mode.REGISTER) {
                body.put("password", secret).put("displayName", nameText);
                path = "/accounts/register";
            } else if (sent == Mode.RESET) {
                body.put("code", codeText).put("newPassword", secret);
                path = "/accounts/reset-password";
            } else {
                path = sent == Mode.VERIFY ? "/accounts/resend-confirmation" : "/accounts/forgot-password";
            }
            return api.requestAnonymous("POST", path, body);
        }, result -> {
            setBusy(false);
            if (sent == Mode.RESET) {
                change(Mode.LOGIN);
                Ui.bindNotice(findViewById(R.id.notice), getString(R.string.password_updated), Ui.Tone.SUCCESS);
            } else if (sent == Mode.REGISTER) {
                change(Mode.VERIFY);
                Ui.bindNotice(findViewById(R.id.notice), getString(R.string.check_email), Ui.Tone.SUCCESS);
            } else {
                Ui.bindNotice(findViewById(R.id.notice), getString(sent == Mode.VERIFY
                        ? R.string.confirmation_sent : R.string.reset_sent), Ui.Tone.SUCCESS);
            }
        }, this::failed);
    }

    /** Server first; the demo accounts when the server is away or doesn't know them. */
    private static Object signIn(CompanionApp app, String address, String secret)
            throws OfflineException, ApiException, JSONException {
        try {
            app.api().signIn(address, secret);
        } catch (OfflineException | ApiException e) {
            boolean demoAllowed = e instanceof OfflineException || ((ApiException) e).status == 401;
            Models.User demo = demoAllowed ? app.database().findUser(address, secret) : null;
            if (demo == null) {
                throw e;
            }
            return app.signedInToDemo(demo);
        }
        // Signed in to the server: its profile completes the session, or the session is undone.
        try {
            return app.signedInToServer(Profile.from(app.api().get("/accounts/me")));
        } catch (OfflineException | ApiException | RuntimeException e) {
            app.api().signOut();
            throw e;
        }
    }

    private void failed(Exception error) {
        setBusy(false);
        Ui.bindNotice(findViewById(R.id.error), Errors.text(this, error), Ui.Tone.ERROR);
    }

    private void setBusy(boolean value) {
        busy = value;
        submit.setEnabled(!value);
        findViewById(R.id.have_account).setEnabled(!value);
        findViewById(R.id.start).setEnabled(!value);
    }

    private void showServer() {
        ((Button) findViewById(R.id.server)).setText(
                getString(R.string.server_label, CompanionApp.of(this).server().origin()));
    }

    private void show(int id, boolean visible) {
        findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void openApp() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
