package io.github.wattmeter;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Main screen: live power, charts and settings on three tabs. */
public class MainActivity extends Activity {

    private static final int REQ_NOTIFICATIONS = 100;
    private static final int TAB_NOW = 0;
    private static final int TAB_CHARTS = 1;
    private static final int TAB_HISTORY = 2;
    private static final int TAB_SETTINGS = 3;

    private final PowerEngine engine = new PowerEngine();
    private Snapshot last;
    private final SharedPreferences.OnSharedPreferenceChangeListener calibrationListener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
                    if (!CalibrationStore.isFactorKey(key)) return;
                    CalibrationStore.seed(engine, MainActivity.this);
                    render();
                }
            };

    // now
    private TextView powerView;
    private TextView detailView;
    private TextView stateView;
    private Button startButton;
    private Button stopButton;

    // charts
    private SparkView sparkCharge;
    private SparkView sparkDischarge;
    private LinearLayout emptyCharge;
    private LinearLayout emptyDischarge;
    private TextView rangeCharge;
    private TextView rangeDischarge;
    private TextView emptyChargeTitle;
    private TextView emptyChargeSub;
    private TextView emptyDischargeTitle;
    private TextView emptyDischargeSub;
    private TextView statusCharge;
    private TextView statusDischarge;
    private LinearLayout healthCard;
    private LinearLayout cellsCard;
    private TextView healthView;
    private TextView cellsView;
    private RibbonView ribbon;
    private long lastTimelineBuild;
    private Button shareButton;

    // settings
    private Button rootButton;
    private CheckBox fixedBox;
    private Button retentionButton;
    private TextView retentionStats;
    private Button clearButton;
    private CheckBox watchdogBox;
    private CheckBox powerStartBox;
    private TextView diagView;
    private Button autostartButton;
    private TextView hintView;
    private Button allowButton;
    private volatile RootReader.Vendor vendor;
    private int vendorRequest;
    private final SimpleDateFormat dayFormat =
            new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
    private long lastSessionLoad;
    private RunLoader.Result chargeResult = RunLoader.Result.empty(true);
    private RunLoader.Result dischargeResult = RunLoader.Result.empty(false);
    private long runsAt;
    private boolean runsLoading;

    // tabs
    private View[] tabViews;
    private TextView[] tabButtons;

    private HistoryTable historyTable;
    private TextView historyEmpty;
    private TextView historyHint;
    private Button historyShareButton;
    private boolean historyBusy;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {        @Override
        public void onReceive(Context context, Intent intent) {
            onBattery(intent);
        }
    };

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable refreshTick = new Runnable() {
        @Override
        public void run() {
            refreshState();
            ui.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Notify.ensureChannel(this);
        WatchdogJob.ensure(this);
        new Thread(new Runnable() {
            @Override
            public void run() {
                Diagnostics.cleanup(getApplicationContext());
                HistoryCsvExport.cleanup(getApplicationContext());
            }
        }, "export-cleanup").start();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        tabViews = new View[]{
                scroll(buildNowTab()),
                scroll(buildChartsTab()),
                scroll(buildHistoryTab()),
                scroll(buildSettingsTab())
        };
        for (View v : tabViews) content.addView(v);

        root.addView(content);
        root.addView(buildTabBar());

        setContentView(root);
        showTab(TAB_NOW);

        maybeAskNotifications();
    }

    // ------------------------------------------------------------------ tabs

    private View buildTabBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(0, dp(4), 0, dp(4));

        int[] labels = {R.string.tab_now, R.string.tab_charts,
                R.string.tab_history, R.string.tab_settings};
        tabButtons = new TextView[labels.length];

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView b = new TextView(this);
            b.setText(labels[i]);
            b.setTextSize(13f);
            b.setSingleLine(true);
            b.setMaxLines(1);
            b.setEllipsize(TextUtils.TruncateAt.END);
            b.setAutoSizeTextTypeUniformWithConfiguration(
                    8, 13, 1, TypedValue.COMPLEX_UNIT_SP);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, dp(12), 0, dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showTab(index);
                }
            });
            bar.addView(b);
            tabButtons[i] = b;
        }
        return bar;
    }

    private void showTab(int index) {
        for (int i = 0; i < tabViews.length; i++) {
            tabViews[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            boolean active = i == index;
            tabButtons[i].setTextColor(active ? 0xFF7AB8FF : 0xFF9A9A9E);
            tabButtons[i].setTypeface(Typeface.DEFAULT, active
                    ? Typeface.BOLD : Typeface.NORMAL);
            tabButtons[i].setBackgroundResource(active ? R.drawable.pill_bg : 0);
        }
        if (index == TAB_CHARTS) loadSessions();
        if (index == TAB_HISTORY) renderHistory();
        if (index == TAB_SETTINGS) {
            refreshBatteryExemption();
            refreshRetention();
        }
    }

    private ScrollView scroll(View content) {
        ScrollView s = new ScrollView(this);
        s.addView(content);
        s.setVisibility(View.GONE);
        return s;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(20), dp(20), dp(24));
        return l;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundResource(R.drawable.card_bg);
        int p = dp(18);
        l.setPadding(p, p, p, p);
        return l;
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(16);
        return lp;
    }

    // ------------------------------------------------------------------- now

    private View buildNowTab() {
        LinearLayout root = column();

        LinearLayout card = card();
        powerView = new TextView(this);
        powerView.setText(R.string.dash);
        powerView.setTextSize(56f);
        powerView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        powerView.setPadding(0, dp(4), 0, dp(10));
        card.addView(powerView);

        detailView = new TextView(this);
        detailView.setTypeface(Typeface.MONOSPACE);
        detailView.setTextSize(13f);
        detailView.setText(R.string.waiting);
        card.addView(detailView);

        root.addView(card, spaced());

        healthCard = card();
        healthCard.addView(sectionLabel(R.string.section_health));
        healthView = monoText();
        healthCard.addView(healthView);
        healthCard.setVisibility(View.GONE);
        root.addView(healthCard, spaced());

        cellsCard = card();
        cellsCard.addView(sectionLabel(R.string.section_cells));
        cellsView = monoText();
        cellsCard.addView(cellsView);
        cellsCard.setVisibility(View.GONE);
        root.addView(cellsCard, spaced());

        stateView = new TextView(this);
        stateView.setTextSize(13f);
        stateView.setPadding(dp(4), dp(4), 0, dp(12));
        root.addView(stateView);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        startButton = new Button(this);
        startButton.setText(R.string.start);
        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startMonitor();
            }
        });
        buttons.addView(startButton);

        stopButton = new Button(this);
        stopButton.setText(R.string.stop);
        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // ACTION_STOP also clears wantRunning, otherwise the watchdog
                // would bring the service back within 15 minutes.
                startService(new Intent(MainActivity.this, MonitorService.class)
                        .setAction(MonitorService.ACTION_STOP));
                stateView.setText(R.string.monitor_off);
                startButton.setEnabled(true);
                stopButton.setEnabled(false);
                ui.postDelayed(refreshTick, 300);
            }
        });
        buttons.addView(stopButton);

        root.addView(buttons);
        return root;
    }

    // ---------------------------------------------------------------- charts

    private View buildChartsTab() {
        LinearLayout root = column();

        ribbon = new RibbonView(this, null);
        ribbon.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(24)));
        root.addView(ribbon);

        root.addView(sectionTitle(R.string.chart_charge));
        statusCharge = statusView();
        root.addView(statusCharge);
        root.addView(chartCard(true), spaced());

        root.addView(sectionTitle(R.string.chart_discharge));
        statusDischarge = statusView();
        root.addView(statusDischarge);
        root.addView(chartCard(false), spaced());

        shareButton = new Button(this);
        shareButton.setText(R.string.share_csv);
        shareButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareSession();
            }
        });
        LinearLayout.LayoutParams shareParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        shareParams.topMargin = dp(8);
        root.addView(shareButton, shareParams);

        return root;
    }

    private TextView sectionLabel(int res) {
        TextView t = new TextView(this);
        t.setText(res);
        t.setTextSize(10.5f);
        t.setAllCaps(true);
        t.setTextColor(0xFF8A8F98);
        t.setPadding(0, 0, 0, dp(6));
        return t;
    }

    private TextView monoText() {
        TextView t = new TextView(this);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextSize(13f);
        return t;
    }

    private TextView statusView() {
        TextView t = new TextView(this);
        t.setTextSize(11f);
        t.setPadding(dp(4), 0, 0, dp(6));
        return t;
    }

    private TextView sectionTitle(int res) {
        TextView t = new TextView(this);
        t.setText(res);
        t.setTextSize(15f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(4), dp(4), 0, dp(8));
        return t;
    }

    private View chartCard(boolean charge) {
        LinearLayout card = card();

        FrameLayout frame = new FrameLayout(this);
        frame.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(170)));

        SparkView spark = new SparkView(this, null);
        spark.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        frame.addView(spark);

        LinearLayout empty = emptyState(charge);
        empty.setVisibility(View.GONE);
        frame.addView(empty, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        card.addView(frame);

        TextView range = rangeView();
        card.addView(range);

        if (charge) {
            sparkCharge = spark;
            emptyCharge = empty;
            rangeCharge = range;
        } else {
            sparkDischarge = spark;
            emptyDischarge = empty;
            rangeDischarge = range;
        }
        return card;
    }

    private LinearLayout emptyState(boolean charge) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_batt);
        icon.setColorFilter(0x55FFFFFF);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(28), dp(28));
        ip.gravity = Gravity.CENTER;
        ip.bottomMargin = dp(8);
        l.addView(icon, ip);

        TextView title = new TextView(this);
        title.setText(R.string.no_data_yet);
        title.setTextSize(14f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        l.addView(title);

        TextView sub = new TextView(this);
        sub.setText(charge ? R.string.empty_charge_sub : R.string.empty_discharge_sub);
        sub.setTextSize(12f);
        sub.setTextColor(0xFF9A9A9E);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(dp(16), dp(4), dp(16), 0);
        l.addView(sub);

        if (charge) {
            emptyChargeTitle = title;
            emptyChargeSub = sub;
        } else {
            emptyDischargeTitle = title;
            emptyDischargeSub = sub;
        }

        return l;
    }

    private TextView rangeView() {
        TextView t = new TextView(this);
        t.setTextSize(11f);
        t.setTextColor(0xFF9A9A9E);
        t.setPadding(dp(2), dp(4), 0, dp(2));
        return t;
    }

    // -------------------------------------------------------------- settings

    private View buildHistoryTab() {
        LinearLayout root = column();

        historyHint = new TextView(this);
        historyHint.setTextSize(12f);
        historyHint.setTextColor(0xFF9A9A9E);
        historyHint.setText(R.string.history_hint);
        historyHint.setPadding(0, 0, 0, dp(10));
        root.addView(historyHint);

        historyEmpty = new TextView(this);
        historyEmpty.setTextSize(13f);
        historyEmpty.setText(R.string.history_empty);
        historyEmpty.setPadding(0, dp(4), 0, 0);
        root.addView(historyEmpty);

        historyTable = new HistoryTable(this, null);
        historyTable.setVisibility(View.GONE);
        root.addView(historyTable);

        historyShareButton = new Button(this);
        historyShareButton.setText(R.string.history_share_csv);
        historyShareButton.setEnabled(false);
        historyShareButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareHistoryCsv();
            }
        });
        LinearLayout.LayoutParams shareParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        shareParams.topMargin = dp(12);
        root.addView(historyShareButton, shareParams);
        return root;
    }

    private void renderHistory() {
        if (historyTable == null) return;
        List<CellsHistoryFile.Row> rows = CellsHistory.load(this, 100);
        boolean empty = rows.isEmpty();
        boolean root = Prefs.rootEnabled(this);
        historyHint.setVisibility(root ? View.VISIBLE : View.GONE);
        historyEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        historyTable.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (historyShareButton != null) {
            historyShareButton.setEnabled(!empty && !historyBusy);
        }
        if (empty) {
            historyEmpty.setText(root ? R.string.history_waiting_root
                    : R.string.history_no_root);
            return;
        }
        historyTable.setData(rows, new String[]{
                getString(R.string.hist_date),
                getString(R.string.hist_q1),
                getString(R.string.hist_q2),
                getString(R.string.hist_sum),
                getString(R.string.hist_fcc),
                getString(R.string.hist_soh),
                getString(R.string.hist_cycles)
        });
    }

    private void shareHistoryCsv() {
        if (historyBusy) return;
        historyBusy = true;
        if (historyShareButton != null) historyShareButton.setEnabled(false);
        Toast.makeText(this, R.string.history_export_collecting, Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<CellsHistoryFile.Row> rows = CellsHistory.loadAll(MainActivity.this);
                if (rows.isEmpty()) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            historyBusy = false;
                            Toast.makeText(MainActivity.this,
                                    R.string.history_empty, Toast.LENGTH_SHORT).show();
                            renderHistory();
                        }
                    });
                    return;
                }
                final File f = HistoryCsvExport.write(MainActivity.this, rows);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        historyBusy = false;
                        if (f == null) {
                            Toast.makeText(MainActivity.this,
                                    R.string.history_export_failed, Toast.LENGTH_LONG).show();
                            renderHistory();
                            return;
                        }
                        try {
                            Intent send = new Intent(Intent.ACTION_SEND)
                                    .setType("text/csv")
                                    .putExtra(Intent.EXTRA_STREAM, HistoryCsvProvider.uriFor(f))
                                    .putExtra(Intent.EXTRA_SUBJECT,
                                            getString(R.string.history_csv_subject))
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(Intent.createChooser(send,
                                    getString(R.string.history_share_csv)));
                        } catch (Throwable t) {
                            Toast.makeText(MainActivity.this,
                                    R.string.history_export_failed, Toast.LENGTH_LONG).show();
                        }
                        renderHistory();
                    }
                });
            }
        }, "history-export").start();
    }

    private View buildSettingsTab() {
        LinearLayout root = column();
        LinearLayout card = card();

        rootButton = new Button(this);
        rootButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Prefs.rootEnabled(MainActivity.this)) {
                    vendorRequest++;
                    Prefs.setRootEnabled(MainActivity.this, false);
                    vendor = null;
                    updateRootButton();
                    render();
                    return;
                }

                rootButton.setEnabled(false);
                rootButton.setText(R.string.root_checking);
                Toast.makeText(MainActivity.this, R.string.root_confirm_hint,
                        Toast.LENGTH_LONG).show();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        final boolean ok = RootReader.canRootInteractive();
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (isFinishing() || rootButton == null) return;
                                rootButton.setEnabled(true);
                                if (ok) {
                                    Prefs.setRootEnabled(MainActivity.this, true);
                                    updateRootButton();
                                    readVendor();
                                } else {
                                    Prefs.setRootEnabled(MainActivity.this, false);
                                    vendor = null;
                                    updateRootButton();
                                    render();
                                    showRootMissingDialog();
                                }
                            }
                        });
                    }
                }, "root-check").start();
            }
        });
        updateRootButton();
        card.addView(rootButton);

        TextView rootHint = new TextView(this);
        rootHint.setTextSize(12f);
        rootHint.setTextColor(0xFF9A9A9E);
        rootHint.setPadding(dp(4), dp(2), 0, dp(14));
        rootHint.setText(R.string.root_hint);
        card.addView(rootHint);

        fixedBox = new CheckBox(this);
        fixedBox.setText(R.string.fixed_scale);
        fixedBox.setChecked(Prefs.fixedScale(this));
        fixedBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Prefs.setFixedScale(MainActivity.this, isChecked);
                loadSessions();
            }
        });
        card.addView(fixedBox);

        retentionButton = new Button(this);
        retentionButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRetentionDialog();
            }
        });
        card.addView(retentionButton);

        retentionStats = new TextView(this);
        retentionStats.setTextSize(12f);
        retentionStats.setTextColor(0xFF9A9A9E);
        retentionStats.setPadding(dp(4), dp(2), 0, dp(6));
        card.addView(retentionStats);

        clearButton = new Button(this);
        clearButton.setText(R.string.clear_now);
        clearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClear();
            }
        });
        card.addView(clearButton);

        watchdogBox = new CheckBox(this);
        watchdogBox.setText(R.string.watchdog_toggle);
        watchdogBox.setChecked(Prefs.watchdog(this));
        watchdogBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Prefs.setWatchdog(MainActivity.this, isChecked);
                WatchdogJob.ensure(MainActivity.this);
                updateDiagnostics();
            }
        });
        card.addView(watchdogBox);

        powerStartBox = new CheckBox(this);
        powerStartBox.setText(R.string.power_start_toggle);
        powerStartBox.setChecked(Prefs.powerStart(this));
        powerStartBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Prefs.setPowerStart(MainActivity.this, isChecked);
                if (isChecked) {
                    ChargingJob.ensure(MainActivity.this);
                } else {
                    ChargingJob.cancel(MainActivity.this);
                }
            }
        });
        card.addView(powerStartBox);

        diagView = new TextView(this);
        diagView.setTypeface(Typeface.MONOSPACE);
        diagView.setTextSize(11f);
        diagView.setTextColor(0xFF9A9A9E);
        diagView.setPadding(0, dp(8), 0, dp(10));
        card.addView(diagView);

        Button diagnosticsButton = new Button(this);
        diagnosticsButton.setText(R.string.export_diagnostics);
        diagnosticsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportDiagnostics();
            }
        });
        card.addView(diagnosticsButton);

        TextView diagnosticsHint = new TextView(this);
        diagnosticsHint.setTextSize(11f);
        diagnosticsHint.setTextColor(0xFF6E6E72);
        diagnosticsHint.setPadding(dp(4), dp(2), 0, dp(10));
        diagnosticsHint.setText(R.string.diagnostics_hint);
        card.addView(diagnosticsHint);

        autostartButton = new Button(this);
        autostartButton.setText(R.string.autostart_button);
        autostartButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAutostart();
            }
        });
        card.addView(autostartButton);

        hintView = new TextView(this);
        hintView.setTextSize(12f);
        hintView.setTextColor(0xFF9A9A9E);
        hintView.setPadding(0, dp(18), 0, dp(8));
        card.addView(hintView);

        allowButton = new Button(this);
        allowButton.setText(R.string.allow_background);
        allowButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestBatteryExemption();
            }
        });
        card.addView(allowButton);

        root.addView(card, spaced());

        TextView version = new TextView(this);
        version.setTextSize(11f);
        version.setTextColor(0xFF6E6E72);
        version.setPadding(dp(4), 0, 0, 0);
        version.setText(getString(R.string.version_line, appVersionName())
                + "\n" + getString(R.string.copyright));
        root.addView(version);

        TextView repo = new TextView(this);
        repo.setText(R.string.repo_link);
        repo.setTextSize(11f);
        repo.setTextColor(0xFF7AB8FF);
        repo.getPaint().setFlags(android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        repo.setPadding(dp(4), dp(2), 0, 0);
        repo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse(getString(R.string.repo_url))));
                } catch (Throwable ignored) {
                }
            }
        });
        root.addView(repo);

        return root;
    }

    // ------------------------------------------------------------- lifecycle

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(receiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        CalibrationStore.register(this, calibrationListener);
        CalibrationStore.seed(engine, this);
        refreshState();
        ui.removeCallbacks(refreshTick);
        ui.postDelayed(refreshTick, 1000);
        if (Prefs.rootEnabled(this) && vendor == null) readVendor();
        loadSessions();
        Retention.maybeClean(this);
        if (Prefs.powerStart(this) && !MonitorService.alive) ChargingJob.ensure(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        CalibrationStore.unregister(this, calibrationListener);
        CalibrationStore.save(engine, this);
        unregisterReceiver(receiver);
        ui.removeCallbacks(refreshTick);
    }

    private void startMonitor() {
        Intent i = new Intent(this, MonitorService.class);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(i);
        } else {
            startService(i);
        }
        stateView.setText(R.string.starting);
        startButton.setEnabled(false);
        stopButton.setEnabled(true);
        ui.postDelayed(refreshTick, 300);
    }

    private void onBattery(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        int volt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
        int temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);

        BatteryManager bm = getSystemService(BatteryManager.class);
        int current = prop(bm, BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        int charge = prop(bm, BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);

        Snapshot s = new Snapshot(System.currentTimeMillis(),
                SystemClock.elapsedRealtime(), volt, current, charge,
                scale > 0 ? Math.round(level * 100f / scale) : level,
                temp, status == BatteryManager.BATTERY_STATUS_CHARGING, plugged != 0);
        if (!s.valid()) return;

        engine.add(s);
        last = s;
        render();

        long now = System.currentTimeMillis();
        if (now - lastSessionLoad > 5000) loadSessions();
    }

    private void render() {
        if (last == null) return;
        double p = engine.getPowerW();
        if (!engine.hasPower()) {
            powerView.setText(R.string.dash);
        } else if (engine.isCalibrated()) {
            powerView.setText(Notify.powerText(this, p));
        } else {
            powerView.setText("≈" + Notify.powerText(this, p));
        }

        double cellVolts = last.voltageMv / 1000.0;
        double scale = CellsStore.isPack(this) ? 2.0 : 1.0;
        double volts = cellVolts * scale;
        double amps = engine.hasPower() ? Math.abs(p) / volts : 0;

        StringBuilder sb = new StringBuilder();
        row(sb, R.string.label_charge, getString(R.string.value_percent, last.levelPct));
        row(sb, R.string.label_voltage, scale > 1
                ? getString(R.string.value_volts_pair, cellVolts, volts)
                : getString(R.string.value_volts, volts));
        row(sb, R.string.label_current, getString(R.string.value_amps, amps));
        // Without root the public charge counter can be scaled differently
        // (OnePlus 7 reports ~1016 mAh at 80 %), so only bcc's battery_rm is
        // trusted for the remaining-charge row.
        int rmMah = (vendor != null && vendor.rmMah > 0) ? vendor.rmMah : -1;
        if (rmMah > 0 && last.voltageMv > 0) {
            double wh = rmMah * (last.voltageMv / 1000.0) / 1000.0;
            row(sb, R.string.label_remaining,
                    getString(R.string.value_remaining, rmMah, wh));
        }
        row(sb, R.string.label_temp, getString(R.string.value_celsius, last.tempTenths / 10.0));

        if (engine.isCalibrated()) {
            String coeff = getString(R.string.value_coeff, engine.getFactor() * 1000.0);
            // A restored factor is valid before a new window has formed.
            if (engine.getWindowSeconds() > 0) {
                coeff += " · " + getString(R.string.value_seconds, engine.getWindowSeconds());
            }
            row(sb, R.string.label_coeff, coeff);
        } else {
            row(sb, R.string.label_calibration,
                    getString(R.string.value_seconds, engine.getWindowSeconds()));
        }

        if (last.charging && p > 1.0) {
            row(sb, R.string.label_port, getString(R.string.value_port, p / 0.98));
        }

        if (vendor != null && vendor.ok) {
            String protocol = ChargeProtocol.text(this, vendor);
            if (protocol != null) {
                sb.append(protocol).append('\n');
            }
        } else if (Prefs.rootEnabled(this)) {
            row(sb, R.string.label_root, vendor == null
                    ? getString(R.string.root_reading)
                    : getString(R.string.root_no_data));
        }

        detailView.setText(sb.toString().trim());
        renderVendorCards();
    }

    private void renderVendorCards() {
        boolean hasVendor = vendor != null && vendor.ok;
        if (hasVendor) {
            StringBuilder h = new StringBuilder();
            row(h, R.string.label_soh, getString(R.string.value_percent, vendor.soh)
                    + " " + getString(R.string.soh_note));
            if (vendor.fcc > 0 && vendor.design > 0) {
                int pct = Math.round(vendor.fcc * 100f / vendor.design);
                row(h, R.string.label_by_capacity, getString(R.string.value_percent, pct));
                row(h, R.string.label_capacity,
                        getString(R.string.value_capacity, vendor.fcc, vendor.design));
            }
            if (vendor.cycles > 0) {
                row(h, R.string.label_cycles, getString(R.string.value_cycles, vendor.cycles));
            }
            healthView.setText(h.toString().trim());
            healthCard.setVisibility(View.VISIBLE);
        } else {
            healthCard.setVisibility(View.GONE);
        }

        int q1 = -1;
        int q2 = -1;
        int c1 = -1;
        int c2 = -1;
        long sampleMs = 0;
        if (hasVendor && vendor.qmax1 > 0 && vendor.qmax2 > 0) {
            q1 = vendor.qmax1;
            q2 = vendor.qmax2;
            c1 = vendor.displayCell1Mv();
            c2 = vendor.displayCell2Mv();
            // An unknown age must not look like a fresh sample.
            sampleMs = vendor.ageSec >= 0
                    ? System.currentTimeMillis() - vendor.ageSec * 1000 : 0;
        } else {
            CellsStore.Data saved = CellsStore.load(this);
            if (saved != null) {
                q1 = saved.qmax1;
                q2 = saved.qmax2;
                c1 = saved.cell1Mv;
                c2 = saved.cell2Mv;
                sampleMs = saved.sampleMs;
            }
        }
        if (q1 <= 0 || q2 <= 0) {
            cellsCard.setVisibility(View.GONE);
            return;
        }

        StringBuilder c = new StringBuilder();
        row(c, R.string.label_qmax, getString(R.string.value_capacity, q1, q2));
        if (hasVendor && vendor.design > 0) {
            row(c, R.string.label_sum,
                    getString(R.string.value_sum, q1 + q2, vendor.design));
        } else {
            row(c, R.string.label_sum, getString(R.string.value_mah, q1 + q2));
        }
        String body = c.toString().trim();
        String warn = null;
        if (c1 > 0 && c2 > 0) {
            row(c, R.string.label_voltage, getString(R.string.value_cells_volts,
                    c1 / 1000.0, c2 / 1000.0));
            row(c, R.string.label_spread,
                    getString(R.string.value_mv, Math.abs(c1 - c2)));
            row(c, R.string.label_pack, getString(R.string.value_volts, (c1 + c2) / 1000.0));
            body = c.toString().trim();
            if (sampleMs > 0) {
                long ageSec = Math.max(60, (System.currentTimeMillis() - sampleMs) / 1000);
                warn = getString(R.string.cells_age_warn,
                        durationText(ageSec / 60.0));
            }
        }
        if (warn == null) {
            cellsView.setText(body);
        } else {
            String full = body + "\n" + warn;
            android.text.SpannableString span = new android.text.SpannableString(full);
            span.setSpan(new android.text.style.ForegroundColorSpan(0xFFFFB86B),
                    body.length() + 1, full.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            cellsView.setText(span);
        }
        cellsCard.setVisibility(View.VISIBLE);
    }

    private void row(StringBuilder sb, int labelRes, String value) {
        NowRows.append(sb, getString(labelRes), value, stackedRows());
    }

    private boolean stackedRows() {
        return getResources().getConfiguration().fontScale >= 1.2f;
    }

    // ---------------------------------------------------------------- charts

    private void refreshRuns() {
        long now = System.currentTimeMillis();
        if (runsLoading || now - runsAt < 60_000L) return;
        runsLoading = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final long at = System.currentTimeMillis();
                final RunLoader.Result charge = RunLoader.load(MainActivity.this, at, true);
                final RunLoader.Result discharge = RunLoader.load(MainActivity.this, at, false);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        chargeResult = charge;
                        dischargeResult = discharge;
                        runsAt = System.currentTimeMillis();
                        runsLoading = false;
                        loadSessions();
                    }
                });
            }
        }, "runs").start();
    }

    private void loadSessions() {
        lastSessionLoad = System.currentTimeMillis();
        refreshRuns();
        float ceiling = Prefs.fixedScale(this) ? 100f : 0f;
        File f = SessionStore.latest(this);

        List<SessionStore.Point> charging = chargeResult.points;
        boolean chargeEmpty = charging.isEmpty();
        int chargeSpan = spanOf(charging);
        boolean chargePlaceholder = chargeEmpty || chargeSpan < 2;
        if (chargeEmpty) {
            emptyChargeTitle.setText(R.string.no_data_yet);
            emptyChargeSub.setText(R.string.empty_charge_sub);
        } else {
            emptyChargeTitle.setText(R.string.low_data_title);
            emptyChargeSub.setText(R.string.low_charge_sub);
        }
        sparkCharge.setVisibility(chargePlaceholder ? View.GONE : View.VISIBLE);
        emptyCharge.setVisibility(chargePlaceholder ? View.VISIBLE : View.GONE);
        sparkCharge.setPoints(charging, ceiling);
        rangeCharge.setText(rangeLabel(charging));
        updateStatus(statusCharge, charging);

        List<SessionStore.Point> live = LiveDischarge.snapshot();
        List<SessionStore.Point> persisted = dischargeResult.points;
        File active = SessionLog.activeFile();
        String activeName = active == null ? null : active.getName();
        long lastLive = Long.MIN_VALUE;
        for (SessionStore.Point p : live) {
            if (p.epochMs > lastLive) lastLive = p.epochMs;
        }
        boolean sameRun = RunBuilder.sameRunFile(
                dischargeResult.plugged, dischargeResult.lastFile, activeName);
        List<SessionStore.Point> discharging;
        if (sameRun
                && RunBuilder.liveExtends(dischargeResult.lastEpochMs, lastLive)) {
            discharging = new ArrayList<>(persisted);
            long base = persisted.isEmpty()
                    ? dischargeResult.lastEpochMs
                    : persisted.get(0).epochMs;
            for (SessionStore.Point p : live) {
                if (p.epochMs > dischargeResult.lastEpochMs) {
                    discharging.add(new SessionStore.Point(
                            (p.epochMs - base) / 60000.0, p.epochMs, p.soc, p.watts));
                }
            }
        } else if (persisted.isEmpty() && !live.isEmpty()) {
            discharging = live;
        } else {
            discharging = persisted;
        }
        boolean dischargeEmpty = discharging.isEmpty();
        int dischargeSpan = spanOf(discharging);
        boolean dischargePlaceholder = dischargeEmpty || dischargeSpan < 2;
        if (dischargeEmpty) {
            emptyDischargeTitle.setText(R.string.no_data_yet);
            emptyDischargeSub.setText(R.string.empty_discharge_sub);
        } else {
            emptyDischargeTitle.setText(R.string.low_data_title);
            emptyDischargeSub.setText(R.string.low_discharge_sub);
        }
        sparkDischarge.setVisibility(dischargePlaceholder ? View.GONE : View.VISIBLE);
        emptyDischarge.setVisibility(dischargePlaceholder ? View.VISIBLE : View.GONE);
        sparkDischarge.setPoints(discharging, 0f);
        rangeDischarge.setText(rangeLabel(discharging));
        updateStatus(statusDischarge, discharging);
        refreshTimeline();

        shareButton.setEnabled(f != null);
    }

    private void updateStatus(TextView v, List<SessionStore.Point> points) {
        if (v == null) return;
        if (points.isEmpty()) {
            v.setText("");
            return;
        }
        long start = points.get(0).epochMs;
        long end = points.get(points.size() - 1).epochMs;
        long now = System.currentTimeMillis();
        boolean live = MonitorService.alive && now - end < 5 * 60_000L;
        if (live) {
            double minutes = Math.max(1, (now - start) / 60000.0);
            v.setText(getString(R.string.status_live, durationText(minutes)));
            v.setTextColor(0xFFA3E635);
        } else {
            v.setText(getString(R.string.status_done, whenText(end)));
            v.setTextColor(0xFF8A8F98);
        }
    }

    private String durationText(double minutes) {
        return minutes >= 60
                ? getString(R.string.dur_hour, minutes / 60.0)
                : getString(R.string.dur_min, minutes);
    }

    private String whenText(long epochMs) {
        SimpleDateFormat dm = new SimpleDateFormat("d MMM", AppLocale.get(this));
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(epochMs);
        Calendar today = Calendar.getInstance();
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);

        if (sameDay(then, today)) {
            return getString(R.string.day_today, TimeFmt.time(this, epochMs));
        }
        if (sameDay(then, yesterday)) {
            return getString(R.string.day_yesterday, TimeFmt.time(this, epochMs));
        }
        return getString(R.string.day_earlier,
                dm.format(then.getTime()), TimeFmt.time(this, epochMs));
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private void refreshTimeline() {
        long now = System.currentTimeMillis();
        if (now - lastTimelineBuild < 60_000L) return;
        lastTimelineBuild = now;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<DayTimelineBuilder.Segment> segs =
                        DayTimeline.build(MainActivity.this, System.currentTimeMillis());
                final long at = System.currentTimeMillis();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        ribbon.setData(segs, at);
                    }
                });
            }
        }, "timeline").start();
    }

    private int spanOf(List<SessionStore.Point> points) {
        if (points.isEmpty()) return 0;
        int lo = 100;
        int hi = 0;
        for (SessionStore.Point p : points) {
            if (p.soc < lo) lo = p.soc;
            if (p.soc > hi) hi = p.soc;
        }
        return hi - lo;
    }

    private String rangeLabel(List<SessionStore.Point> points) {
        if (points.isEmpty()) return "";
        int lo = 100;
        int hi = 0;
        for (SessionStore.Point p : points) {
            if (p.soc < lo) lo = p.soc;
            if (p.soc > hi) hi = p.soc;
        }
        if (hi - lo < 2) return getString(R.string.range_label, lo, hi);
        if (hi - lo < 5) return getString(R.string.range_low, lo, hi);
        double minutes = points.get(points.size() - 1).t - points.get(0).t;
        String duration = minutes >= 60
                ? getString(R.string.dur_hour, minutes / 60.0)
                : getString(R.string.dur_min, minutes);
        return getString(R.string.range_duration, lo, hi, duration);
    }

    private void shareSession() {
        File f = SessionStore.latest(this);
        if (f == null) return;
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/csv")
                .putExtra(Intent.EXTRA_STREAM, CsvProvider.uriFor(f))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(send, getString(R.string.share_csv)));
    }

    // --------------------------------------------------------------- helpers

    private void refreshState() {
        boolean on = MonitorService.alive;
        stateView.setText(on ? R.string.monitor_on : R.string.monitor_off);
        startButton.setEnabled(!on);
        stopButton.setEnabled(on);
        refreshBatteryExemption();
        updateDiagnostics();
    }

    private void updateRootButton() {
        if (rootButton == null) return;
        rootButton.setText(Prefs.rootEnabled(this)
                ? R.string.root_on : R.string.root_off);
    }

    private void showRootMissingDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.root_missing_title)
                .setMessage(R.string.root_missing_message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void refreshBatteryExemption() {
        PowerManager pm = getSystemService(PowerManager.class);
        boolean exempt = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        if (exempt) {
            hintView.setText(R.string.exempt_ok);
            allowButton.setVisibility(View.GONE);
        } else {
            hintView.setText(R.string.exempt_needed);
            allowButton.setVisibility(View.VISIBLE);
            allowButton.setEnabled(true);
        }
    }

    private void updateDiagnostics() {
        if (diagView == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.diag_service)).append(": ")
                .append(getString(MonitorService.alive
                        ? R.string.diag_alive : R.string.diag_stopped));
        long start = Prefs.lastServiceStart(this);
        if (start > 0) {
            sb.append('\n').append(getString(R.string.diag_last_start)).append(": ")
                    .append(TimeFmt.time(this, start));
        }
        long wd = Prefs.lastWatchdog(this);
        sb.append('\n').append(getString(R.string.diag_watchdog)).append(": ")
                .append(wd > 0 ? TimeFmt.time(this, wd)
                        : getString(R.string.diag_never));
        diagView.setText(sb.toString());
    }

    private void exportDiagnostics() {
        Toast.makeText(this, R.string.diagnostics_collecting, Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final Diagnostics.Report report = Diagnostics.build(MainActivity.this);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            showDiagnosticsPreview(report);
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this,
                                    R.string.diagnostics_failed, Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }, "diagnostics").start();
    }

    private void showDiagnosticsPreview(final Diagnostics.Report report) {
        final EditText preview = new EditText(this);
        preview.setText(report.text);
        preview.setTypeface(Typeface.MONOSPACE);
        preview.setTextSize(11f);
        preview.setGravity(Gravity.TOP | Gravity.START);
        preview.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        preview.setMinLines(8);
        preview.setMaxLines(16);
        preview.setVerticalScrollBarEnabled(true);
        preview.setHorizontallyScrolling(false);
        preview.setPadding(dp(8), dp(8), dp(8), dp(8));

        final CheckBox raw = new CheckBox(this);
        raw.setText(R.string.diagnostics_include_raw);
        raw.setEnabled(report.rawDmesg != null && !report.rawDmesg.isEmpty());

        final CheckBox confirm = new CheckBox(this);
        confirm.setText(R.string.diagnostics_confirm);
        confirm.setTextSize(12f);

        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(4), dp(16), 0);
        box.addView(preview);
        box.addView(raw);
        box.addView(confirm);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.diagnostics_preview_title)
                .setMessage(R.string.diagnostics_preview_message)
                .setView(box)
                .setPositiveButton(R.string.diagnostics_share, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                if (dialog.getWindow() != null) {
                    dialog.getWindow().setSoftInputMode(
                            WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
                }
                final Button share = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                share.setEnabled(false);
                final boolean[] updating = {false};

                confirm.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        share.setEnabled(checked);
                    }
                });

                raw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean checked) {
                        updating[0] = true;
                        preview.setText(checked
                                ? report.text + "\n[dmesg]\n" + report.rawDmesg + "\n"
                                : report.text);
                        updating[0] = false;
                        confirm.setChecked(false);
                        share.setEnabled(false);
                    }
                });

                preview.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start,
                                                  int count, int after) {
                    }

                    @Override
                    public void onTextChanged(CharSequence s, int start,
                                              int before, int count) {
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                        if (!updating[0]) {
                            confirm.setChecked(false);
                            share.setEnabled(false);
                        }
                    }
                });

                share.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final String text = preview.getText().toString();
                        dialog.dismiss();
                        writeAndShareDiagnostics(text);
                    }
                });
            }
        });
        dialog.show();
    }

    private void writeAndShareDiagnostics(final String text) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final File f = Diagnostics.write(MainActivity.this, text);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (f == null) {
                            Toast.makeText(MainActivity.this,
                                    R.string.diagnostics_failed, Toast.LENGTH_LONG).show();
                            return;
                        }
                        Intent send = new Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_STREAM, DiagnosticsProvider.uriFor(f))
                                .putExtra(Intent.EXTRA_SUBJECT,
                                        getString(R.string.diagnostics_subject))
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(send,
                                getString(R.string.export_diagnostics)));
                    }
                });
            }
        }, "diagnostics-write").start();
    }

    private String appVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    private void openAutostart() {
        // The OPLUS autostart screens are exported but guarded by
        // oplus.permission.OPLUS_COMPONENT_SAFE, which only system callers
        // hold. uid 0 passes, so with root the screen opens for real.
        new Thread(new Runnable() {
            @Override
            public void run() {
                if (RootReader.canRoot() && RootReader.openActivity("com.oplus.battery",
                        "com.oplus.startupapp.view.StartupAppListActivity")) {
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!openAutostartDirect()) showAutostartHint();
                    }
                });
            }
        }, "autostart").start();
    }

    private boolean openAutostartDirect() {
        String[][] targets = {
                {"com.oplus.battery", "com.oplus.startupapp.view.StartupAppListActivity"},
                {"com.oplus.battery", "com.oplus.startupapp.view.OptimizationAutoStartActivity"}
        };
        for (String[] t : targets) {
            try {
                Intent i = new Intent().setComponent(new ComponentName(t[0], t[1]))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                return true;
            } catch (Throwable ignored) {
            }
        }
        try {
            Intent i = new Intent("com.oplus.battery.permission.startup.StartupAppListActivity")
                    .setPackage("com.oplus.battery")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    private void showAutostartHint() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.autostart_button)
                .setMessage(R.string.autostart_hint)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    // ------------------------------------------------------------- retention

    private void refreshRetention() {
        if (retentionButton == null) return;
        retentionButton.setText(getString(R.string.retention_button,
                daysLabel(Prefs.retentionDays(this))));
        if (retentionStats == null) return;
        retentionStats.setText(R.string.retention_counting);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Retention.Stats st = Retention.stats(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (retentionStats == null) return;
                        if (st.files == 0) {
                            retentionStats.setText(R.string.retention_empty);
                        } else {
                            retentionStats.setText(getString(R.string.retention_stats,
                                    formatSize(st.bytes), st.files,
                                    dayFormat.format(new Date(st.oldestMs))));
                        }
                    }
                });
            }
        }, "retention-stats").start();
    }

    private String daysLabel(int days) {
        if (days <= 0) return getString(R.string.retention_unlimited);
        return getResources().getQuantityString(R.plurals.days, days, days);
    }

    private String formatSize(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format(AppLocale.get(this), "%.1f %s",
                    bytes / (1024.0 * 1024.0), getString(R.string.unit_mb));
        }
        if (bytes >= 1024L) {
            return String.format(AppLocale.get(this), "%d %s",
                    bytes / 1024, getString(R.string.unit_kb));
        }
        return String.format(AppLocale.get(this), "%.1f %s",
                bytes / 1024.0, getString(R.string.unit_kb));
    }

    private static boolean isPreset(int days) {
        return days == 30 || days == 60 || days == 90 || days == 180;
    }

    private void showRetentionDialog() {
        final int current = Prefs.retentionDays(this);
        final int[] presets = {30, 60, 90, 180};
        String[] labels = new String[presets.length + 2];
        int checked = -1;
        for (int i = 0; i < presets.length; i++) {
            labels[i] = getResources().getQuantityString(R.plurals.days, presets[i], presets[i]);
            if (current == presets[i]) checked = i;
        }
        labels[presets.length] = getString(R.string.retention_unlimited);
        if (current <= 0) checked = presets.length;
        boolean custom = current > 0 && !isPreset(current);
        labels[presets.length + 1] = custom
                ? getString(R.string.retention_custom_value, daysLabel(current))
                : getString(R.string.retention_custom);
        if (custom) checked = presets.length + 1;

        new AlertDialog.Builder(this)
                .setTitle(R.string.retention_title)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        if (which < presets.length) {
                            applyRetention(presets[which]);
                        } else if (which == presets.length) {
                            applyRetention(0);
                        } else {
                            showCustomDaysDialog();
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showCustomDaysDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        int current = Prefs.retentionDays(this);
        input.setText(String.valueOf(current > 0 ? current : Prefs.DEFAULT_RETENTION_DAYS));
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle(R.string.retention_custom_title)
                .setMessage(R.string.retention_custom_hint)
                .setView(input)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int n;
                        try {
                            n = Integer.parseInt(input.getText().toString().trim());
                        } catch (NumberFormatException e) {
                            return;
                        }
                        if (n < Retention.MIN_DAYS) n = Retention.MIN_DAYS;
                        if (n > Retention.MAX_DAYS) n = Retention.MAX_DAYS;
                        applyRetention(n);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void applyRetention(final int days) {
        Prefs.setRetentionDays(this, days);
        Prefs.setLastCleanup(this, 0);
        refreshRetention();
        if (days <= 0) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final int deleted = Retention.deleteByPolicy(MainActivity.this);
                if (deleted == 0) return;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        reloadAfterCleanup();
                        refreshRetention();
                    }
                });
            }
        }, "retention-apply").start();
    }

    private void confirmClear() {
        final Retention.Stats st = Retention.stats(this);
        boolean active = SessionLog.activeFile() != null;
        String msg = getString(active
                        ? R.string.clear_confirm_active
                        : R.string.clear_confirm_all,
                formatSize(st.bytes));
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_title)
                .setMessage(msg)
                .setPositiveButton(R.string.clear_yes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                final int n = Retention.cleanAllButCurrent(MainActivity.this);
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        Toast.makeText(MainActivity.this,
                                                getString(R.string.clear_done, n),
                                                Toast.LENGTH_SHORT).show();
                                        reloadAfterCleanup();
                                        refreshRetention();
                                    }
                                });
                            }
                        }, "retention-clear").start();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void reloadAfterCleanup() {
        chargeResult = RunLoader.Result.empty(true);
        dischargeResult = RunLoader.Result.empty(false);
        runsAt = 0;
        loadSessions();
    }

    private void readVendor() {
        final int request = ++vendorRequest;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final RootReader.Vendor v = RootReader.read();
                if (!Prefs.rootEnabled(MainActivity.this)) return;
                if (v.ok && v.qmax1 > 0 && v.qmax2 > 0) {
                    CellsStore.save(MainActivity.this, v.qmax1, v.qmax2,
                            v.displayCell1Mv(), v.displayCell2Mv(),
                            v.ageSec >= 0
                                    ? System.currentTimeMillis() - v.ageSec * 1000 : 0);
                }
                CellsHistory.record(MainActivity.this, v);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (request != vendorRequest
                                || !Prefs.rootEnabled(MainActivity.this)) return;
                        vendor = v;
                        render();
                    }
                });
            }
        }, "vendor-reader").start();
    }

    private void requestBatteryExemption() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Throwable ignored) {
            }
        }
    }

    private void maybeAskNotifications() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQ_NOTIFICATIONS);
        }
    }

    private static int prop(BatteryManager bm, int id) {
        if (bm == null) return Integer.MIN_VALUE;
        try {
            return bm.getIntProperty(id);
        } catch (Throwable t) {
            return Integer.MIN_VALUE;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
