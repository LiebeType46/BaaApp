package org.baanet.baaapp.common;

import android.content.Context;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.IdRes;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

public class LanguageService {

    private static final String TAG = "LanguageService";
    private static final String PREFS = "baa_prefs";
    private static final String LANGUAGE_KEY = "app_language";

    private static volatile LanguageService instance;

    private final Properties strings = new Properties();
    private final AppLanguage selectedLanguage;

    private LanguageService(Context context, AppLanguage language) {
        selectedLanguage = language;
        load(context, AppLanguage.JAPANESE.assetName());
        if (language != AppLanguage.JAPANESE) load(context, language.assetName());
    }

    public static LanguageService get(Context context) {
        Context app = context.getApplicationContext();
        AppLanguage language = getSelectedLanguage(app);
        LanguageService current = instance;
        if (current == null || current.selectedLanguage != language) {
            synchronized (LanguageService.class) {
                language = getSelectedLanguage(app);
                if (instance == null || instance.selectedLanguage != language) {
                    instance = new LanguageService(app, language);
                }
                current = instance;
            }
        }
        return current;
    }

    public static AppLanguage getSelectedLanguage(Context context) {
        Object code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getAll().get(LANGUAGE_KEY);
        return AppLanguage.fromCode(code instanceof String ? (String) code : null);
    }

    public static void saveSelectedLanguage(Context context, AppLanguage language) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(LANGUAGE_KEY, language.code()).apply();
    }

    public String t(String key) {
        return strings.getProperty(key, key);
    }

    public String format(String key, Object... args) {
        return String.format(Locale.getDefault(), t(key), args);
    }

    public void setText(View root, @IdRes int viewId, String key) {
        TextView view = root.findViewById(viewId);
        if (view != null) {
            view.setText(t(key));
        }
    }

    public void setHint(View root, @IdRes int viewId, String key) {
        TextView view = root.findViewById(viewId);
        if (view != null) {
            view.setHint(t(key));
        }
    }

    public void setMenuTitle(Menu menu, int itemId, String key) {
        if (menu == null) {
            return;
        }

        MenuItem item = menu.findItem(itemId);
        if (item != null) {
            item.setTitle(t(key));
        }
    }

    private void load(Context context, String fileName) {
        try (InputStream input = context.getAssets().open(fileName);
             InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            Properties loaded = new Properties();
            loaded.load(reader);
            strings.putAll(loaded);
        } catch (IOException e) {
            Log.e(TAG, "Failed to load language file: " + fileName, e);
        }
    }
}
