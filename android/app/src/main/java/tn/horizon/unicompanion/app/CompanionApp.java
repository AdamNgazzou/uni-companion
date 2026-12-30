package tn.horizon.unicompanion.app;

import tn.horizon.unicompanion.app.*;
import tn.horizon.unicompanion.auth.*;
import tn.horizon.unicompanion.learn.*;
import tn.horizon.unicompanion.discuss.*;
import tn.horizon.unicompanion.study.*;
import tn.horizon.unicompanion.you.*;
import tn.horizon.unicompanion.data.demo.*;
import tn.horizon.unicompanion.R;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import tn.horizon.unicompanion.data.Account;
import tn.horizon.unicompanion.data.ApiClient;
import tn.horizon.unicompanion.data.DemoBackend;
import tn.horizon.unicompanion.data.HttpTransport;
import tn.horizon.unicompanion.data.Profile;
import tn.horizon.unicompanion.data.Repository;
import tn.horizon.unicompanion.data.SecureTokenStore;
import tn.horizon.unicompanion.data.ServerConfig;
import tn.horizon.unicompanion.data.StoredResponses;

/** Holds what every screen shares: the API client, the local database and the signed-in account. */
public final class CompanionApp extends Application {
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private ServerConfig server;
    private ApiClient api;
    private CompanionDb database;
    private StoredResponses responses;
    private volatile Account account;

    public static CompanionApp of(Context context) {
        return (CompanionApp) context.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        server = new ServerConfig(this);
        database = new CompanionDb(this);
        responses = new StoredResponses(this, database);
        api = newClient(server.origin());
    }

    private ApiClient newClient(String origin) {
        ApiClient client = new ApiClient(origin, new HttpTransport(), new SecureTokenStore(this));
        // A refused refresh token ends the session: its offline copies go, and every screen
        // returns to sign-in when it next shows (BaseActivity.onResume).
        client.setSessionListener(() -> {
            Account ended = account;
            if (ended != null && ended.mode == Account.Mode.SERVER) {
                ended.repository.forget();
                forgetAccount();
            }
        });
        return client;
    }

    public ExecutorService executor() {
        return executor;
    }

    public ApiClient api() {
        return api;
    }

    public CompanionDb database() {
        return database;
    }

    public ServerConfig server() {
        return server;
    }

    /** Changing the server signs out of the previous one. */
    public void changeServer(String origin) {
        signOut();
        server.setOrigin(origin);
        api = newClient(origin);
    }

    public Account account() {
        return account;
    }

    public Account signedInToServer(Profile profile) {
        account = new Account(Account.Mode.SERVER, profile, new Repository(api, responses, profile.id));
        savedProfile().edit().putString("profile", profile.json()).apply();
        return account;
    }

    /** Screenshot tests sign in with a fixture backend instead of a server. */
    @androidx.annotation.VisibleForTesting
    public void useAccount(Account testAccount) {
        account = testAccount;
    }

    public Account signedInToDemo(Models.User user) {
        DemoBackend demo = new DemoBackend(this, database, user);
        account = new Account(Account.Mode.DEMO, demo.profile(), new Repository(demo, null, "demo-" + user.id));
        return account;
    }

    /** The profile from the last server sign-in, to open the app offline with its saved data. */
    public Profile lastProfile() {
        String json = savedProfile().getString("profile", null);
        try {
            return json == null ? null : Profile.parse(json);
        } catch (JSONException e) {
            return null;
        }
    }

    /**
     * Signs out on this device and removes that account's offline copies. The tokens are gone
     * before this returns, so sign-in can't restore the session that just ended.
     */
    public void signOut() {
        Account current = account;
        if (current != null) {
            current.repository.forget();
        }
        forgetAccount();
        api.signOut();
        File[] reader = new File(getCacheDir(), "reader").listFiles();
        if (reader != null) {
            for (File file : reader) {
                file.delete();
            }
        }
    }

    private void forgetAccount() {
        account = null;
        Drafts.clearAll(this);
        savedProfile().edit().clear().apply();
    }

    private SharedPreferences savedProfile() {
        return getSharedPreferences("account", MODE_PRIVATE);
    }
}
