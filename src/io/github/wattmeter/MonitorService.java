package io.github.wattmeter;

import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

/**
 * Foreground service that keeps the notification up to date while the app
 * is not visible. Data comes from battery broadcasts; the engine turns it
 * into calibrated watts.
 */
public class MonitorService extends Service {

    static final String ACTION_STOP = "io.github.wattmeter.action.STOP";
    static volatile boolean alive;
    static volatile String engineState = "service not running";

    private static final long NOTIFY_MIN_INTERVAL_MS = 3000;
    private static final long TICK_MS = 5000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private PowerEngine engine;
    private Snapshot last;
    private final SessionLog session = new SessionLog();
    private boolean lastPlugged;
    private volatile RootReader.Vendor vendor;
    private long lastNotifyAt;
    private boolean running;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            onBattery(intent);
        }
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            CalibrationStore.save(engine, MonitorService.this);
            Retention.maybeClean(MonitorService.this);
            updateNotification(true);
            handler.postDelayed(this, TICK_MS);
        }
    };

    private final Runnable vendorTick = new Runnable() {
        @Override
        public void run() {
            if (!running || !Prefs.rootEnabled(MonitorService.this)) return;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final RootReader.Vendor v = RootReader.read();
                    if (v.ok && v.qmax1 > 0 && v.qmax2 > 0) {
                        CellsStore.save(MonitorService.this, v.qmax1, v.qmax2,
                                v.displayCell1Mv(), v.displayCell2Mv(),
                                System.currentTimeMillis() - Math.max(0, v.ageSec) * 1000);
                    }
                    CellsHistory.record(MonitorService.this, v);
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            vendor = v;
                            updateNotification(true);
                        }
                    });
                    handler.postDelayed(vendorTick, 60_000);
                }
            }, "vendor-reader").start();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        engine = new PowerEngine();
        CalibrationStore.seed(engine, this);
        Notify.ensureChannel(this);
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        running = true;
        alive = true;
        if (Prefs.rootEnabled(this)) handler.post(vendorTick);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            Prefs.setWantRunning(this, false);
            stopSelf();
            return START_NOT_STICKY;
        }
        Prefs.setWantRunning(this, true);
        Prefs.setLastServiceStart(this, System.currentTimeMillis());
        WatchdogJob.ensure(this);

        Intent sticky = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (sticky != null) onBattery(sticky);

        if (last != null) {
            startForeground(Notify.ID, Notify.build(this, engine, last, vendor));
        } else {
            startForeground(Notify.ID, placeholder());
        }
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, TICK_MS);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        alive = false;
        // The background charger broadcast is not deliverable on Android 8+;
        // leave a charging-constrained job for the next plug event.
        ChargingJob.ensure(this);
        engineState = "service stopped";
        CalibrationStore.save(engine, this);
        session.stop();
        handler.removeCallbacksAndMessages(null);
        try {
            unregisterReceiver(batteryReceiver);
        } catch (Throwable ignored) {
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void onBattery(Intent intent) {
        long now = System.currentTimeMillis();
        long elapsed = SystemClock.elapsedRealtime();
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        int volt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
        int temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);

        BatteryManager bm = getSystemService(BatteryManager.class);
        int current = prop(bm, BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        int charge = prop(bm, BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);

        Snapshot s = new Snapshot(now, elapsed, volt, current, charge,
                scale > 0 ? Math.round(level * 100f / scale) : level,
                temp, status == BatteryManager.BATTERY_STATUS_CHARGING, plugged != 0);
        if (!s.valid()) return;

        engine.add(s);
        engineState = engine.diagnostics(s);
        last = s;

        if (s.plugged && !lastPlugged) {
            session.stop();
            session.start(this);
            LiveDischarge.clear();
        }
        boolean record = s.plugged || Prefs.logDischarge(this);
        if (!session.isOpen() && record) session.start(this);
        if (!s.plugged && !record) session.stop();
        if (engine.hasPower() && PowerEngine.plausible(engine.getPowerW())) {
            boolean trusted = engine.isTrusted();
            session.add(s, engine.getPowerW(), trusted);
            if (!s.plugged && trusted) {
                LiveDischarge.add(s.elapsedMs, s.timeMs, s.levelPct,
                        (float) Math.abs(engine.getPowerW()));
            }
        }
        lastPlugged = s.plugged;

        updateNotification(false);
    }

    private void updateNotification(boolean force) {
        if (last == null) return;
        long now = SystemClock.elapsedRealtime();
        if (!force && now - lastNotifyAt < NOTIFY_MIN_INTERVAL_MS) return;
        lastNotifyAt = now;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(Notify.ID, Notify.build(this, engine, last, vendor));
    }

    private android.app.Notification placeholder() {
        return new android.app.Notification.Builder(this, Notify.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_batt)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.waiting))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private static int prop(BatteryManager bm, int id) {
        if (bm == null) return Integer.MIN_VALUE;
        try {
            return bm.getIntProperty(id);
        } catch (Throwable t) {
            return Integer.MIN_VALUE;
        }
    }
}
