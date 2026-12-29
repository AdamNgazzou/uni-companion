package tn.horizon.unicompanion;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

public class LoginActivity extends BaseActivity {
    private CompanionDb database;
    private EditText emailInput;
    private EditText passwordInput;
    private TextView error;

    @Override
    protected boolean showLogout() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        database = new CompanionDb(this);
        emailInput = findViewById(R.id.email);
        passwordInput = findViewById(R.id.password);
        error = findViewById(R.id.error);
    }

    public void login(View view) {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        if (email.length() == 0 || password.length() == 0) {
            error.setText(R.string.login_error);
            return;
        }
        Models.User user = database.findUser(email, password);
        if (user == null) {
            error.setText(R.string.login_error);
            return;
        }
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(Session.USER_ID, user.id);
        intent.putExtra(Session.NAME, user.name);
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
