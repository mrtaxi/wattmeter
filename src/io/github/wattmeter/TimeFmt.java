package io.github.wattmeter;

import android.content.Context;

import java.text.DateFormat;
import java.util.Date;

/**
 * Clock times follow the system 12/24-hour preference. CSV timestamps stay
 * fixed-format (ISO plus epoch milliseconds) and are never parsed back from
 * the displayed text, so an AM/PM locale cannot break the data.
 */
final class TimeFmt {

    private TimeFmt() {
    }

    static DateFormat time(Context c) {
        return android.text.format.DateFormat.getTimeFormat(c);
    }

    static String time(Context c, long ms) {
        return time(c).format(new Date(ms));
    }
}
