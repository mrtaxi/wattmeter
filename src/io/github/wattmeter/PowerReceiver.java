package io.github.wattmeter;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Starts the monitor when the charger is connected, if the user allowed it.
 *
 * With root the start goes through a root shell and is silent; without root it
 * tries a direct foreground-service start and falls back to a notification
 * prompt when the system refuses a background start.
 */
public class PowerReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_POWER_CONNECTED.equals(intent.getAction())) return;
        if (!Prefs.powerStart(context)) return;
        if (MonitorService.alive) return;

        final Context app = context.getApplicationContext();
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    try {
                        app.startForegroundService(new Intent(app, MonitorService.class));
                    } catch (Throwable t) {
                        if (RootReader.canRoot()) {
                            RootReader.startService(app);
                        } else {
                            Notify.showBootPrompt(app);
                        }
                    }
                } finally {
                    pending.finish();
                }
            }
        }, "power-start").start();
    }
}
