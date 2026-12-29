package tn.horizon.unicompanion;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

public final class LocaleHelper {
    public static final String PREFS = "settings";
    public static final String KEY = "language";

    private LocaleHelper() {
    }

    public static Context wrap(Context context) {
        String language = preferences(context).getString(KEY, "en");
        Locale locale = new Locale(language);
        Locale.setDefault(locale);
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        configuration.setLocale(locale);
        return context.createConfigurationContext(configuration);
    }

    public static void setLanguage(Context context, String language) {
        preferences(context).edit().putString(KEY, language).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
