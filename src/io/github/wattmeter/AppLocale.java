package io.github.wattmeter;

import android.content.Context;
import android.content.res.Configuration;
import android.os.LocaleList;

import java.util.Locale;

/**
 * Locale of the app's own resources. With Android 13 per-app languages this
 * can differ from the system locale, so number and date formatting must use
 * the configuration locale rather than Locale.getDefault().
 */
final class AppLocale {

    private AppLocale() {
    }

    static Locale get(Context c) {
        Configuration cfg = c.getResources().getConfiguration();
        LocaleList list = cfg.getLocales();
        if (list != null && !list.isEmpty()) return list.get(0);
        return Locale.getDefault();
    }
}
