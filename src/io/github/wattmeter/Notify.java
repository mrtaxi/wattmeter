package io.github.wattmeter;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/** Renders the current state into the ongoing notification. */
final class Notify {

    static final String CHANNEL_ID = "monitor";
    static final String EVENTS_CHANNEL = "events";
    static final int ID = 1;

    private Notify() {
    }

    static void ensureChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, c.getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW);
        ch.setDescription(c.getString(R.string.channel_desc));
        ch.setShowBadge(false);
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    static Notification build(Context c, PowerEngine engine, Snapshot s,
                              RootReader.Vendor vendor) {
        double p = engine.getPowerW();
        String power = !engine.hasPower()
                ? c.getString(R.string.dash)
                : (engine.isCalibrated() ? powerText(c, p) : "≈" + powerText(c, p));
        String title = c.getString(R.string.notif_title, s.levelPct, power);

        double volts = s.voltageMv / 1000.0 * (CellsStore.isPack(c) ? 2.0 : 1.0);
        double amps = engine.hasPower() ? Math.abs(p) / volts : 0;
        double celsius = s.tempTenths / 10.0;
        String text = c.getString(R.string.notif_text, volts, amps, celsius);

        int modeRes = s.charging ? R.string.notif_charging
                : (s.plugged ? R.string.notif_not_charging : R.string.notif_discharging);
        StringBuilder big = new StringBuilder();
        big.append(c.getString(modeRes));
        big.append(" · ").append(c.getString(R.string.value_volts, volts));
        big.append(" · ").append(c.getString(R.string.value_amps, amps));
        big.append('\n').append(c.getString(R.string.value_celsius, celsius));

        if (engine.isCalibrated()) {
            big.append(" · ").append(c.getString(R.string.notif_coeff,
                    engine.getFactor() * 1000.0));
            // A restored factor is valid before a new window has formed, so the
            // window average is only meaningful once the window has data.
            if (engine.getWindowSeconds() > 0) {
                big.append('\n').append(c.getString(R.string.notif_average,
                        engine.getWindowSeconds(), Math.abs(engine.getAveragePowerW())));
            }
        } else {
            big.append(" · ").append(c.getString(R.string.notif_calibrating,
                    engine.getWindowSeconds()));
        }

        if (s.charging && p > 1.0) {
            big.append('\n').append(c.getString(R.string.notif_port, p / 0.98));
        }

        if (vendor != null && vendor.ok) {
            big.append('\n').append(c.getString(R.string.notif_soh,
                    vendor.soh, vendor.fcc, vendor.design, vendor.cycles));
            String protocol = ChargeProtocol.text(c, vendor);
            if (protocol != null) {
                big.append('\n').append(protocol);
            }
        }

        Intent open = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(c, 0, open, piFlags());

        Intent stop = new Intent(c, MonitorService.class).setAction(MonitorService.ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(c, 1, stop, piFlags());

        return new Notification.Builder(c, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_batt)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(big.toString()))
                .setProgress(100, s.levelPct, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(content)
                .addAction(new Notification.Action.Builder(
                        null, c.getString(R.string.stop), stopPi).build())
                .build();
    }

    static String powerText(Context c, double p) {
        if (Math.abs(p) < 0.05) return c.getString(R.string.unit_watt_zero);
        return c.getString(R.string.unit_watt, p);
    }

    /** Boot without root: ask the user to restore the monitor. */
    static void showBootPrompt(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(EVENTS_CHANNEL,
                c.getString(R.string.channel_events), NotificationManager.IMPORTANCE_DEFAULT);
        ch.setSound(null, null);
        ch.enableVibration(false);
        nm.createNotificationChannel(ch);

        Intent start = new Intent(c, MonitorService.class);
        PendingIntent pi = PendingIntent.getService(c, 2, start, piFlags());

        Notification n = new Notification.Builder(c, EVENTS_CHANNEL)
                .setSmallIcon(R.drawable.ic_batt)
                .setContentTitle(c.getString(R.string.boot_prompt_title))
                .setContentText(c.getString(R.string.boot_prompt_text))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .addAction(new Notification.Action.Builder(
                        null, c.getString(R.string.boot_prompt_action), pi).build())
                .build();
        nm.notify(2, n);
    }

    private static int piFlags() {
        return PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
    }
}
