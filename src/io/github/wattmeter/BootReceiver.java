package io.github.wattmeter;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Restores the monitor after a reboot if it was running before.
 *
 * With root the service is started through a root shell, so no confirmation is
 * needed. Without root the receiver posts a notification with a "start" action,
 * which is a user-initiated foreground-service start and therefore always
 * allowed.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        if (!Prefs.wantRunning(context)) return;

        final Context app = context.getApplicationContext();
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (RootReader.canRoot()) {
                        RootReader.startService(app);
                    } else {
                        Notify.showBootPrompt(app);
                    }
                } finally {
                    pending.finish();
                }
            }
        }, "boot-start").start();
    }
}
