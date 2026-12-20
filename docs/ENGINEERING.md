# Wattmeter — engineering log

Public, sanitized engineering log. Local paths, credentials and measurement
dumps are removed; the private working copy keeps the full history.

Copyright (C) 2026 mrtaxi. Licensed under GPL-3.0-only.

# Wattmeter — progress log

On-device Android app that shows real battery power, including charge-pump
sessions where the platform's `CURRENT_NOW` lies by a factor of two.

Working notes: measurements, decisions, build steps, current state.
Keep this file updated after every milestone.

---

## Status

| Stage | Scope | State |
|---|---|---|
| 1 | Project skeleton, build pipeline, first APK | done |
| 2 | `PowerEngine`: calibration, smoothing, offline tests | done |
| 3 | Foreground service + notification | done, verified on device |
| 4 | Root layer (SOH, FCC, cycles, protocol, V_BUS), details screen | done, verified on device |
| 5 | Localization: English default, Russian, Ukrainian | done, verified on device |
| 6 | Session recording, CSV export, power-by-SOC sparkline | done, verified on device |
| 7 | Discharge graph from memory, optional CSV logging | done, verified on device |
| 8 | Three tabs: now / charts / settings | done, verified on device |
| 9 | UI polish: cards, empty states, low-data hint | done, verified on device |
| 10 | Chart types: step for charge, line for discharge | done, verified on device |
| 11 | Dual-axis session chart: lime bars, orange level line | done, verified on device |
| 12 | Chart titles above cards, axis unit labels | done, verified on device |
| 13 | Low-data placeholder for spans under 2 % | done, verified on device |
| 14 | Session status line and 24 h ribbon | done, verified on device |
| 15 | Health and per-cell cards on the Now tab | done, verified on device |
| 16 | Pack-level voltage and current in the UI | done, verified on device |
| 17 | Current-unit detection and provisional power marker | done, verified on OnePlus 7 |
| 18 | Voltage shown as cell × 2 = pack | done, verified on device |
| 19 | History tab with cell capacity table | done, verified on device |
| 20 | Bordered history table with cycles column | done, verified on device |
| 21 | History table styling: header band, centred titles, rounded card | done, verified on device |
| 22 | Boot autostart: silent with root, prompt without | done, root path verified |
| 23 | JobScheduler watchdog, diagnostics, OPLUS autostart shortcut | done, verified on device |
| 24 | Chart runs restored from files, last meaningful run, logging hint | done, verified on device |
| 25 | Charger-connect autostart; OPLUS autostart shortcut via root | done, verified on device |
| 26 | Session retention, manual clear, system 12/24-hour time format | done, verified on device |
| 27 | Per-app language picker (Android 13+), app-locale formatting | done, verified on device |
| 28 | Launcher icon: adaptive battery + bolt, monochrome, legacy PNGs | done, verified on device |
| 29 | Dark theme locked; light theme added to backlog | done, verified on device |
| 30 | In-app copyright and repository link | done, verified on device |
| 31 | Diagnostics export for device support | done, verified on device |
| 32 | Weekly repository stats, self-hosted badges, Pages dashboard | done, verified on GitHub |
| 33 | Unit-latch fix, 300 W plausibility filter, richer diagnostics | done, verified on device |
| 34 | History empty state distinguishes no-root from no-samples | done, verified by code review |
| 35 | BCC/`battery_rm`, remaining mAh/Wh, honest charge protocol | done, verified on device |
| 36 | Persisted per-mode calibration across restarts | done, verified on device |
| 37 | Live calibration sync between service and Activity | built, fresh-start verified |
| 38 | Calibration persistence throttle, doc wording | done, verified on device |
| 39 | Trusted power rows in CSV and charts | done, verified on Ace 2 Pro and OnePlus 7 |
| 40 | Trusted default unit on discharge only | done, unit-tested; Ace 2 Pro + OnePlus 7 verified |
| 41 | Shared session CSV row parser and CSV tests | done, CI |
| 42 | Session series starts at the first plotted row | done, local harness; Ace 2 Pro verified; OnePlus 7 pending |
| 43 | Chart line breaks at data gaps | done, verified on Ace 2 Pro and OnePlus 7 |
| 44 | Root toggle as a full-width button | done, verified on Ace 2 Pro |
| 45 | Discharge logging enabled by default | built; default code-reviewed, fresh-install check pending |
| 46 | Chart gap threshold computed once | verified on Ace 2 Pro |
| 47 | Chart bucket guard (time-base part 1) | done, verified on Ace 2 Pro; 0.6.9 |
| 48 | Monotonic sample time (time-base part 2) | done, verified on Ace 2 Pro; 0.6.9 |
| 49 | Stored session time normalization (time-base part 3) | done, verified on Ace 2 Pro; 0.6.9 |
| 50 | Cell sample age (review #7) | done, verified on Ace 2 Pro; 0.6.10 |
| 51 | Diagnostics respects root OFF | done, verified on Ace 2 Pro; 0.6.10 |
| 52 | Session row validation | done, verified on Ace 2 Pro; 0.6.10 |
| 53 | SessionLog naming and failure handling | done, verified on Ace 2 Pro; 0.6.10 |
| 54 | Display without charge counter | done, unit-tested; 0.6.10 |
| 55 | Charging job and direct boot start | done, verified on Ace 2 Pro + OnePlus 7 |
| 56 | Charging job diagnostics | done, verified on Ace 2 Pro + OnePlus 7 |
| 57 | High-priority charging job with 2 min deadline | done, verified on Ace 2 Pro + OnePlus 7; near-instant |
| 58 | Unsigned Android smoke build (review #12, part 1) | done, local + CI; 0.6.13 |
| 59 | Cell history write serialization (review #9) | done, verified on Ace 2 Pro; 0.6.13 |
| 60 | Day timeline ordering and retention serialization (review #10) | done, ribbon/settings verified on Ace 2 Pro; 0.6.14 |
| 61 | Backup policy and diagnostics preview (review #11) | done, preview/share/cleanup verified on Ace 2 Pro; 0.6.15 |
| 62 | Bounded root commands and watchdog worker (review #1) | done, root/watchdog verified on Ace 2 Pro; 0.6.16 |
| 63 | Root toggle preflight and friendly vendor errors | done, verified on Ace 2 Pro + non-root O7; 0.6.17 |
| 64 | Discharge always recorded; logging checkbox removed | done, verified on Ace 2 Pro; 0.6.18 |
| 65 | Chart run boundaries and live merge (review #3) | done, verified on Ace 2 Pro; 0.6.19 |
| 66 | Reproducible, aligned, v3-only APK build (review #12b) | done, verified on Ace 2 Pro; 0.6.20 |
| 67 | Low UI: cached drawing, sp text, TalkBack summaries | done, verified on Ace 2 Pro; 0.6.21 |
| 68 | Generic font-scale layout: Now rows and tab bar | done, verified on Ace 2 Pro; 0.6.22 |
| 69 | History tab full CSV export | done, verified on Ace 2 Pro; 0.6.23 |
| 70 | History CSV diagnostic metadata | done, verified on Ace 2 Pro; 0.6.24 |
| Field test | 24 h run of build 0.6.24 on the Ace 2 Pro | not started; prior 0.6.22 run stale |
| F-Droid | planned; 3-month rule, earliest 2027-02-28 | not submitted |

APK: `build/wattmeter-0.6.24.apk`, 128,383 bytes, signed V3, SHA-256
`7b6183810818152e5041a67d121a5fc5a49c0444877fe32e9d672115b07e282f`, package
`io.github.wattmeter`, minSdk 29, targetSdk 34.

Review #4 (calibration trust/EMA) was prototyped on 2026-12-01 and reverted
before release: live tests changed the displayed calibration from the 0.6.17
baseline. It is deferred until a controlled before/after comparison; the
working experiment is kept outside the repository.

---

## Target device

| | |
|---|---|
| Device | OnePlus Ace 2 Pro (24 GB RAM / 1 TB) |
| ROM | ColorOS 14 / Android 14 (API 34) |
| Platform | `kalama` (Snapdragon 8 Gen 2), props spoofed as Pixel |
| Battery | 5000 mAh design, FCC 4302 mAh, SOH 91 %, 1171 cycles |
| Charger | 150 W SuperVOOC-class, proprietary handshake |
| Root | Magisk/KernelSU `su` available |
| Second test device | OnePlus 7 (GM1900), Android 10 (SDK 29), no root; public values only |

---

## Measured facts (verified on device)

1. `current_now` / `BATTERY_PROPERTY_CURRENT_NOW` is **bus-side** while the
   charge pump is active, not pack current. Ratio to real pack current is
   **2.00–2.08**, stable across 30–82 W.
2. `CHARGE_COUNTER` is reliable and agrees with the displayed SOC
   (256 mAh counted vs 258 mAh implied by 6 % SOC on 4302 mAh FCC).
3. Power from `V_batt × current_now` under-reports by ~2x: 8 W instead of
   17 W at 68 %, 25 W instead of 50 W at mid SOC. This is why generic apps
   show wrong wattage.
4. Charging profile is stepped, not smooth: ~30 W at 9–15 %,
   **step to 50 W at 16 %**, held to ~51 %, then taper.
5. Peak observed: **82 W for ~2 s** at the 15→16 % step. Sustained: 50 W.
6. Bus voltage never exceeded **8.73 V**. The 20 V / 7.5 A tier of the
   150 W charger is never requested, so the phone's ceiling is ~80 W peak.
7. `p_now` is always 0, `voltage_ocv` is a constant 11000 (mV, garbage),
   `cycle_count` is 5 while the vendor counter says 1171,
   `charge_full` equals `charge_full_design` (SOH would read 100 %).
8. Telemetry updates in ~7 s quanta, so polling faster than 2 s is pointless.
9. Charge counter LSB is **2 mAh**, so the derivative needs a window of
   at least 60 s (120 s preferred) to be meaningful.
10. ColorOS "smart charging" toggle writes `system/smart_charge_switch_state`.
    All limiting flags (`charge_protection_current_state`,
    `smart_charge_protection_status`, `slow_chg_en`, `cool_down`) were 0
    during measurements.
11. With smart charging **on**, 63–69 % drew ~17 W (run-64). With it **off**,
    69–71 % draws 25–30 W on a fresh handshake. Same SOC band, different
    session; consistent with the toggle being a real limiter, but not proof:
    the session history also differs.

## Measurement runs

| File | Scope | Result |
|---|---|---|
| `run-64.csv` | 63→69 %, 229 s, then unplug | 17 W, factor 2.13 |
| `run-27.csv` | 27→58 %, 496 s | 41→32 W, avg 38 W |
| `run-9.csv` | 9→51 %, 591 s | 31 W then 50 W, avg 45 W |

A local read-only probe script (kept out of the repository) produced
them (root, 1–2 s cadence, 78 columns, CSV + meta file).

---

## Power model

```
slopeA   = |dQ/dt| (uAh/s) * 3.6e-3          -> amperes
factor   = median(slopeA / |CURRENT_NOW|)    -> A per raw unit
I_pack   = factor * |CURRENT_NOW|
P        = I_pack * V
```

Two factors are kept, because the pump only runs while charging:

```
factor_charging    ~ 0.0020   (raw is bus current, x2)
factor_discharging ~ 0.0010   (raw is pack current, x1)
```

Defaults are used until the calibration window (>= 60 s, >= 4 counter steps)
fills; the charging factor settles after ~90 s.

Instantaneous power is EMA-smoothed with a 12 s time constant. Average power
comes from the counter slope over the 180 s window.

---

## Architecture

All sources live in `src/io/github/wattmeter/`. The main classes, grouped by
responsibility:

```
Engine/data:     Snapshot, PowerEngine, CalibrationStore, CellAge
Sessions:        SessionRow, SessionLog, SessionStore, LiveDischarge,
                 RunBuilder, RunLoader
Charts:          ChartGap, ChartBucket, SparkSeries, SparkScale, SparkAxis,
                 ChartSummary, SparkView
History:         CellsHistoryFile, CellsHistory, CellsStore, HistoryCells,
                 HistoryLayout, HistoryTable, HistoryCsv, HistoryCsvExport
Timeline:        DayTimelineBuilder, DayTimeline, RibbonView
Service:         MonitorService, WatchdogJob, ChargingJob, BootReceiver,
                 PowerReceiver, Notify
UI/support:      MainActivity, NowRows, Prefs, RootReader, Diagnostics,
                 DiagnosticsProvider, CsvProvider, HistoryCsvProvider,
                 Retention, CommandRunner, AppLocale, TimeFmt, ChargeProtocol
```

The engine, session CSV, chart and history helpers are plain Java and are
covered by the offline suites; the Android-facing classes sit around them.

A local replay harness (`EngineTest.java`, not committed because it needs a
recorded measurement CSV) replays a session through `PowerEngine`. It is not
part of the APK.

## Stage 3 implementation

- `MonitorService`: `specialUse` FGS, battery broadcasts, 12 s EMA, 3 s
  notification throttle, 5 s tick, `START_STICKY`, stop action.
- `Notify`: low-importance channel, collapsed `level · watts`, BigText with
  voltage/current/temperature/calibration state, progress bar, "Стоп" action,
  tap opens the activity.
- `MainActivity`: big live power value, monospace detail block, start/stop
  buttons, `POST_NOTIFICATIONS` request on first launch.
- Battery-optimisation exemption: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`,
  a status line and a "Разрешить фоновую работу" button that opens
  `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, falling back to the app
  details page when a ROM hides the dialog. The state is re-checked in
  `onResume` via `PowerManager.isIgnoringBatteryOptimizations`.
- Manifest: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_SPECIAL_USE`, service type `specialUse` with subtype
  property.

Device test checklist:

1. Install, grant notifications, press start.
2. Notification appears, collapsed and expanded values match the activity.
3. Screen off for a minute: notification keeps updating.
4. Plug the charger: status and watts change without restart.
5. Stop action removes the notification and the service.
6. `logcat` clean, no ANR, no wakelock.

Verified on 2026-11-28:

- install `pm install -r` succeeds, package id and signature kept;
- notification: title `68 % · -0.7 Вт`, text `4.10 В · 0.2 А · 32.3 °C`,
  BigText with mode and calibration state, progress bar, "Стоп" action;
- `dumpsys activity services`: `isForeground=true`, `types=40000000`
  (specialUse), `foregroundId=1`;
- `dumpsys notification`: `importance=2`, `category=service`, `actions=1`;
- stopping the service removes the notification record;
- "Стоп" action pressed in the shade: both the notification record and the
  service disappear, `logcat` has no errors;
- battery-optimisation exemption granted from the app: the package appears as
  `user,io.github.wattmeter,10468` in `cmd deviceidle whitelist`, and the
  hint switches to "фон не ограничен";
- screen-off test (2026-11-28 22:19–22:22, CPU kept awake by a test wake
  lock so the timer does not stall): notification `when=` advanced by
  180.6 s while the screen was off, title changed `73 % · -1.2 Вт` →
  `73 % · -0.4 Вт`, service record still present, no freeze/kill entries.
  Caveat: with a wake lock the device does not enter deep doze, so this
  covers "screen off", not "30 min in a pocket".
- ColorOS renders the standard BigText notification without restyling;
- `OplusHansManager` logs the app as `importance=fg-service`, so the vendor
  freezer does not touch it;
- `logcat`: no crashes, no ANR.

Cosmetic fixes applied after the first screenshot: removed duplicated app
name from the notification header, stopped repeating the title inside
BigText, removed the duplicate in-app title, and made the power show "—"
until the first measurement instead of a misleading "0 Вт".

Second fix round: current is now derived from the smoothed power
(`I = P / V`) instead of the raw last sample, so watts and amps in the
notification can never contradict each other during a transition.

Third fix round: the start/stop buttons kept their previous state after a
tap, because the service is created asynchronously and `alive` was still
false when the UI refreshed. The activity now switches the buttons
optimistically on click and reconciles with `MonitorService.alive` once a
second while resumed, which also catches stops made from the notification.

## Stage 4 implementation (root layer)

- `RootReader`: one `su -c` call reads `battery_soh`, `battery_fcc`,
  `design_capacity`, `battery_cc`, `voocchg_ing`, `usb/fast_chg_type`,
  `usb/voltage_now` and `dumpsys battery`'s `Charger voltage`; tries `su`,
  `/system/bin/su`, `/debug_ramdisk/su`, `/system/xbin/su`.
- `Prefs`: `root_vendor` toggle in shared preferences.
- `MonitorService`: when the toggle is on, polls vendor values every 60 s on
  a background thread and adds lines to the notification.
- `MainActivity`: checkbox "root" with a one-line explanation of what it
  unlocks (SOH, real capacity, cycles, protocol, bus voltage), vendor rows in the
  details block, and a `root: <error>` line when the read fails.
- Notification adds `SOH … · … мА·ч · … цикл.`, `VOOC · шина … В` while
  charging, and `из порта ≈… Вт (КПД 98 %)` estimated from battery power.

Verified: activity and notification both show `SOH 91 %`,
`4302/5000 мА·ч`, `1173 цикл.` — matching sysfs. Cycle counter grows between
sessions (1171 earlier, 1173 now).

Root prompt note: the su manager dialog times out in ~8 s, which is easy to
miss. Granting the package manually in the manager is the reliable path;
after that `su` works silently from the app.

Charging verification (2026-11-28 22:31): notification showed
`заряжается · 4.39 В · 4.6 А`, `из порта ≈20.7 Вт (КПД 98 %)`,
`SOH 91 % · 4302/5000 мА·ч · 1173 цикл.`, `VOOC · шина 8.8 В`, matching
`vooc=1`, `usb/voltage_now=8757000`, `current_now=-2430`.

## Stage 6 implementation (sessions, export, sparkline)

- `SessionLog`: appends calibrated samples to
  `files/sessions/session-YYYYMMDD-HHMMSS.csv` while the cable is plugged in;
  header `time_iso,epoch_ms,soc,voltage_mv,current_raw,charge_uah,temp_c,
  charging,plugged,power_w`; 1.5 s throttle, flushed per row.
- `SessionStore`: finds the newest session, parses it, averages power into
  101 SOC buckets (NaN where no data).
- `SparkView`: dependency-free `View` drawing mean power by charge level with
  min/max labels and a 0–100 % axis. The vertical ceiling comes either from a
  "round" ladder (25/50/75/100/150/200 W, smallest that fits the peak) or from
  a fixed 100 W scale when the user enables the checkbox; the ladder keeps
  sessions comparable without wasting height on a 13 W session.
- `CsvProvider`: read-only `ContentProvider` that exposes the session file,
  so sharing needs no storage permission.
- Activity: graph caption, sparkline, "Поделиться CSV" button that opens the
  system share sheet with `text/csv`.

Verified 2026-11-28 22:41–22:42 while charging at 85–86 %:

- file `session-20261128-224105.csv` created, rows look like
  `22:41:34,1795902094031,85,4437,-1409,3494000,31.0,1,1,13.38`;
- graph renders the session (narrow segment at 85–86 % until a full charge);
- share sheet shows `session-20261128-224105.csv` and offers WhatsApp,
  Telegram, Gmail, Files and others;
- axis ladder verified: a 13 W session shows a 25 W ceiling; enabling
  "Фиксированная шкала (100 Вт)" switches the ceiling to 100 W and the curve
  drops to the bottom fifth, as expected.

Known limitation: the graph is empty until the first session is recorded, and
a full 10 → 100 % curve requires charging across that range with the monitor
running.

## Stage 7 implementation (discharge)

Decision: the discharge graph is a live view, not an archive.

- `LiveDischarge`: static in-memory buffer (5000 points) fed by the service
  while unplugged, cleared on service start and on every plug event. No disk
  access.
- `Prefs.logDischarge`: optional CSV logging of discharge, **default off**
  (changed to **on** in Stage 45, removed in Stage 64; discharge is always
  recorded now).
- `SessionLog` rotates on every plug event, so each file is one charge session
  plus the following discharge (always recorded since Stage 64).
- Graph: checkbox "показывать разряд"; falls back to the charge curve when the
  live buffer and the file have no discharge rows.
- `SparkView` now draws bars instead of a line, because a short session can sit
  inside a single SOC bucket and a one-point polyline is invisible.
- Ceiling ladder extended downwards (2/5/10/20/25/50/75/100/150/200 W): a
  1 W discharge at a 25 W ceiling was a flat line at the bottom.

Verified 2026-11-28 23:04–23:06: with the phone unplugged at 93 %, enabling
"показувати розряд" draws a bar at 93 % with a 2 W ceiling; "писати розряд у
CSV" restored to off.

## Stage 8 implementation (tabs)

Screen restructured into three tabs without AndroidX or fragments: one
`Activity`, three `ScrollView`s inside a `FrameLayout`, a hand-made bottom bar
of three `TextView`s with an accent colour for the active tab.

- **Now**: big power value, detail block (charge, voltage, current,
  temperature, calibration, port estimate, root values), monitor state and
  Start/Stop. No settings, no charts.
- **Charts**: two stacked charts — charge (from the latest session file) and
  discharge (from `LiveDischarge`, falling back to file rows) — each with its
  own ceiling, a range label (`93–93 %` or "no data yet") and a share button.
- **Settings**: root toggle with the SOH explanation, fixed scale, discharge
  logging, battery-optimisation status/button and the version line.
- The "show discharge" preference is gone: both charts are always visible.
- Data refresh still runs on battery broadcasts; switching tabs re-reads the
  session and the exemption state.

Verified 2026-11-28 23:17: all three tabs render, the active tab is
highlighted, charts show the 93 % bar with the 2 W ceiling, and settings keep
the root/scale/log states.

Open item: chart readability. Both charts still show a single bar because no
session spans more than a few percent yet; axes and tick marks are to be
designed against a real 10 → 100 % session.

## Stage 9 implementation (visual polish, empty states)

- `card_bg.xml`: 20 dp rounded card, `#23252C` fill with a 1 dp `#1FFFFFFF`
  stroke. The first attempt (`#1A1B21`, no stroke) was invisible against the
  dark theme.
- `pill_bg.xml`: rounded pill for the active tab; the tab now shows a filled
  background in addition to the accent colour.
- Every block moved into a card: power + details, each chart, the settings
  group.
- Empty chart state: when a chart has no points, the `SparkView` is hidden and
  a centred placeholder is shown instead — battery glyph, "даних ще немає"
  and "Графік з'явиться після першого заряджання / розряджання". Same height,
  so nothing jumps when data arrives.
- Narrow-range state: spans under 5 % are labelled `93–93 % · мало даних`
  instead of looking like a broken chart.
- Charts and the data files were verified both ways: with the session
  directory temporarily renamed (empty states) and restored (data view).

Verified 2026-11-28 23:32–23:33 on device.

## Stage 10 implementation (chart types)

- `SparkView.Mode.STEP` for charging: the protocol changes current in discrete
  steps, so a staircase is the honest shape. `Mode.LINE` for discharge, which
  is noisy and has no steps.
- Faint gridlines at 25 / 50 / 75 % of the ceiling.
- Vertical gradient fill under the curve.
- Marker: a dot on the latest bucket plus a `46.0 W` label near it.
- Both modes handle a single-bucket session: the path may be a single point,
  but the marker still renders.

Preview with real data: `run-9.csv` (9 → 51 %) converted into the app's CSV
format and temporarily placed in the sessions directory. The step chart shows
the ~30 W phase at 9–14 %, the 82 W spike at 16 % (smoothed to ~60 W by SOC
averaging), and the 50 W plateau up to 51 %; the ceiling picks 75 W, the
marker shows 46.0 W at the last point. The injected file was deleted
afterwards, `seed-charge.csv` remains in the scratch directory for future
previews.

## Stage 11 implementation (dual-axis session chart)

The chart switched from power-by-SOC to power-over-session-time with two axes.

- X: session time. Ticks are picked so there are at most six of them; the unit
  switches to hours past 60 minutes (`хвилини` / `години`).
- Left axis: power, lime `#A3E635` bars, ceiling from the "round" ladder
  (2/5/10/20/40/60/80/120/160/200) or the fixed 100 W setting. The ladder was
  retuned so the left labels never coincide with the right axis, which is what
  the first build did (both 0–100).
- Right axis: charge level, orange `#FF8A00` solid line, 2.5 dp (matches the
  6 px of the browser mockup at this chart width), labels in the same orange.
- Axis labels are colour-coded to their series; time labels are neutral grey.
- Bars are aggregated into at most 160 time buckets; the level line is
  downsampled to 400 points. A spike that SOC-bucketing used to smooth out is
  now visible (82 W at 16 %).
- Grouping moved to `SessionStore.Point` (`t` in minutes), `LiveDischarge`
  records timestamps, and the caption shows `9–51 % · 9.9 хв`.

Verified 2026-11-29 00:44 with the `seed-charge.csv` session temporarily placed
in the app data: left labels `0/30/60/90/120`, right `0/25/50/75/100`, the
spike and the 50 W plateau are visible, the time unit is not clipped. The seed
file was removed afterwards.

## Stage 12 implementation (titles and axis units)

- "заряд" / "разряд" moved out of the card into bold section titles above each
  chart, so the card contains only the plot and its caption.
- Both Y axes are labelled with their unit at the top: `Вт` in lime on the
  left, `%` in orange on the right.
- The X axis label now says what the axis is, not just the unit:
  `время, мин` / `время, ч` (uk: `час, хв` / `час, год`).
- Plot area moved down 12 dp to make room for the unit labels.

Verified 2026-11-29 00:49 on device with the seed session: titles above the
cards, `Вт`/`%` at the top corners, `час, хв` under the ticks.

Follow-up fixes made the same evening:

- "Поделиться CSV" text sat 8 dp too low because the button itself had top
  padding; replaced with a layout margin so the label is centred.
- Left axis labels use one decimal when the ceiling is below 8 W, otherwise
  `0/1/1/2/2` duplicated at a 2 W ceiling.
- Bar width is capped at 18 dp, so a session with three buckets no longer
  draws three full-width blocks.

## Stage 13 implementation (low-data placeholder)

A session that covers less than 2 % of the level range no longer draws a
half-empty plot; the chart is replaced by a card with the same size:

- title "мало данных" / "low data" / "мало даних";
- hint "Проведіть заряджання з 10 % до 100 %, щоб побачити криву" for charge
  and "Дайте телефону розрядитися на кілька відсотків" for discharge;
- the range label keeps showing `93–93 %`, so the reason is visible.

When there is no data at all the same card shows "даних ще немає" and the
"appears after the first charge" hint. Spans between 2 % and 5 % still draw
the chart with a `· мало данных` label.

Verified 2026-11-29 00:54: both charts show the low-data card at 93–93 %.

Toolchain note: aapt2 rejects strings with more than one `%` unless they are
declared `formatted="false"` (hit by "charge from 10 % to 100 %").

## Fix: charts mixed modes (2026-11-29 01:46)

Bug found during the field test: with the cable unplugged the "заряд" chart
showed the discharge curve. `loadSessions()` fell back to `load(f, 0)` when the
newest file had no charging rows, so discharge samples were drawn under the
charge title. The two charts also read different files, which is why their
durations disagreed (34.1 vs 50.2 min).

Fix: `SessionStore.latestWith(c, mode)` walks files newest-first and returns
the first one that actually contains rows of the requested mode. The charge
chart no longer falls back to discharge and vice versa; the discharge chart
still prefers the live buffer and only then asks the files.

Result: "заряд" shows the last real charge session (84–91 %, 6.2 min), "розряд"
shows the current discharge (70–77 %, 34.9 min). Vertical gaps in the charge
chart are genuine missing samples, not a rendering artefact.

## Stage 14 implementation (when it happened)

Two additions so a past session no longer looks live:

- **Status line** above each chart, derived from the last sample time and
  `MonitorService.alive`: lime `● идёт сейчас · 12 мин` while the session is
  running, grey `● завершён вчера в 22:47` otherwise. "Today/yesterday" is
  computed from the calendar, older dates use `d MMM`.
- **24-hour ribbon** at the top of the Charts tab: a rolling window from
  `now-24h` to `now`, lime segments for charging, grey for discharging, a white
  "now" marker at the right edge and labels 24 / 18 / 12 / 6 / now.
  `DayTimeline` rebuilds the segments from the session files, splitting each
  file on mode changes and gaps over 5 minutes, merging neighbours closer than
  1 minute. Rebuild is throttled to once a minute and runs off the UI thread.

`SessionStore.Point` now carries `epochMs`, so the status line can show when a
session ended without re-reading the file.

Verified 2026-11-29 02:04: "заряд" shows `● завершено вчора о 22:47` with the
84–91 % session, "розряд" shows the lime `● триває зараз · 1,0 хв`, and the
ribbon places the charge near 22:47 and the running discharge at the right
edge.

## Stage 15 implementation (health and per-cell cards)

The Now tab gained two cards.

**Health**: vendor SOH with the note "(оценка прошивки)", the derived
`FCC/design` percentage, capacity and the equivalent cycle count. SOH, capacity
and cycles moved here from the main detail block, so the main card no longer
mixes current readings with long-term health.

**Cells**: `qmax` of both cells, their sum with the design figure, per-cell
voltages, spread and pack voltage, plus an amber line with the sample age.
Data comes from the last `bq28z610_get_battery_bcc_parameters` line in `dmesg`.

Finding: the driver writes that line only on charge events, and the kernel log
ring buffer overwrites it within hours — by the time the card was built the
line was already gone. Therefore `CellsStore` captures the parsed sample when
it appears (service poll every 60 s and every activity open) and keeps it in
shared preferences with the measurement timestamp. The card is hidden until
the first sample is captured; afterwards it survives log rotation and shows
the age.

Verified 2026-11-29 16:40: the health card renders with SOH 91 %, 86 % by
capacity, 4302/5000 mAh, 1174 cycles. The cells card is hidden as expected —
no sample captured yet.

## Stage 16 implementation (pack values)

The battery is 2S: two cells in series share the current, their voltages add.
The gauge and the OPLUS stack present everything in 1S-equivalent terms —
`voltage_now` is one cell, `charge_counter` is doubled — so the app used to
show `4.1 V · 8.0 A` instead of the physical `8.2 V · 4.0 A`.

- `CellsStore.isPack()` returns true when a captured sample has both cell
  voltages, which is how the app knows the pack is 2S.
- In that mode the main card and the notification show pack voltage
  (`voltage_now × 2`) and pack current (`power / packVoltage`, i.e. half of the
  1S-equivalent current). Power is unchanged by construction.
- On 1S devices or before the first sample the UI keeps the raw values.

Verified 2026-11-29 16:51: main card shows `8.31 V · 3.6 A · 30.0 W`, the
cells card shows `4.108 / 4.107 V`, `pack 8.22 V`, spread 1 mV; the two views
now agree.

## Stage 17 implementation (current units)

Field report from the OnePlus 7: `854.0 A` and `-3434.8 W` right after start.
Cause: that device reports `CURRENT_NOW` in microamps, while the fallback
factor assumed milliamps with a 2x pump — three orders of magnitude too large.

- `PowerEngine` now picks the neutral default from the first sample:
  `|current| > 20 000` is treated as microamps (`1e-6`), otherwise as
  milliamps (`1e-3`). Calibration still overrides this after the window fills.
- Until the engine is calibrated the power is shown with a `≈` prefix, both on
  the screen and in the notification, so a provisional number is not mistaken
  for a measurement.
- On this OPLUS device the provisional value is now about half the true power
  for the first ~90 s (neutral 1:1 default), instead of the earlier 2x.

Verified 2026-11-29 17:00 on the OPLUS device: `≈-0,5 Вт`, pack mode on,
calibration window 0 s. OnePlus 7 re-check pending.

Follow-up: the OnePlus 7 now reports sane values, so the unit heuristic works
on a 1S device.

## Stage 18 implementation (voltage pair)

`8.0 V` on the main card looked wrong next to the familiar `3.7 V` phone
spec. The main card now spells out both representations when the pack is 2S:

```
напруга   3,92 В × 2 = 7,84 В
```

The current stays pack-level, so the power remains `V_pack × I_pack`. On a 1S
device the row keeps the single voltage.

Verified 2026-11-29 17:08: main card `3,92 В × 2 = 7,84 В`, cells card
`3.931 / 3.929 В`, `pack 7,86 В`.

## Stage 19 implementation (History tab)

A fourth tab, "История", holds a table of cell capacity over time.

- `CellsHistory` appends a row to `files/history/cells.csv` only when
  something changes: qmax by more than 1 mAh, FCC by more than 10 mAh, or SOH
  by any step. Otherwise the file stays as is, so the table does not fill with
  duplicates.
- Columns: date and time, qmax of both cells, their sum, FCC and SOH.
- Rows are read newest-first, up to 100, and rendered as a monospace table
  with a header; an empty state explains that history appears after the first
  samples.
- Both writers feed it: the activity's `readVendor()` and the service's vendor
  poll, so a learning cycle is captured whenever either is running.

Verified 2026-11-29 17:19: the first row appeared immediately
(`29.11 17:19 2482 2472 4954 4302 91`), the four tabs fit the bottom bar.

## Stage 20 implementation (bordered table, cycles)

- `HistoryTable` replaces the plain text: a custom `View` drawing a header, one
  row per sample, an alternating row tint, and 1 dp grid lines between all
  cells. Column widths are fixed fractions; the date is left-aligned, numbers
  right-aligned, monospace figures.
- Columns now include cycles (`battery_cc`), so each row records the equivalent
  cycle count at the time of the sample.
- `CellsHistory` writes a sixth CSV field. Old files are migrated once: the
  header is rewritten and the last row receives the current cycle count,
  earlier rows get `—`.
- Verified 2026-11-29 17:23: single row renders as
  `29.11 17:19 | 2482 | 2472 | 4954 | 4302 | 91 | 1174` inside a full grid.

## Stage 21 implementation (table styling)

- Header row now has its own darker band (`#2C2F37`), bold grey titles centred
  in their columns.
- The whole table is drawn as a rounded card (`#23252C`, 14 dp radius) with the
  grid clipped to the rounded shape, so it matches the other cards.
- Data cells keep their alignment: date left, numbers right; row height 28 dp,
  cell text 11.5 dp.
- Verified 2026-11-29 17:26.

## Stage 22 implementation (boot autostart)

- `Prefs.wantRunning` remembers whether the monitor was running: set on every
  service start, cleared by the "Стоп" action. A reboot restores the last
  intent, not a hardcoded "always on".
- `BootReceiver` listens for `BOOT_COMPLETED` and, if `wantRunning` is set:
  - with root, calls `su -c am start-foreground-service` inside a background
    thread (`goAsync`), so the start succeeds regardless of foreground-service
    launch restrictions and without any prompt;
  - without root, posts a notification on the `events` channel with a "start"
    action; tapping it is a user-initiated start, which is always allowed.
- Manifest: `RECEIVE_BOOT_COMPLETED` and a non-exported receiver.

Verified 2026-11-29 17:34 by simulating the broadcast: with the service
stopped, `am broadcast -a BOOT_COMPLETED -p io.github.wattmeter` brought it
back (`ServiceRecord` 0 → 1, `isForeground=true`, notification restored).
A real reboot on the no-root OnePlus 7 restored the monitor. The persisted
watchdog from Stage 23 is a plausible path; the boot-prompt path itself was
not isolated.

## Stage 23 implementation (watchdog and diagnostics)

- `WatchdogJob`: periodic `JobService`, 15 min, `setPersisted(true)`. It checks
  `Prefs.watchdog` and `Prefs.wantRunning`, then whether `MonitorService.alive`;
  if the monitor should run but does not, it calls `startForegroundService`
  (allowed while the job runs) and falls back to a root start if that throws.
- Settings: "Перезапускать при остановке" toggle (default on), diagnostics
  lines (service state, last start, last watchdog restart) and an autostart
  button (see stage 25; the first version pointed at the wrong activity).
- `MonitorService` records `lastServiceStart`; the watchdog records
  `lastWatchdog`.
- No new permissions; no activity-recognition or exact-alarm tricks.

Verified 2026-11-29 18:27: `dumpsys jobscheduler` shows job 1001, periodic
15 min, persisted; after the install killed the service the job ran
immediately and restored it (diagnostics: `сервіс: працює`, `запущено 18:27`,
`перезапуск watchdog 18:27`). Re-verified at 18:42 with the service dead:
turning the toggle back on scheduled the job, it ran at once, `last_watchdog`
and `last_service_start` were updated and `MonitorService` came back as a
foreground service with its notification.

## Stage 24 implementation (runs from files)

- `RunLoader`: rebuilds the last meaningful run of one mode from the session
  CSVs of the last 7 days. Rows from different files are merged and sorted;
  a run is a continuous block of one mode. The most recent run that spans at
  least 2 % of charge wins; a degenerate top-up at 100 % is skipped.
- `MainActivity` loads one charge run and one discharge run in a background
  thread, refreshes them at most once a minute, merges live buffer points on
  top of the stored run, and reloads the charts afterwards.
- The charge chart uses the stored charge run instead of
  `SessionStore.latestWith()`; the discharge chart merges `LiveDischarge` into
  the stored run.
- Empty discharge state: with logging off it says to enable discharge logging
  instead of claiming there is simply no data.
- Removed the temporary `DischargeRun` class; both modes share `RunLoader`.

Verified 2026-11-29 17:44: after the process restart both charts show the
previous real runs, not an empty buffer; a 100 → 100 % top-up no longer hides
the previous normal discharge.

## Stage 25 implementation (charger autostart, OPLUS shortcut)

- `PowerReceiver` listens for `ACTION_POWER_CONNECTED` and starts
  `MonitorService` when `Prefs.powerStart` is on (default on) and the service
  is not alive. Root start is silent; without root it tries a direct
  foreground start and falls back to the boot prompt notification. Disconnect
  does nothing: the monitor keeps recording the discharge.
- Settings: "Запускати при підключенні зарядки" checkbox, default on.
- The OPLUS autostart activities are `exported` but guarded by
  `android:permission="oplus.permission.OPLUS_COMPONENT_SAFE"`; a normal app
  gets `SecurityException`, which is why the first shortcut silently landed on
  the app-details page. The app now starts
  `com.oplus.battery/...StartupAppListActivity` through `su -c am start`
  (uid 0 passes), with direct intents as a fallback and, when neither works,
  a dialog explaining the manual path instead of a dead end.
- On this device autostart for `io.github.wattmeter` was off; it is now on
  (first row of the disabled group, "Автозапуск при включении и в фоновом
  режиме разрешен").
- Fixed on the way: the in-app Stop button called `stopService()` and left
  `want_running` true, so the watchdog would have restarted the monitor within
  15 minutes. The button now sends `ACTION_STOP`, the same path as the
  notification action, which clears the flag.

Verified 2026-11-29 18:35: with no `MonitorService` record, sending
`android.intent.action.ACTION_POWER_CONNECTED` to the package brought the
service up as a foreground service. A physical cable test is still pending.
The autostart button opens the real OPLUS "Автозапуск" list. A real reboot
test of the boot receiver remains pending.

Verified 2026-11-29 18:47: real cable test. After stopping from the in-app
button (`want_running=false`, no `ServiceRecord`, watchdog last ran 18:42:37)
the charger was plugged in; `last_service_start` became 18:47:26 and the
service came back as a foreground service with its notification, while
`last_watchdog` stayed at 18:42:37. So the start came from `PowerReceiver`,
not from the watchdog.

This test was with the Activity open. A clean API 29 background test on 0.6.9
(watchdog off, 29 minutes idle, cable plugged) left the service stopped, so
the manifest receiver is best-effort only. Stage 55 adds the charging job and
a direct boot foreground start.

## Stage 26 implementation (retention and time format)

- `Retention`: deletes only `files/sessions/*.csv` older than the configured
  age. `files/history/` and `settings.xml` are never touched, and the file
  being written (`SessionLog.activeFile()`) is always kept. Whole files are
  removed, never trimmed.
- Defaults: 30 days, stored as an integer; 0 means keep forever. Presets
  30/60/90/180 days, "forever" and a custom value in days, clamped to
  1–365.
- Auto-cleanup runs at most once a day: from the 5 s service tick (cheap
  preference check, deletion on a worker thread) and from `MainActivity`
  on resume, so a stopped service does not block cleanup.
- Settings card: "Зберігати записи: N днів", storage line
  (`Now: X · sessions: N · oldest: date`) and "Очистити зараз". The manual
  purge deletes every session except the current one and asks for
  confirmation; the dialog warns that old charge/discharge charts will become
  empty while health history and settings stay.
- Charts reload after a manual purge: the cached run lists are cleared and
  `RunLoader` re-reads the remaining files.
- Time display now follows the system 12/24-hour preference via
  `TimeFmt`/`DateFormat.getTimeFormat`: status line, watchdog diagnostics and
  the history table. CSV rows keep fixed ISO timestamps plus `epoch_ms`, and
  the app never parses displayed time strings, so AM/PM cannot corrupt data.

Test fixtures created in the app directory (mtime set with `cp -p`):

- `session-retention-old60.csv`, `old45`, `old31` — must be deleted at the
  default 30 days;
- `session-retention-keep29.csv`, `keep10` — must survive auto-cleanup;
- `history/history-protect.csv` — must survive any cleanup.

Dry run with `find -mtime +30` confirmed exactly the three old fixtures
match, and the two history files are outside the scanned directory.

Verified 2026-11-29 19:24 after the install: on the first launch the three old
fixtures were gone, `keep29`/`keep10` and `history/history-protect.csv`
remained. Settings showed `Зберігати записи: 30 днів`,
`Зараз: 157 КБ · сесій: 24 · найстаріша: 31.10.2026`. The manual-clear dialog
opened with the expected warning and was cancelled, data intact.

## Stage 27 implementation (per-app language)

- `res/xml/locales_config.xml` lists `en`, `ru`, `uk`; the manifest declares
  `android:localeConfig="@xml/locales_config"`.
- On Android 13+ the system App info screen shows "App languages" and applies
  the choice to the app's resources; the activity is recreated, the foreground
  service keeps running. No new permissions and no `LocaleManager` calls.
- On Android 12 and below the system screen does not exist; the system-wide
  language remains the only choice unless an in-app picker is added later.
- `AppLocale` reads the configuration locale instead of `Locale.getDefault()`
  for decimal separators, month names and size strings, so number formatting
  follows the per-app language rather than the system one.
- CSV timestamps stay `Locale.US` ISO and are never parsed from UI text.

Verified 2026-11-29 19:24: the system App info screen shows "Мови програми";
the list contains system default, Русский, Українська and the installed
English variants. Selecting English switched the whole UI and number
formatting to English; selecting "Системна за замовчуванням" restored
Ukrainian and the decimal comma. `cmd locale get-app-locales` shows `[]`
after the reset.

The config was narrowed from `en` to `en-US` in the 19:29 build. The system
picker still expands the English language into every installed regional
variant (Australia, Ireland, New Zealand, UK, US), so a single "English" entry
cannot be forced through `localeConfig`; all variants map to the default
English resources and behave identically. Only a custom in-app picker could
show exactly one entry.

App name: the system App info header and the launcher label follow the
**system** locale, not the per-app locale. With the system in Ukrainian the
header stayed "Ватметр" even while the app language was English. The app name
is now `Wattmeter` in all three resource sets (the localized names were
removed), so the launcher label, App info header and in-app title stay Latin
under any app or system language. The OPLUS autostart hints now mention
"Wattmeter" as well.

## Stage 28 implementation (launcher icon)

The manifest had no `android:icon` at all, so the launcher showed the default
Android robot. The icon now matches the in-app palette: dark tile `#111318`,
lime `#A3E635` battery outline and terminal, orange `#FF8A00` bolt.

- `drawable/ic_launcher_foreground.xml`: 108 × 108 vector, emblem fits the
  66 dp adaptive safe circle (verified by cropping the central 72 dp and
  masking it with a circle).
- `mipmap-anydpi-v26/ic_launcher.xml`: adaptive icon, background
  `@color/icon_bg`.
- `mipmap-anydpi-v33/ic_launcher.xml`: same plus a white `monochrome`
  drawable for Android 13 themed icons.
- `mipmap-{m,h,xh,xxh,xxxh}dpi/ic_launcher.png`: legacy 48–192 px tiles
  rendered from `icon/icon-legacy.svg` (not used on minSdk 29, kept as a
  fallback for tools that ignore adaptive icons).
- Manifest: `android:icon` and `android:roundIcon` point at
  `@mipmap/ic_launcher`.
- Source SVGs and previews stay in `icon/` as design notes, outside the APK.

Preview checks: readable at 48 px, not clipped by a circular mask, corners
inside the safe zone. Verified 2026-11-29 19:24 in the system App info header
and the language picker: the dark tile, lime battery and orange bolt render
correctly at the small header size.

Build 94 KB, signed and installed; field test restarted at 19:42.

## Stage 29 implementation (dark theme locked)

- The system light theme exposed a hybrid: light window, dark hardcoded cards.
  The activity theme is now `@android:style/Theme.DeviceDefault` (dark, with
  action bar), so the app stays dark regardless of the system setting.
- `.NoActionBar` was tried first and removed the "Wattmeter" title: it comes
  from the action bar, not from the layout. The action-bar variant keeps it.
- Status bar icons, dialogs, checkboxes and buttons now use the dark system
  style consistently; cards, charts and the history table already matched.
- A real light theme is deferred and recorded in the backlog: it needs the
  hardcoded colors extracted into light/night resources and every tab
  rechecked.

Verified 2026-11-29 19:42 with the system set to light: all four tabs render
dark, the title is back, and text/checkbox/button contrast matches the dark
design.

## Stage 30 implementation (copyright and repository link)

- The settings footer shows `Wattmeter 0.1`, `© 2026 mrtaxi` and a clickable
  `github.com/mrtaxi/wattmeter` link.
- The link opens the repository through `Intent.ACTION_VIEW`; the link and URL
  are resources marked `translatable="false"`.
- Copyright appears in the app, `LICENSE` and `README.md`; the app name stays
  `Wattmeter` in every locale.

Verified on device: the footer renders and the link launches the browser.

## Stage 31 implementation (diagnostics export)

- Settings now has an "Export diagnostics" button and a privacy hint. It
  builds a text file in `files/diagnostics/` and opens the system share sheet.
- `Diagnostics` collects the app version/package, `Build` model/device/product/
  release/sdk/display/fingerprint/security patch, battery intent extras,
  `BatteryManager` properties, root status, vendor values, raw battery/USB/
  OPLUS sysfs values, the bq28z610 dmesg line, app settings, session stats and
  service state.
- `RootReader.rawDiagnostics()` deliberately avoids `uevent` (which may carry a
  battery serial) and reads only the named files.
- `DiagnosticsProvider` (`io.github.wattmeter.diagnostics`) serves the file as
  `text/plain` with a read grant; no storage permission is needed.
- No serial numbers, IMEI, Android ID, MAC addresses or session contents.
- Version bumped to 0.2 (versionCode 2); the settings footer now reads the
  package version instead of a hardcoded string.
- Verified: the chooser opens, the file is ~1.5 KB, `app.version=0.2 (2)`,
  vendor values are present and no identifiers were found.
- GitHub issue form `.github/ISSUE_TEMPLATE/device-support.yml` collects the
  model, Android/ROM, root status, symptoms and privacy confirmations; the
  README links to it.


---

## Stage 32 implementation (repository statistics)

- `tools/collect_stats.py` (Python standard library) collects public GitHub
  data: stars, forks, watchers, open issues/PRs, release assets and download
  counts, and commit activity. If `/stats/commit_activity` is still being
  computed, it falls back to counting commits from the commits API into
  Monday-based UTC weeks.
- Writes `docs/stats.json` (weekly snapshots plus current releases/activity),
  `docs/STATS.md`, and self-hosted SVG badges in `docs/badges/` (stars, forks,
  issues, downloads, release). No Shields.io.
- `.github/workflows/stats.yml` runs weekly (Monday 03:00 UTC) and on
  `workflow_dispatch`, uses `GITHUB_TOKEN` with `contents: write`, and commits
  the snapshot to `main/docs` with `[skip ci]`. No PAT and no traffic data.
- `docs/index.html` is a Chart.js dashboard; Chart.js 4.4.9 is vendored at
  `docs/vendor/chart.umd.js` with its MIT license, so there are no external
  requests. It shows downloads, stars/forks, commits per week and releases.
- GitHub Pages is enabled from `main` `/docs` at
  <https://mrtaxi.github.io/wattmeter/>. The personal site
  <https://mrtaxi.github.io/> is served from `mrtaxi/mrtaxi.github.io` and is
  untouched: that repo has no `wattmeter` path, and both the root and the
  project page return 200.
- README has the badge row and links to the dashboard and weekly table.
- Verified: workflow run 46305992410 succeeded and committed the first
  snapshot; the page, `stats.json`, Chart.js and badges are reachable; the
  portfolio root still shows its own page ("Max · DevOps Engineer").

## Stage 33 implementation (unit latch, plausibility filter, diagnostics)

- Root cause of the 4400 W / 2246 W / 226 W spikes: `unitsKnown` was latched
  from the first valid sample. If the service started at low current, it chose
  mA; when the charger was connected and the driver switched to uA (996000),
  the mA factor produced ~4348 W. The 10x drop after unplug (514000 -> 51400)
  produced 2246 -> 226 W without any calibration.
- `PowerEngine` now defaults to uA (the documented Android unit), never latches
  mA from a low sample, confirms uA on `|current| > 20_000`, and re-probes after
  a mode change. Calibration still refines the factor per mode.
- `PowerEngine.MAX_POWER_W = 300`: samples above the limit are kept in the
  calibration window but not shown or recorded. Filters were added in
  `MonitorService`, `SessionLog`, `LiveDischarge`, `SessionStore.load` and
  `RunLoader.read`, so old CSV rows above 300 W no longer reach the charts.
- Diagnostics now includes `[engine]`: computed power/current, both factors,
  calibration flags, unitsKnown, window, raw current/charge/voltage and mode.
  Session summary: newest 5 files, row/mode counts, max-power row, outlier
  count and up to 8 outliers over 300 W. The hint, README and issue template
  now say session data is a summary/outliers, not full contents.
- Synthetic test: low idle samples followed by a 996000 uA charger sample give
  4.35 W, not 4348 W; 51400 uA gives 0.226 W, not 226 W; `plausible()` rejects
  4400/2246 and accepts 226/82.
- A 226 W row is below the 300 W filter; old OnePlus 7 sessions containing that
  value still need manual cleanup (Settings -> Clear now) or remain in charts.
- Version 0.3 (versionCode 3). Verified on the Ace 2 Pro: diagnostics export
  includes engine state and session summaries; service/session flow works.

## Stage 34 implementation (history empty state)

- The History tab no longer says "history appears after the first samples" on
  devices where root is disabled. With root off it now says that health
  history requires root and that SOH, capacity, qmax and cycles come from the
  vendor battery driver; the q1/q2 hint is hidden.
- With root enabled but no samples yet, it says that the app reads vendor
  samples while charging and asks to check that root access is granted.
- Strings added in English, Russian and Ukrainian; the table is unchanged
  when rows exist.
- Version 0.3.1 (versionCode 4). The OnePlus 7 no-root check is pending the
  user's next log.

## ACol probe (2026-11-29)

Read-only check on the Ace 2 Pro for the metrics proposed in the ACol review:

- `battery_rm=2890` mAh and `charge_counter=2890000` uAh agree, so remaining
  mAh/Wh can use `battery_rm` with `charge_counter` as a fallback.
- `bcc_parms` has 19 fields; cell voltages 3969/3963 mV, current 650 (the
  driver's mA basis), temperature 30.2 C. BatteryManager reported 246 at the
  same moment; bcc is a useful cross-check but needs its own unit handling.
- `battery_log_head` on this ROM exposes only `batt_temp`, `charge_type` and
  `mmi_chg`; there is no `batt_qmax`, `fv_mv` or `batt_full`. `charge_type=0`
  while unplugged.
- `GAUGE_TERM_VOLTAGE`, `/proc/device-tree/soc/oplus,mms_gauge` and
  `battery_type` are missing, so the ACol SOH/FCC compensation reversal cannot
  be reproduced on this device. Keep SOH as a vendor estimate and show the
  capacity ratio separately.
- Public `cycle_count=5` versus vendor `battery_cc=1174`; they must be labelled
  separately if both are exposed.
- Charging probe: `usb.online=1`, `usb.voltage_now=8.666 V`,
  `usb.current_now=0` (unreliable), `usb.voltage_max=5 V` (stale),
  `input_current_limit=2 A`. `battery/current_now=-3085` and
  `bcc_parms[8]=-2918` (mA basis), cells 4319/4314 mV, temperature 30.7 C;
  `battery_rm=2922` mAh matches `charge_counter=2922000`.
- `battery_log.charge_type=5` (USB Type-C in the ACol map),
  `fast_chg_type=6`, `usb/type=USB_DCP`, `voocchg_ing=1`,
  `fast_charge=1`. `voocchg_ing` alone is not proof of VOOC; the current UI
  would label this charger "VOOC", which is misleading.

## Stage 35 implementation (gauge metrics and protocol)

- `RootReader` now reads `battery/bcc_parms` (19 fields; cell 1 at 6, cell 2
  at 11, current at 8, temperature at 7), `battery/battery_rm` and
  `battery_log_head/content` for `charge_type`. `Vendor` exposes bcc current,
  temperature, cell voltages, `rmMah` and `chargeType`; `displayCell*()`
  prefers the fresh bcc values and falls back to the dmesg cell sample.
- The Now tab shows remaining charge from `battery_rm` (root only), plus an
  approximate Wh figure using the cell voltage. The public charge counter is
  kept in diagnostics but not displayed: its scale varies (the OnePlus 7
  reported ~1016 mAh at 80 %).
- `ChargeProtocol` maps `charge_type` 1–15 to USB, USB PD, PD PPS, Quick
  Charge, VOOC, SUPERVOOC and UFCS; `voocchg_ing` is no longer treated as
  proof of VOOC. A generic "fast charge" label is used when only that flag is
  available.
- Diagnostics adds bcc current/temperature/cells, `rm_mah`, `charge_type`
  and `battery.remaining_mah`.
- Verified: unplugged `rm_mah=3130` equals `charge_counter/1000` on the Ace 2 Pro; bcc cells
  4065/4064 mV, current 584; `charge_type=0`. The charging probe had
  `charge_type=5`, `fast_chg_type=6` and `voocchg_ing=1`; the UI now shows
  USB instead of a false VOOC.
- Version 0.4 (versionCode 5).

## Stage 36 implementation (persisted calibration)

**Problem.** `PowerEngine` kept its two calibration factors only in memory,
and the service and the activity each create their own engine. After any
service restart (reboot, watchdog, charger plugged in) the first window was
provisional (at least 60–180 s; longer at very low current), and while the app
was open the screen and the notification could show different numbers.

**What changed.**

| File | Change |
|---|---|
| `PowerEngine.java` | `restore()` takes stored factors; `plausibleFactor()` is shared by restore and by calibration, so the accepted range (1e-7 to 0.1 A per raw unit) cannot drift apart |
| `CalibrationStore.java` (new) | reads and writes the two factors in the `settings` preferences as strings, under `factor_charging` and `factor_discharging` (a float is too coarse near 1e-6) |
| `MonitorService.java` | loads the factors in `onCreate`; saves them on the 5 s tick and in `onDestroy` |
| `MainActivity.java` | same: loads in `onCreate`, saves in `onPause` |
| `Notify.java` | the coefficient line shows the window length only after a new window exists, because a restored factor is valid immediately |

**Behaviour now.**

- A device that has never calibrated still shows `≈` and calibrates as before.
- After the first real calibration the factors survive restarts: power is
  shown without `≈` from the first sample, and the notification matches the
  screen.
- Only a calibrated factor is written: an uncalibrated session never replaces
  a good value with a default. A calibrated Activity writes its own real
  measurement on pause as well, and the last writer wins.

**How to check on the device.**

1. Run the monitor until the Now tab shows a coefficient instead of `≈`.
2. Stop the service, or reboot the phone.
3. Start it again: power appears without `≈` right away.
4. Settings -> Export diagnostics: `factor_charging` is about 0.0020 and
   `calibrated_charging=true` from the first sample; `window_s` starts at 0
   and grows.

**Limits.** The stored factor assumes the same raw `CURRENT_NOW` unit as the
session that produced it. That is fixed per device; if a vendor ever changes
it, the first values can be wrong until the next calibration window replaces
the factor (at least 60–180 s; longer at very low current). No new
permissions or dependencies.

- Version 0.5 (versionCode 6).

## Stage 37 implementation (live calibration sync)

**Problem.** 0.5 restored the saved factors only in Activity `onCreate`. If the
Activity was already open when the service saved its first factor, the
Activity's own engine stayed uncalibrated. At low current its four-step window
might never fill, so the `≈` marker stayed until the app was restarted.

**Fix.**

- `PowerEngine.restore()` is idempotent: it fills only a mode that is not
  already calibrated in memory, so an old preference cannot overwrite a fresh
  calibration.
- `CalibrationStore` exposes the `settings` preferences and a factor-key check.
- `MainActivity` registers a `SharedPreferences.OnSharedPreferenceChangeListener`
  in `onResume`, seeds missing factors whenever the service writes one, and
  removes the listener in `onPause`. It calls `render()` immediately so the
  coefficient and the `≈` marker update without waiting for the next tick.
- `onResume` also calls `seed()` as a fallback for factors written while the
  Activity was paused.
- No polling, no local broadcast, no shared `PowerEngine`: the service and the
  Activity keep separate windows and do not add duplicate battery samples.

**Limits.** The screen and notification can still differ slightly in
smoothing/window averages; the calibration factor and the `≈` state are now
shared. A firmware/unit change still requires a new calibration window.

If exact identity between the screen and the notification is required, the
next step is a larger refactor: let the service own the single `PowerEngine`
and publish an immutable state snapshot (power, current, factor, calibrated
flags, window) that the Activity only renders. That removes the second engine
and the remaining smoothing differences, but needs lifecycle/threading work
and a defined fallback when the service is stopped. It is not part of 0.6.

**Verified.** Fresh start on the Ace 2 Pro shows `-1.9 W` and `×2.38` with no
`≈` from the stored factor. The live-listener path is code-reviewed; the
OnePlus 7 test will confirm it while the Activity stays open.

- Version 0.6 (versionCode 7).

## Stage 38 implementation (calibration persistence throttle)

**Problem.** `PowerEngine` recomputes the factor on every sample once the
calibration window is full, so the stored string changed on almost every 5 s
service tick. Each write rewrote the whole `settings` file (the same file holds
the other preferences and the cell sample) and woke the Activity listener,
which called `render()` again. The old `put()` only skipped an identical
string, which almost never happened.

**Fix.**

- `CalibrationStore.put()` writes on the first calibration and afterwards only
  when the factor moved by more than 1 %; a smaller change is not worth a disk
  write and is invisible in the UI.
- `save()` uses the `prefs(c)` helper introduced in 0.6 instead of calling
  `getSharedPreferences` directly.
- The duplicate `seed()` in `Activity.onCreate` is gone; `onResume` already
  seeds and registers the listener.
- The class comment and Stage 36 no longer claim that an Activity session can
  never downgrade a service value: an uncalibrated session writes nothing, but
  a calibrated Activity writes its own real measurement on pause and the last
  writer wins.

- Version 0.6.1 (versionCode 8).

### Mode-specific `≈`

A restored factor only covers the mode that produced it. If the charging
factor has never been saved, the app still shows `≈` while charging until that
mode calibrates. Calibration needs a 60–180 s window (samples older than 180 s
are dropped) **and** four counter steps inside it; at very low current the
counter may not step four times, so the marker can stay until the load rises.
0.6.1 only throttles persistence; it does not create a factor.

The first calibration is written on the next save: within 5 s while the
service is running, or when the Activity is paused / the service stops. A
force-stop before any save can lose it. Later changes are written only when
they exceed 1 %.

## Stage 39 implementation (trusted power rows)

**Problem.** The service writes every plausible sample to the session CSV, but
a mode can still be uncalibrated. On a milliamp device the default 1e-6
under-reports by orders of magnitude, so the first 60–180 s of a session drew a
flat line near zero. On a microamp device the same default is correct, so
filtering by "calibrated" would have erased a valid chart (the OnePlus 7
discharge case).

**Fix.**

- `PowerEngine.isTrusted()` is true when the factor was calibrated for the
  current mode, or when the unit was confirmed by a large raw sample
  (`unitsKnown`) and the default 1:1 microamp factor is still in use.
- `unitsKnown` now means "the microamp unit was confirmed by a sample above
  20 000". `recalibrate()` no longer sets it: a calibration says nothing about
  the other, still uncalibrated mode. On the Ace 2 Pro the uncalibrated
  discharge after a calibrated charge therefore stays untrusted.
- The session CSV gains a trailing `trusted` column (1/0). Rows are still
  written, so the provisional values remain available for support; files from
  older versions have no column and are treated as trusted.
- `SessionStore.load` (before the series start time) and `RunLoader.read` skip
  rows with `trusted=0`; `LiveDischarge` receives only trusted samples.
- Diagnostics: `units_known` is renamed to `unit_by_magnitude`, `trusted` is
  added, and the session summary reports `trusted_rows` / `untrusted_rows`.

**Limits.** The flag assumes the raw unit is stable per device. 0.6.2 trusted
the unit-confirmed default in both directions; a charge pump can scale the
reported charging current, which Stage 40 fixes by trusting the default on
discharge only. Old rows keep any existing artefact because their flag is
unknown.

- Version 0.6.2 (versionCode 9).

## Stage 40 implementation (default unit trusted on discharge only)

**Problem.** Stage 39 trusted the unit-confirmed 1:1 microamp default in both
directions. On a microamp device with a charge pump the reported charging
current can differ from the battery current by the pump ratio, so those rows
were written with `trusted=1` while the screen still showed `≈`: the CSV and
the chart displayed a value that was off until charging calibrated.

**Fix.**

- `isTrusted()` still returns true for a calibrated mode, but the
  unit-confirmed default is accepted only on discharge (`!lastCharging`).
- Discharge has no charge pump between the battery and the gauge, so the 1:1
  default is exact there; a milliamp device still fails the `unitsKnown` test
  and stays untrusted.
- While charging on a microamp device the first rows are written with
  `trusted=0` and skipped by the charts until that mode calibrates, matching
  the `≈` marker. Once the mode calibrates, the stored factor makes later rows
  trusted as before.
- Version 0.6.3 (versionCode 10).

**Verification.** The committed offline test `tools/TrustedTest.java` covers a
fresh engine, microamp defaults, restored and real calibrations in both modes,
the milliamp "calibration does not confirm the unit" regression, the microamp
charge-calibration/discharge case, a mode switch and the 20 000 raw-unit
threshold; all 23 checks pass, and the test runs in CI
(`.github/workflows/test.yml`) on every push. The signed APK was installed
over 0.6.2 on the Ace 2 Pro: versionCode 10, the stored charging factor was
restored unchanged, and calibrated discharge rows still carry `trusted=1`.

The OnePlus 7 clean-state check (data cleared) confirmed the rule. Before the
charging factor calibrated, the engine reported `trusted=false` and wrote 13
`trusted=0` rows; after calibration at 14:01:05 the same session continued
with `trusted=1` rows (21 by 14:02:48) and the engine reported `trusted=true`.
The low-current discharge session kept 19/19 trusted rows with the 1e-6
default; both charts rendered once their trusted SOC span reached 2 %, and the
charge curve started at the calibrated segment without the untrusted shelf.

**Limits.** A charge session that never calibrates (very low current, no four
counter steps in the window) keeps its rows out of the chart. This is
deliberate: on a pump device those rows cannot be proven correct. The live
value still shows `≈`.

## Stage 41 implementation (shared session row parser)

**Problem.** Three readers parsed the same CSV line by hand
(`SessionStore.load`, `SessionStore.diagnostics`, `RunLoader.read`), each with
its own column checks. The `trusted` rule from 0.6.2 lived in three copies, and
the CSV contract could not be tested in CI because those classes need
`android.content.Context`.

**Fix.**

- `SessionRow` (new, no Android dependencies) parses one data row: epoch, SOC,
  absolute power, mode and the `trusted` flag (a missing 11th column means
  trusted). It also owns the header string that `SessionLog` writes.
- `SessionStore.load`, `SessionStore.diagnostics` and `RunLoader.read` use it;
  their loops now only apply the mode, trust, range and plausibility filters.
- `DayTimeline` is unchanged: it needs only time and mode and deliberately
  accepts short rows as time markers.
- `tools/SessionRowTest.java` (16 checks) covers ten columns, `trusted=1/0`,
  extra columns, negative power, short and malformed lines, trimmed fields and
  the header. CI compiles and runs both offline tests.

**Verification.** Both tests pass locally and in CI, and the APK compiles from
the same sources. No behaviour change.

- No version change (still 0.6.3, versionCode 10).

## Stage 42 implementation (series starts at the first plotted row)

**Problem.** `SessionStore.load` set `startMs` from the first trusted row
before applying the 300 W plausibility filter. If that row was an outlier, it
was not plotted but still became the X-axis origin, so the first drawn point
started later than zero and the series looked shifted.

**Fix.**

- `startMs` is now set only after a row passes the mode, trust and
  plausibility filters; the first plotted point is exactly t=0.
- Clean sessions are unchanged. The only changed case is an implausible first
  trusted row.
- Version 0.6.4 (versionCode 11), which also ships the Stage 41 shared
  `SessionRow` parser and its 16 CSV checks.

**Verification.** A local `SessionStore.load` harness writes a trusted 500 W
row followed by 10 W and 20 W rows: the 500 W row is skipped and the first
point is `t=0` at the 10 W row. Both offline suites pass (23 + 16), CI is
green, and the signed APK was installed over 0.6.3 on the Ace 2 Pro
(versionCode 11, factors restored, charts and CSV trusted rows unchanged).
The OnePlus 7 check is pending.

## Stage 43 implementation (chart line breaks at data gaps)

**Problem.** A reboot or a service stop leaves a real no-data interval. The
power bars already skip empty buckets, but the orange level line connected the
last sample before the gap to the first one after it, so a reboot looked like
a continuous measurement.

**Fix.**

- `SparkView` computes a gap limit from the drawn sampling interval and starts
  a new line segment when the time between points exceeds it.
- `ChartGap.threshold()` uses `max(1 min, 3 x median drawn interval)`. A dense
  charge series therefore breaks at a short outage, while a sparse discharge
  series only breaks at a proportionally larger one; the chart's subsampling
  stride is included in the calculation.
- Power bars, the time axis and the CSV are unchanged: missing data is still
  missing, now also on the line.
- Version 0.6.5 (versionCode 12).

**Verification.** `tools/ChartGapTest.java` covers short series, the one-minute
floor, a 1.4 min reboot gap in a dense series, the relative sparse threshold,
stride, duplicate timestamps and null/empty input (12 checks). All three
offline suites pass (23 + 16 + 12); CI runs them. The signed APK was installed
over 0.6.4 on the Ace 2 Pro: versionCode 12, factors restored, both charts
render normally. On the OnePlus 7 the reboot gap now renders as two separate
line segments, with the power bars still empty in the interval.

## Stage 44 implementation (root toggle as a button)

**Problem.** The root switch was the only `CheckBox` above its hint, while the
other settings on the tab are full-width buttons (Export diagnostics, Clear
now, Allow OPLUS autostart). Its label was a static "root", so the state was
visible only from the checkbox mark.

**Fix.**

- The setting is a full-width `Button` whose label shows the state:
  `root: on` / `root: off`, localised in all three resource sets.
- A click flips `Prefs.rootEnabled`, updates the label and keeps the previous
  behaviour: enabling reads vendor values, disabling clears them and redraws.
- `root_toggle` is replaced by `root_on` / `root_off`; the hint below is
  unchanged. The backlog item is closed.
- Version 0.6.6 (versionCode 13).

**Verification.** UI-only change: the three offline suites pass and the APK
compiles. Verified on the Ace 2 Pro: the button spans the card width, the
label flips between `root: on` and `root: off`, and the vendor rows return
after re-enabling. The no-root device uses the same button with `root: off`.

## Stage 45 implementation (discharge logging on by default)

**Problem.** Discharge rows were written to the CSV only when "log discharge to
CSV" was enabled, and it defaulted to off. The discharge chart then lived in RAM
only (`LiveDischarge`, 5000 points) and was lost whenever the process was
killed or restarted; the Charts tab showed the "enable discharge logging"
hint instead of a stored run.

**Fix.**

- `Prefs.logDischarge()` now defaults to `true`. Charging was already recorded
  while plugged; discharge now is too, so the stored run survives a restart and
  follows the retention setting like any session file.
- The checkbox and the empty-state hint are unchanged; turning the option off
  still stops discharge logging immediately.
- The new default also reaches installs that never touched the checkbox: the
  preference is stored only when the user toggles it, so they inherit `true` on
  the next start. An explicit earlier choice is kept.
- Version 0.6.7 (versionCode 14).

**Verification.** Behaviour change only: the three offline suites pass and the
APK compiles. The Ace 2 Pro stores `log_discharge=true` explicitly, so it does
not exercise the inherited default; a fresh-install/no-key check is still
pending. The code default and the explicit-off path are covered by review.

## Stage 46 implementation (chart gap threshold cached)

**Problem.** `SparkView.onDraw` built a `double[n]` of all point times and a gap
array on every draw, while only every `stride`-th point is drawn (n / 400).

**Fix.**

- The threshold is computed once in `setPoints` and cached; `onDraw` only reads
  it. Only the drawn times are collected, so the array is at most ~400 entries.
- `ChartGapTest` checks that the drawn subsequence with stride 1 gives the same
  threshold as the full series with the stride (12 checks).
- No behaviour change; the backlog idea is closed.

- Version 0.6.8 (versionCode 15).

## Stage 47 implementation (chart bucket guard)

**Problem.** `SparkView` clamped only the upper bucket index. A sample whose
time was before the first point (wall clock moved back) produced a negative
index and an `ArrayIndexOutOfBoundsException`. The range also used the first
and last point, so out-of-order samples could land outside the plot.

**Fix.**

- `ChartBucket.index()` maps a time into `[0, buckets - 1]`, clamping both
  ends and normalizing reversed bounds.
- `SparkView` uses the real min/max of the series and calls the helper, so a
  clock change cannot crash the bar loop or draw outside the plot.
- This is part 1 of the time-base fix. CSV throttle, engine window/EMA and the
  live buffer still use wall-clock time; parts 2 and 3 follow.
- Version 0.6.9 (versionCode 16), together with parts 2 and 3.

**Verification.** `tools/ChartBucketTest.java` covers negative and above-range
times, reversed bounds, zero duration, one bucket and normal mapping (13
checks). CI runs it with the other offline suites. The time-base test build
(0.6.8, same versionCode) was installed on the Ace 2 Pro: charts, CSV and
service are normal; the clock-rollback path is covered by unit tests. It ships
in 0.6.9 (versionCode 16).

## Stage 48 implementation (monotonic sample time)

**Problem.** Every interval used `Snapshot.timeMs`, a wall-clock value. Moving
the clock back made EMA `dt` negative, kept stale samples in the calibration
window, skipped CSV rows in the 1.5 s throttle, and could put live chart points
before the series start.

**Fix.**

- `Snapshot` now carries `timeMs` (epoch) and `elapsedMs` (monotonic).
  `MonitorService` and `MainActivity` pass `SystemClock.elapsedRealtime()`;
  the old constructor remains as a test fallback (`elapsedMs = timeMs`).
- `PowerEngine` uses `elapsedMs` for EMA, window expiry, `getWindowSeconds`
  and calibration; `hasSample` replaces the `lastMs == 0` sentinel.
- `SessionLog` throttles on elapsed time but keeps epoch in the CSV.
- `LiveDischarge` uses elapsed time for the chart X axis and keeps the epoch
  for merging.
- Stored CSV/run merging still uses epoch; part 3 covers it.
- Version 0.6.9 (versionCode 16).

**Verification.** `ClockRollbackTest` covers a 100 s wall-clock rollback with a
forward elapsed window, calibration with a backwards epoch, a zero elapsed
sample, and both constructors (12 checks). All five offline suites pass
(23 + 16 + 12 + 13 + 12); CI runs them. The signed 0.6.8 time-base test build
was installed on the Ace 2 Pro after the normal-session check; it ships as
0.6.9.

## Stage 49 implementation (stored session time normalization)

**Problem.** `SessionStore.load` built points in file order. After a wall-clock
rollback, a later row could carry an earlier epoch, so `Point.t` went negative
or out of order. `RunLoader` already sorted rows; the fallback reader did not.

**Fix.**

- `SessionRow` is comparable by epoch; `SessionStore.load` collects the accepted
  rows, sorts them, then builds the series. `Point.t` is non-negative and
  monotonic; the chart bucket guard from Stage 47 is the second line of defence.
- `RunLoader` already sorted; the live merge only appends points whose epoch is
  after the last stored point, so a rollback leaves them out instead of
  producing a negative point.
- This is part 3 of the time-base fix; version 0.6.9 (versionCode 16) is the
  single release for parts 1–3.
- Broader run-boundary handling (High #3) remains separate.

**Verification.** `SessionRowTest` adds a sort check (19 checks); the local
`SessionStore.load` harness feeds out-of-order epochs and gets t=0,1,2; all five
suites pass (23 + 19 + 12 + 13 + 12); CI runs them; the signed 0.6.8 time-base
test build was installed on the Ace 2 Pro with normal charts, CSV and service.
The clock-rollback path itself is unit/local tested; it ships in 0.6.9.

## Stage 50 implementation (cell sample age)

**Problem.** The root script printed `cells` before `uptime`, and `parseCells`
computed the age immediately. `uptimeSec` was still -1, so `ageSec` stayed -1
and the saved `sampleMs` became `now`; an old dmesg sample looked fresh.

**Fix.**

- `parseCells` stores the dmesg timestamp in `Vendor.cellsTs` and no longer
  computes the age; the padded dmesg form `[ 9423.120514]` is parsed too.
- After the whole output is parsed, `ageSec = CellAge.seconds(uptimeSec,
  cellsTs)`, independent of line order.
- If the age is unknown, `sampleMs` is 0 rather than `now`, so the card does
  not claim a fresh sample.
- Shipped in 0.6.10 (versionCode 17).

**Verification.** `CellAgeTest` covers valid, fractional, missing-uptime,
missing-timestamp, future and zero age, plus padded/unpadded dmesg timestamps
(9 checks). All six offline suites pass (23 + 19 + 12 + 13 + 12 + 9 = 88); CI
runs them. On the Ace 2 Pro test build the vendor diagnostics reported
`sample_age_s=4474` and the cards showed “1,3 ч назад”, so an old dmesg sample
is no longer presented as fresh.

## Stage 51 implementation (diagnostics respects root OFF)

**Problem.** `Diagnostics` called `RootReader.canRoot()` and `RootReader.read()`
regardless of `Prefs.rootEnabled`, so exporting a report with root switched off
still triggered `su` and collected vendor values.

**Fix.**

- The report checks `rootEnabled` first; only then it probes `su` and appends
  the `[vendor]` block.
- With root off it writes `root.su_available=not checked (root off)` and does
  not touch `su`. Autostart and watchdog settings are unchanged; service-side
  root polling remains part of the broader root-state work (#8).
- Shipped in 0.6.10 (versionCode 17).

**Verification.** On the Ace 2 Pro test build, exporting with root OFF produced
`root.app_enabled=false`, `root.su_available=not checked (root off)` and no
`[vendor]` block; with root ON it produced `[vendor]` and the expected values.
All six offline suites pass (88 checks); the signed test build compiles.

## Stage 52 implementation (session row validation)

**Problem.** `SessionRow.parse` used `split(",")`, which drops a trailing empty
field. A malformed new row with an empty `trusted` column could therefore look
like a legacy row and be trusted. Charging/plugged flags, SOC and non-finite
power were not validated either.

**Fix.**

- `split(",", -1)` keeps a trailing empty trusted column.
- The readers inspect the header with `SessionRow.hasTrustedHeader()` and pass
  the flag; a ten-column legacy row is trusted, a new row must have 11 columns.
- New rows require the trusted flag to be exactly 0/1, both flags 0/1, SOC
  0–100, epoch > 0 and finite power. Malformed rows return null and are
  skipped; old ten-column rows keep their trusted default.
- Shipped in 0.6.10 (versionCode 17).

**Verification.** `SessionRowTest` covers legacy/new headers, empty trusted,
bad charging/plugged flags, bad SOC, NaN power, sorting and the existing CSV
contract (26 checks). All six offline suites pass (23 + 26 + 12 + 13 + 12 + 9);
CI runs them. The signed test build was installed on the Ace 2 Pro; charts and
CSV render from the 11-column header, while the legacy 10-column path stays
unit-tested.

## Stage 53 implementation (SessionLog naming and failure handling)

**Problem.** Session files used a seconds-resolution name and append mode, so
two starts in the same second could share a file and write a second header.
Write/flush failures were swallowed while the handle stayed open.

**Fix.**

- The name includes milliseconds; an existing path gets a numeric suffix.
- The file is opened truncating, so it has exactly one header.
- A start failure closes and deletes the partial file. A write/flush failure
  closes the handle, clears the active marker and lets `MonitorService` open a
  fresh session on the next sample.
- Stop clears the handle first and attempts close even after a failed flush.
- Shipped in 0.6.10 (versionCode 17).

**Verification.** On the Ace 2 Pro test build the new session was
`session-20261201-150906-527.csv` with exactly one header; charts and CSV
rendered normally. All six offline suites pass (95 checks); CI is green.

## Stage 54 implementation (display without charge counter)

**Problem.** `Snapshot.valid()` required `CHARGE_COUNTER`. A device that does
not expose the counter was ignored entirely, so even the provisional power
from current and voltage stayed hidden.

**Fix.**

- `Snapshot.valid()` now covers voltage and current only;
  `hasChargeCounter()` is a separate check.
- `PowerEngine` always computes and smooths power, so the provisional value is
  shown. Only counter-bearing samples enter the calibration window; a missing
  counter clears the window and the average, so stale samples cannot
  calibrate later.
- The CSV keeps the raw `Integer.MIN_VALUE` sentinel; the format is unchanged.
- Shipped in 0.6.10 (versionCode 17).

**Verification.** `MissingCounterTest` covers display without a counter, the
trusted default, an empty calibration window, a counter sample after a
counter-less gap and clearing the window when the counter disappears
(12 checks). All seven offline suites pass
(23 + 26 + 12 + 13 + 12 + 9 + 12 = 107); CI runs them. The Ace 2 Pro exposes
a counter, so its UI is unchanged; the missing-counter path is unit-tested.

## Stage 55 implementation (charging job and direct boot start)

**Problem.** Android 8+ does not deliver manifest `ACTION_POWER_CONNECTED` to a
background app. A clean OnePlus 7 API 29 test (Stop, watchdog off, 29 minutes
idle, cable plugged) left the service stopped. Boot is different:
`BOOT_COMPLETED` is exempt, but the no-root receiver only posted a prompt.

**Fix.**

- `ChargingJob` is a persisted `JobScheduler` job with
  `setRequiresCharging(true)`. When `power_start` is on and the service is
  stopped, it starts `MonitorService`, which is a normal foreground service
  with the monitor notification. It ignores `want_running` by design: the
  checkbox means "start on charger" even after a manual Stop.
- The job is scheduled on service destroy, on the power-start toggle and when
  the Activity resumes with the service stopped; turning the checkbox off
  cancels it.
- `BootReceiver` tries a direct `startForegroundService` first (the
  `BOOT_COMPLETED` exemption), then a root fallback, then the notification
  prompt.
- `PowerReceiver` remains the foreground/recent best-effort path.
- Shipped in 0.6.10 (versionCode 17).

**Verification.** On the Ace 2 Pro the job appeared in `dumpsys jobscheduler`
as job 1002 with `CHARGING` and `PERSISTED`. After Stop and a simulated AC
connection the service started, the monitor notification (id 1) appeared,
`last_service_start` updated and `last_watchdog` stayed unchanged. On the
OnePlus 7 API 29 the job started at 18:58:34, about 3m43 after the cable; the
monitor notification appeared and the charge session was trusted. On the
OnePlus 7 a reboot also restored the monitor; the immediate start is consistent
with the direct `BootReceiver` foreground start, though the persisted watchdog
is an alternative path and was not isolated.

## Stage 56 implementation (charging-job diagnostics)

**Problem.** On the OnePlus 7 the 0.6.10 charging job did not start the service,
but the diagnostics could not distinguish "job not scheduled", "job pending but
deferred", and "job ran but the foreground start failed".

**Fix.**

- `ChargingJob` records `last_charging_job` and `last_charging_result`
  (`never`, `power_off`, `alive`, `started`, `failed`) in preferences.
- Diagnostics gains a `[jobs]` block: `charging_pending`, `watchdog_pending`,
  `battery_optimization_ignored`, `app_standby_bucket` (API 28+),
  `last_charging_run` and `last_charging_result`.
- No behaviour change; version 0.6.11 (versionCode 18).

**Verification.** On the Ace the `[jobs]` block showed
`charging_pending=true`, `watchdog_pending=false`,
`battery_optimization_ignored=true`, `app_standby_bucket=5` and
`last_charging_result=never` immediately after install. On the OnePlus 7 the
same block later showed `charging_pending=false`,
`last_charging_result=started`, and the service was alive; the job had simply
been batched for ~3m43.

## Stage 57 implementation (faster charging job)

**Problem.** The OnePlus 7 API 29 charging job started about 3m43 after the
cable. That is normal JobScheduler batching, but it makes the charger setting
feel slow.

**Fix.**

- The charging job uses `JobInfo.PRIORITY_HIGH`.
- When the app is stopped while unplugged, the job gets a two-minute
  `setOverrideDeadline`, so the first check cannot be left to normal batching.
  If the deadline fires before the cable is inserted, the job records
  `not_plugged` and reschedules a charging-only job instead of polling every
  two minutes.
- `ensure()` replaces an older slow job when the service stops or the Activity
  resumes, so the next stop gets the short deadline.
- Shipped in 0.6.12 (versionCode 19).

**Verification.** `dumpsys jobscheduler` on the Ace shows the job with
`Priority: 400 [HIGH]` and `Max execution delay: +2m0s0ms`; the service and
notification still start. On the OnePlus 7 the job started at 19:14:08 with
`last_charging_result=started`; the monitor notification was already present
when the shade was opened, so the charger start is now near-instant in the
normal Stop-then-plug scenario.

## Stage 58 implementation (unsigned Android smoke build)

**Problem.** CI compiled and ran the pure-Java tests, but it never exercised
the Android half of the build: resource linking, `javac` against `android.jar`,
D8, packaging and manifest badging. The release build also required the signing
password before it could even start, which makes a CI smoke build impossible
without exposing a release secret.

**Fix.**

- `build.sh` accepts `SKIP_SIGN=1`. In that mode the keystore and `KS_PASS` are
  optional and the script stops after packaging, copying the unsigned base APK
  to `build/wattmeter-$VERSION_NAME-unsigned.apk`.
- The signed path is unchanged: it still checks the keystore and `KS_PASS`,
  signs with `apksigner` and prints the certificate.
- A new `android-smoke` CI job installs `platforms;android-34` and
  `build-tools;34.0.0`, points `ANDROID_JAR` and `R8_JAR` at the pinned SDK
  files (`android.jar` and `build-tools/34.0.0/lib/d8.jar`), and runs
  `SKIP_SIGN=1 bash build.sh`.
- The smoke job checks that `classes.dex` is present, that the APK has no
  `META-INF` signature block and does not verify with `apksigner`, and that
  `aapt2 dump badging` reports package `io.github.wattmeter` with the version
  code and name from `AndroidManifest.xml`.
- No version bump.

**Verification.** Locally, `SKIP_SIGN=1 bash build.sh` produced a 101 KB
unsigned APK with `classes.dex`, no signature block, and badging
`io.github.wattmeter 0.6.12 (19)`; the signed path still produced a V3-signed
APK with the same certificate. The `android-smoke` job passed on 2026-12-01
(run 46714854768) in 24 seconds with the same badging. This closes the unsigned
smoke-build part of review #12; reproducible signing (fixed zip timestamps,
two-build comparison) and zipalign verification are still open.

## Stage 59 implementation (serialized cell history writes)

**Problem.** The activity's vendor reader and the service's vendor poll both
called `CellsHistory.record`. That method read the last row, decided whether to
append, and migrated old files by truncating and rewriting them. Two workers
could both append the same change, and a migration could erase a row appended
by the other worker.

**Fix.**

- File parsing and appending moved to `CellsHistoryFile`, a pure Java class
  with no Android types; `CellsHistory` is now a thin Android wrapper.
- One static lock serializes `record` and `load`, covering both workers in the
  app process.
- The truncating migration was removed. Old five-column files remain readable,
  new rows add the cycles column, and the reader accepts both layouts.
- If a crash left the last line without a newline, the next append starts on a
  fresh line so the truncated line stays ignored.
- No version bump.

**Verification.** `CellsHistoryTest` adds 27 checks: header and row layout,
duplicate throttle, old five-column file compatibility, newest-first loading
and the row limit, a crash-truncated line followed by a valid append, and six
concurrent writers producing 240 rows with no losses or duplicates. The real
`cells.csv` from the Ace 2 Pro (six rows, new layout) parsed correctly. CI
compiles the Android wrapper, runs all eight suites, and passed on 2026-12-01
(run 46718479948). After installing 0.6.13 on the Ace 2 Pro, the History screen
showed all six stored rows with the newest sample (`30.11 21:21`, cycles 1175)
and the existing data was preserved.

## Stage 60 implementation (timeline ordering and retention serialization)

**Problem.** `DayTimeline` iterated `listFiles()` in directory order and merged
segments in that order. An older file after a newer one produced a negative
gap, and merging could move a segment end backwards. `Retention` snapshotted
the active file and cutoff before deleting: a manual purge could delete a
session that started after the snapshot, and a cleanup queued before the user
selected "forever" could still apply the old rule. Session creation and
deletion were not serialized.

**Fix.**

- The timeline core moved to `DayTimelineBuilder`, a pure Java class.
- `merge` sorts by start and end before merging, and a same-mode merge uses
  `max(last.end, s.end)`, so an end can never move backwards.
- `SessionLog.FILE_LOCK` serializes session creation and close with retention
  deletion. Both sides run in the same process.
- `Retention.deleteByPolicy` reads the current retention setting while holding
  the lock, returns immediately for "keep forever", and re-checks the setting
  during the loop so a mid-run policy change stops the old rule. The manual
  settings path uses the same method. `cleanAllButCurrent` deletes under the
  lock, so a newly started session cannot be removed.
- No version bump.

**Verification.** `DayTimelineTest` adds 17 checks: unsorted input, merge-end
growth, mode and gap splits, file order, blip filtering and a missing
directory. All nine offline suites pass (151 checks); the signed development
APK compiles. CI passed on 2026-12-01 (run 46723110640; the policy-recheck
follow-up `b1cd037` also passed). On 0.6.14 the Charts ribbon drew the real
24 h segments left-to-right, and Settings showed retention 30 days, 77
sessions and 513 KB, oldest 19.11.2026. The destructive purge was not run to
preserve session data; its lock and policy path are covered by review and CI.

## Stage 61 implementation (backup policy and diagnostics preview)

**Problem.** Auto Backup was enabled implicitly: it could upload and restore
`settings.xml` (including the device-specific calibration factors), session
CSVs, cell history and diagnostics reports. On Android 12+ some vendors can
keep device-to-device transfer enabled even when `allowBackup` is false. The
diagnostics report appended a raw vendor `dmesg` line, wrote reports into
backed-up `files/`, never cleaned them and opened the share sheet without a
preview; the "no serial numbers" promise was not defensible for a free-form
vendor log.

**Fix.**

- The manifest sets `allowBackup="false"` and points to `backup_rules.xml` and
  `data_extraction_rules.xml`. Both exclude every private domain from cloud
  backup and device-to-device transfer.
- The default diagnostics report no longer contains raw `dmesg`; only the
  allowlisted sysfs files and parsed vendor values remain. The raw line is
  available as an explicit option from `RootReader.Vendor.cellsLine`.
- The report is shown in an editable preview. A raw-dmesg checkbox appends the
  vendor line on request, and Share stays disabled until the user confirms the
  final text contains no identifier. Any edit resets the confirmation.
- Reports are written to `getNoBackupFilesDir()/diagnostics`, the filename has
  millisecond precision, legacy `files/diagnostics` reports are removed and
  no-backup reports older than one day are pruned. `DiagnosticsProvider` reads
  from the new directory; both providers remain closed and read-only.
- README and the three diagnostics hint strings now describe the preview and
  no longer promise that a raw vendor log cannot contain a serial.
- No version bump.

**Verification.** All nine offline suites pass (151 checks); the signed
`0.6.15-dev` APK builds (120,360 bytes, SHA-256
`21f6d264cedd0a22851079e8451f0d1c5f1242a2425f139048685b2d4eda6686`).
`aapt2 dump xmltree` shows `allowBackup=false`,
`fullBackupContent` and `dataExtractionRules`; the Android smoke job checks
those attributes and the two XML resources and passed on 2026-12-01 (run
46731704888). On the Ace 2 Pro with 0.6.15 the editable preview appeared,
Share stayed disabled until confirmation, editing the text reset the
confirmation, and Cancel created no file. The default shared report had no
`[dmesg]`; enabling the raw option appended the vendor line and required a new
confirmation. The 12 legacy `files/diagnostics` reports were removed on app
start; new reports are written to `no_backup/diagnostics` with millisecond
names.

## Stage 62 implementation (bounded root commands and watchdog worker)

**Problem.** `WatchdogJob.onStartJob` ran on the main thread. Its direct
foreground start is fast, but the root fallback called `su` synchronously, so
a Magisk prompt or a hung `su` could block the main thread into an ANR. The
boot and charger receivers already used workers and `goAsync`, but
`goAsync` does not extend the broadcast deadline; `RootReader.exec` waited for
stdout EOF before an unbounded `waitFor`, grew without an output limit and
accepted output with any exit code.

**Fix.**

- New pure `CommandRunner` runs one external command with a hard process
  deadline, a reader thread, `destroyForcibly` on timeout, merged stderr, a
  64 KB / 500 line output cap and an exit code. Callers must be off the main
  thread.
- `RootReader.exec` uses it and enforces one total deadline across the `su`
  candidates. Quick root checks and starts use 2.5 s; vendor and raw reads use
  5 s. A timeout or nonzero exit is an error.
- `WatchdogJob.onStartJob` only checks preferences and starts a worker; it
  returns `true` and calls `jobFinished` in `finally`. The direct foreground
  start is still tried first, and the root fallback is time-bounded.
- `BootReceiver` and `PowerReceiver` keep `goAsync` and their worker, but the
  root fallback is now bounded and `pending.finish()` remains in `finally`.
- `CommandRunnerTest` adds 25 checks; the ten suites now total 176.
- No version bump.

**Verification.** The new test covers normal output, stderr merging, empty and
over-cap output, nonzero exit, a missing command and a command that outlives
its timeout. The signed `0.6.16-dev` APK builds (120,360 bytes, SHA-256
`c3d733e2fe623c8b49494e68f39969f5495f8414041aeb5b91056505de0f9829`).
CI passed on 2026-12-01 (runs 46742353695, 46742657071 and 46743074451,
including the interrupt and monotonic-deadline follow-ups). On 0.6.16 the
vendor card still showed SOH/qmax. With the service stopped and
`want_running=true`, a forced `WatchdogJob` (job 1001) started the service in
about 2 s, updated `last_watchdog` and `last_service_start`, left the periodic
job pending for its next interval, and produced no ANR. The hung-`su` path is
covered by `CommandRunnerTest`.

## Stage 63 implementation (root toggle preflight and friendly errors)

**Problem.** On a non-rooted OnePlus 7, tapping the root button immediately
set `root_vendor=true` and started a vendor read. Every `su` candidate failed;
the last `IOException` (`Cannot run program "/system/xbin/su" ...`) was stored
in `Vendor.error` and rendered verbatim on the Now tab as "no data (...)".
The button stayed on even though root was absent.

**Fix.**

- `RootReader.canRootInteractive()` uses a 30 s interactive deadline, enough
  for the default 10 s Magisk prompt plus margin. Background `canRoot()` keeps
  its 2.5 s deadline, and regular vendor reads keep 5 s.
- The Settings root button now preflights before enabling: the preference
  stays off, the button shows `root: checking…`, a conditional hint asks the
  user to confirm the root request, and a worker calls
  `canRootInteractive()`.
- On success the preference is enabled and the vendor read starts. On failure
  or timeout it stays off, the button returns to `root: off`, and a dialog
  explains that root was not found and that extended battery information needs
  it.
- The Now tab no longer prints `Vendor.error`; it shows a localized neutral
  message. The raw error remains available in diagnostics.
- `vendorRequest` invalidates a vendor read that finishes after root was
  switched off or after a newer read started.
- English, Russian and Ukrainian strings added; no version bump.

**Verification.** All ten offline suites pass (176 checks). The signed
`0.6.17-dev` APK builds (124,456 bytes, SHA-256
`2eb9a5ba83632d75a41a25f84dea48b0c4b42c4a2a1079e71ff2d8f9f64ff7bc`). On the
rooted Ace 2 Pro, root off/on went through the preflight, returned to
`root: on`, showed vendor data and no error dialog. CI passed on 2026-12-01
(run 46748740607); the same path passed again on the 0.6.17 release build.
On the non-rooted OnePlus 7, 0.6.17 showed the checking state, kept root off
and displayed the "Root unavailable" dialog; the raw `su` exception no longer
appears on the Now tab.

## Stage 64 implementation (discharge always recorded)

**Problem.** Discharge logging was optional. When it was off, the session file
was closed on unplug and contained charge rows only, so the chart had to merge
charge runs across unplug/replug cycles; the empty state also depended on the
checkbox. The option added a second data model and a second service branch for
no practical storage benefit.

**Fix.**

- `MonitorService` always keeps one session open while the service runs. It
  still starts a fresh file on every plug event and on service start, and
  `onDestroy` still closes it.
- `Prefs.logDischarge`, the `log_discharge` preference, the settings checkbox
  and the `discharge_logging_hint` string are removed. Retention and manual
  clearing remain.
- Diagnostics reports `discharge_logging=always`; the support report no longer
  reads the removed preference.
- Existing installs that stored `log_discharge=false` now record discharge;
  the stale key is ignored. The behavior change is noted in the release notes.

**Verification.** All ten offline suites pass (176 checks). The signed
`0.6.18` APK (120,360 bytes, SHA-256
`dae6d40f0d83b7805cab824692977398347cc7c04f1949ceda1a2c9156a4bdc4`)
verifies V3 with the same certificate as 0.6.17 and installs over it. On the
Ace 2 Pro the settings screen no longer shows the discharge checkbox, the
retention and clear controls remain, the service restarted at 02:11, and the
new session file contains a discharge row (`-0.78 W`, SOC 58, trusted). The
charge chart still shows the 26–100 % run (38.9 min) and the discharge chart
continued the same unplugged run (58–100 %, 6.2 h) across the install gap.

## Stage 65 implementation (chart run boundaries and live merge)

**Problem.** `RunLoader` filtered `trusted` and plausible rows before finding
mode boundaries, so untrusted rows of the other mode could not break a run.
It selected the mode by `charging`, so a plugged-but-not-charging row looked
like discharge. It did not distinguish a continuous run from a new run when
appending live points, and `SessionStore.latestWith` could bypass the
boundary logic when no charge run was found.

**Fix.**

- New pure `RunBuilder` (`RunBuilderTest` offline). A run is a continuous
  `plugged` block; session files are logging artifacts and are **not** run
  boundaries. Boundaries use every parsed row, including untrusted and
  implausible ones.
- Charge runs split only on a gap longer than 30 minutes while still plugged
  (a force-stop/reboot safety). Discharge runs do not split on time gaps:
  Doze pauses are normal and are left to `ChartGap`.
- The chart points are built after the boundaries: charge plots
  `charging=true`, discharge plots `plugged=false`; `trusted` and
  `PowerEngine.plausible` filter only the points.
- Selection keeps the latest run with a SOC span of at least 2 points and at
  least 2 plotted points; if none qualifies, it falls back to the latest run
  with at least 2 points.
- `SessionRow` now exposes `plugged`. `RunLoader.Result` carries `points`,
  `plugged`, `lastFile` and `lastEpochMs`.
- `MainActivity` appends live points only when the selected run is a
  discharge, `lastFile` matches `SessionLog.activeFile()` and the live point
  is newer. Otherwise the stored run is shown without live points; live is
  shown alone only when no stored run exists.
- `SessionStore.latestWith` is removed.
- No changes to `PowerEngine`, calibration, the notification or the CSV
  format.

**Verification.** Eleven offline suites pass (234 checks). The real Ace
sessions through `RunBuilder` select the charge run 26-100 % across 3 files
(907 points) and the discharge run 100-62 % across 15 files (601 points), the
same runs the current charts show. On the Ace 2 Pro, signed `0.6.19`
(124,456 bytes, SHA-256
`3d8c8cf522d53f4a4de5d3c3bc0c50807ce8b4bf7701d8683588b6dc90ffff8e`)
installs over `0.6.18` with the same certificate. After the install the charge
chart still shows 26-100 % / 38.9 min, the discharge chart continues
100-52 % / 6.7 h across the gap, the service and notification run, and the new
session writes discharge rows. The file-boundary and live-append behaviour is
covered by `RunBuilderTest`.

## Stage 66 implementation (reproducible, aligned, v3-only APK)

**Problem.** Two 0.6.18 builds from the same APK inputs produced different
SHA-256 while every entry's data was identical. `classes.dex` and the v1
`META-INF` files carried the build/sign wall-clock time; the v2/v3 signing
block covers those ZIP timestamps, so the signature and the whole-file hash
changed. Stored resources were also not 4-byte aligned, and the release
toolchain was not pinned.

**Fix.**

- `classes.dex` is written with a fixed 1980-01-01 ZIP timestamp and fixed
  attributes.
- New `tools/align_apk.py` rewrites the APK before signing with fixed
  timestamps and the standard zipalign extra field (`0xD935`); stored entries
  are 4-byte aligned.
- `apksigner` signs v2/v3 only (`--v1-signing-enabled false`,
  `--v4-signing-enabled false`); minSdk 29 supports v3. The APK has no
  `META-INF` signature files.
- `build.sh` prints the aapt2/apksigner/Java versions and the android.jar/r8
  hashes; optional `ANDROID_JAR_SHA256`/`R8_SHA256` checks pin the inputs.
- CI adds `zipalign -c -v 4`, an unsigned two-build hash comparison and a
  signed two-build comparison using a temporary RSA test key. The release
  key is not needed for the reproducibility check.
- Version 0.6.20 (versionCode 27).

**Verification.** Two clean signed 0.6.20 builds are byte-identical:
120,190 bytes, SHA-256
`f3cfc40359bce9206c30f916c26db317b61be5fe95b5e0cfb70e1502f05ae0aa`.
Two unsigned builds are also identical (`097a9346...`). All six stored
entries are 4-byte aligned; `apksigner verify --verbose` reports v3 only with
the existing certificate. The APK installs over 0.6.19 on the Ace 2 Pro; the
service, notification, charts and CSV data are unchanged. CI run 46793745276
is green: `zipalign -c -v 4` passes, two unsigned builds match
(`370f9aed...`), and two signed builds with a temporary RSA test key match
(`008c02b7...`). The CI uses a different pinned toolchain, so its hashes
differ from the local release; each toolchain is internally reproducible.

## Stage 67 implementation (low UI: cached drawing and TalkBack)

**Problem.** `SparkView.onDraw` rebuilt bucket arrays and formatted axis
labels on every frame; `HistoryTable.onDraw` allocated a `float[]`, a rounded
`Path`, a `String[]` and formatted every row on every frame. Both used `dp`
for text, so the system font scale was ignored. Both are Canvas views with
no accessible text equivalent.

**Fix.**

- Pure helpers with offline tests: `SparkSeries` (bucket average/peak),
  `SparkScale` (ceiling/labels), `SparkAxis` (time step/labels),
  `HistoryCells` (row strings), `HistoryLayout` (row height and column
  fitting), `ChartSummary` (SOC range for TalkBack).
- `SparkView` caches buckets, peak, labels, geometry and the level path;
  `onDraw` only draws cached data. Text uses `sp`; margins adapt to the
  measured labels.
- `HistoryTable` caches column positions, the rounded clip and the formatted
  rows; column widths follow the measured content and the text shrinks only
  when the full table would not fit. Text uses `sp`; row height follows the
  font metrics.
- Localized TalkBack summaries in EN/RU/UK: `chart_summary` for
  `SparkView` and `history_summary` for `HistoryTable`; both views are
  focusable and update `contentDescription` when data changes.
- No changes to `PowerEngine`, CSV, notification or calibration.

**Verification.** Seventeen offline suites pass (339 checks); CI run
46801531650 is green. Two clean signed 0.6.21 builds are byte-identical:
124,289 bytes, SHA-256
`70ebe81b86dd7ec022a856dcf16b65e7039036457ddc6c8144b81e921f96c6e7`.
The APK installs over 0.6.20 on the Ace 2 Pro; charts and the history table
render without clipping at font scale 0.9, 1.3 and 2.0, and the accessibility
tree reports localized summaries such as
`Графік: 26–100 %, 38,9 хв, пік 50,2 Вт` and
`Історія, записів: 8; остання ...`. The generic Now-tab/bottom-nav layout
still wraps at font scale 2.0; that is outside this review item and remains a
separate UI follow-up.

## Stage 68 implementation (generic font-scale layout)

**Problem.** At a large system font scale the Now-tab label/value rows
wrapped mid-column and the bottom navigation put long labels on two lines.
The chart and history table were already fixed in Stage 67; this is the
remaining app-level layout follow-up.

**Fix.**

- New pure `NowRows` helper. Below a font scale of 1.2 the label and value
  keep the aligned `%-13s` line; at 1.2 and above the value moves to its own
  line, so long localized labels and values cannot collide.
- Tab labels are single-line with an ellipsis fallback and auto-size between
  8 and 13 sp. `налаштування` shrinks or ellipsizes instead of wrapping.
- Settings and dialogs keep their normal wrapping; no fixed-width label
  columns remain on the Now tab.
- No changes to `PowerEngine`, CSV, notification, calibration or the run
  logic.
- Version 0.6.22 (versionCode 29).

**Verification.** Eighteen offline suites pass (342 checks); CI run
46850490314 is green. Two clean signed 0.6.22 builds are byte-identical:
124,287 bytes, SHA-256
`bd7bddebe4e2958e37834b8a5ef892512fac3eaa46c3b5d6e8d09c6f1cd1751f`.
The APK installs over 0.6.21 on the Ace 2 Pro. At font scale 0.9 the Now tab
keeps aligned rows and the full tab labels; at 1.3 and 2.0 the rows stack,
the tab bar stays single-line (the settings label ellipsizes), and settings
wrap without clipping. Charts and history are unchanged from 0.6.21.

## Stage 69 implementation (history CSV export)

**Problem.** The History tab showed only the 100 newest vendor cell samples
(newest first) and had no way to get the full history off the phone. The
Charts-tab CSV share exports only the latest session.

**Fix.**

- New pure `HistoryCsv` formats the complete `files/history/cells.csv`
  oldest to newest with header
  `time_iso,epoch_ms,qmax1_mah,qmax2_mah,sum_mah,fcc_mah,soh_pct,cycles`.
  `time_iso` is local ISO 8601 with UTC offset
  (`yyyy-MM-dd'T'HH:mm:ssXXX`); `epoch_ms` keeps the exact timestamp;
  `sum_mah` is qmax1+qmax2; legacy rows without cycles export an empty
  cycles field.
- `CellsHistoryFile.loadAll()` returns all rows in append order; the existing
  `load(f, limit)` keeps the newest-first table behavior unchanged.
- The History tab adds a `Share history CSV` button after the table. It is
  disabled for empty history and re-checks emptiness on the worker before
  writing, so no empty file is created.
- A background worker snapshots all rows to
  `no_backup/history-export/wattmeter-history-YYYYMMDD-HHMMSS-SSS.csv`.
  `HistoryCsvProvider` (`io.github.wattmeter.historycsv`, not exported,
  read-only, URI read grant) serves it to the system `ACTION_SEND` chooser
  with `text/csv`; no storage permission and no SAF picker.
- Export snapshots older than 24 h are cleaned on app start alongside
  diagnostics.
- No changes to the stored `cells.csv`, power calculation, calibration,
  session runs or notification.
- Version 0.6.23 (versionCode 30).

**Verification.** Nineteen offline suites pass (361 checks); CI run
50658325842 is green. Two clean signed 0.6.23 builds are byte-identical:
128,382 bytes, SHA-256
`6eb10cb0b92e8916e15975af5fa37d82b272f96e73e955f8596a6a883b3e0a00`.
The APK installs over 0.6.22 on the Ace 2 Pro. The History tab shows the
existing table and the new share button; the share sheet shows
`wattmeter-history-20261220-183919-039.csv`. The snapshot contained all 81
existing history rows (82 lines including the header), oldest first,
matching the stored file; no crashes in logcat. Same signing key.

## Stage 70 implementation (history CSV diagnostic metadata)

**Problem.** The full history export included the values that triggered a
history row, but not the age or source timestamp of the kernel-log sample, nor
the device's design capacity. Those fields are needed to distinguish a fresh
`qmax` anomaly from a stale or transient vendor sample. The visible History
table should remain unchanged.

**Fix.**

- When the existing history policy appends a row, also persist
  `sample_age_s`, the source `dmesg` timestamp as `dmesg_uptime_ms`, and
  `design_mah`. This does not add polls or change the current duplicate
  suppression policy.
- The internal history reader remains compatible with five- and six-column
  files. On the first new row, recognized legacy headers are upgraded through
  a same-directory temporary file; historical values are preserved and their
  unavailable diagnostic fields remain empty on export.
- The friendly History CSV adds `sample_age_s,dmesg_uptime_ms,design_mah`.
  `time_iso`/`epoch_ms` remain the time Wattmeter recorded the row; the dmesg
  uptime timestamp is monotonic time since boot, not a wall-clock date.
- Unknown diagnostic values and pre-0.6.24 rows export as empty columns. The
  visible table, qmax acceptance, sampling interval and storage permissions
  are unchanged. Raw dmesg text is not included.
- Version 0.6.24 (versionCode 31).

**Verification.** Nineteen offline suites pass (371 checks). Two clean signed
0.6.24 builds are byte-identical: 128,383 bytes, SHA-256
`7b6183810818152e5041a67d121a5fc5a49c0444877fe32e9d672115b07e282f`.
Installed over 0.6.23 on the Ace 2 Pro. The History table is unchanged; the
share sheet opens and the exported 81 legacy rows have the 11-column schema,
with new diagnostic columns blank as expected. No new history row was
triggered during the smoke check because the current values were within the
existing duplicate threshold. The live cells card showed its source sample
was about 53 hours old, confirming why recording sample age is useful. No
crash was found in logcat. CI run 50664533322 is green
(`trusted-test` and `android-smoke`).

## Field test (24 h, latest prior run 0.6.22, started 2026-12-02 10:21)

The first 24 h run used build 0.1 (stage 13) and validated the service. The
0.6.22 run is stale and was not rechecked on 2026-12-19. No new 24 h field
test has started on 0.6.24; the release smoke check is separate. The checklist
below still applies.

Setup before the run:

- monitor started, root granted forever, battery-optimisation exemption
  granted (`cmd deviceidle whitelist` shows the package);
- discharge logging is always on since Stage 64; no checkbox to enable.

What the test should answer:

1. Does ColorOS keep the foreground service alive through screen-off periods
   and deep sleep on a normal day?
2. Does the notification survive and keep updating?
3. Do the charts stay readable with real multi-hour data?
4. How many session files are produced, and does every plug start a new one?

Known limits during the run:

- the live discharge buffer holds 5000 points (~10 h at the observed update
  rate); older points are dropped from the chart, while the CSV keeps them;
- the discharge chart rebuilds the last meaningful run from the session files;
  a new plug starts a new run, so the previous discharge curve is no longer
  selected;
- do not reinstall the app during the test: `pm install -r` kills the service.

After the test: inspect `dumpsys activity services`, the notification record,
`logcat` for kill/freeze entries, and the CSV files under
`$APP_DATA/files/sessions/`.

Result on 0.6.5 (Ace 2 Pro, 2026-11-30): the manual check found the service,
notification, CSV and both charts normal. The 0.6.6/0.6.7 installs restarted
the run; the 0.6.7 field test started at 15:49.

## Where things live

```
Project      $HOME/wattmeter
APK          <project>/build/wattmeter-0.6.24.apk
Package      io.github.wattmeter   versionName 0.6.24   versionCode 31
SDK jar      $ANDROID_SDK/platforms/android-34/android.jar
d8 (r8)      $ANDROID_SDK/r8.jar
Keystore     outside the repository; path and password come from the
             KEYSTORE and KS_PASS environment variables
Probe tool   a local read-only sampler, not part of the repository
Runs         local measurement dumps, not part of the repository
App data     $APP_DATA/files/sessions/*.csv
```

Common commands:

```
bash build.sh
su -c "pm install -r build/wattmeter-0.6.24.apk"
su -c "am start -n io.github.wattmeter/.MainActivity"
su -c "am start-foreground-service -n io.github.wattmeter/.MonitorService"
su -c "am force-stop io.github.wattmeter"
su -c "dumpsys activity services io.github.wattmeter"
su -c "dumpsys notification --noredact | grep -A60 'pkg=io.github.wattmeter'"
su -c "cmd deviceidle whitelist" | grep wattmeter
```

The app requests root once; the su manager dialog times out in ~8 s, so granting
the package manually in the manager is the reliable path.

## Build

```
bash build.sh
```

Toolchain (installed in Termux): `openjdk-17`/`openjdk-21`, `aapt2`,
`apksigner`, `android.jar` (platform 34 ext12), `r8.jar` (d8).

Layout: `../sdk/platform34/android-34-ext12/android.jar`, `../sdk/r8.jar`,
the keystore path and password come from the `KEYSTORE` and `KS_PASS`
environment variables; neither is stored in the script.

Tests (pure Java, no Android, also run in CI): the authoritative suite
list is `.github/workflows/test.yml`; it currently runs 19 suites (371
checks) covering engine/trust, session CSV, run boundaries, chart
buckets/scales/axis, chart summaries, history formatting/layout, timeline,
cell history and the command runner. The older recorded-CSV replay harness
stays local and is not part of the repository.

### Toolchain pitfalls (already solved)

- Termux `aapt2` 16.0.0.4-4 crashed on missing protobuf/abseil symbols;
  fixed by upgrading `abseil-cpp`, `libprotobuf`, `fmt`.
- `aapt2 link -R res.zip` means "overlay" and fails with
  "does not override an existing resource"; pass the zip positionally.
- aapt2 rejects a string with more than one `%` unless it is declared
  `formatted="false"` (hit by "charge from 10 % to 100 %").
- Bash `$(<file 2>/dev/null)` silently returns empty; read line by line.
- `dumpsys`/sysfs need root; `untrusted_app` cannot read `power_supply`
  at all on this ROM.
- `pkill -f pattern` also matches its own command line; use `[p]attern`.
- `sleep` uses CLOCK_MONOTONIC, which stops during suspend: a 200 s sleep with
  the screen off can last much longer. Hold a wake lock for timed tests.

---

## Publication (live)

Public repository: <https://github.com/mrtaxi/wattmeter>

Latest beta: <https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.24-beta1>
(APK `wattmeter-0.6.24.apk`, 128,383 bytes, SHA-256
`7b6183810818152e5041a67d121a5fc5a49c0444877fe32e9d672115b07e282f`).
Previous: <https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.23-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.22-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.21-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.20-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.19-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.18-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.17-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.16-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.15-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.14-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.13-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.12-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.11-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.10-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.9-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.8-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.7-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.5-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.4-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.3-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.2-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6.1-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.6-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.5-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.4-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.3.1-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.3-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.2-beta1>,
<https://github.com/mrtaxi/wattmeter/releases/tag/v0.1-beta1>.

### Published beta sequence

Release notes count the public betas from the 0.6 line; `0.3.1` was a patch
and is not counted. `0.6.6` was an internal bump and was never published.

| Version | Public beta | Status |
|---|---:|---|
| 0.6 | 6 | published |
| 0.6.1 | 7 | published |
| 0.6.2 | 8 | published |
| 0.6.3 | 9 | published |
| 0.6.4 | 10 | published |
| 0.6.5 | 11 | published |
| 0.6.6 | — | internal, not published; do not backfill |
| 0.6.7 | 12 | published |
| 0.6.8 | 13 | published |
| 0.6.9 | 14 | published |
| 0.6.10 | 15 | published |
| 0.6.11 | 16 | published |
| 0.6.12 | 17 | published |
| 0.6.13 | 18 | published |
| 0.6.14 | 19 | published |
| 0.6.15 | 20 | published |
| 0.6.16 | 21 | published |
| 0.6.17 | 22 | published |
| 0.6.18 | 23 | published |
| 0.6.19 | 24 | published |
| 0.6.20 | 25 | published |
| 0.6.21 | 26 | published |
| 0.6.22 | 27 | published |
| 0.6.23 | 28 | published |
| 0.6.24 | 29 | published |

Next: `0.6.25` = 30.

- Layout: `src/`, `res/`, `build.sh`, `docs/ENGINEERING.md`, `docs/images/`,
  `icon/`, `README.md`, `LICENSE`. The private working log is gitignored.
- `README.md`: what it does, why stock apps report wrong wattage, screenshots,
  build instructions, "root is optional" note.
- License: GPL-3.0-only, copyright (C) 2026 mrtaxi.
- Releases: attach a signed APK to a GitHub Release; the keystore and its
  password stay out of the repository.
- Release numbering: a version bump is a release. Never bump two versions and
  publish only the later one; the Releases page would skip a number.
- Every published release refreshes the stats badge itself:
  `.github/workflows/stats.yml` runs on `release: published` as well as on the
  weekly schedule.
- Never commit: the keystore, the Android SDK, `build/`, `*.csv` measurement
  dumps, `work/` scratch files.
- Play policy note: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is restricted for
  Play-distributed apps and needs a declaration. For GitHub releases it is
  fine; mention this in the README.
- This file is the sanitized engineering log; it documents the measurements
  that justify the calibration model without local paths or credentials.

## F-Droid (planned, not submitted)

Decision 2026-11-29: do not submit yet. The main blocker is F-Droid's
quality-control rule that an app must have been actively developed for at
least 3 months (or have proven users, or an author who maintains other apps
on F-Droid). The project started 2026-11-28, so the earliest realistic
submission is late February 2027, together with a stable 1.0 release.

Already compliant:

- GPL-3.0-only, public source, README and LICENSE;
- no proprietary libraries, ads, tracking, Firebase or GMS;
- no `INTERNET` permission; all data stays on the device;
- root is optional and the app is fully usable without it;
- unique package `io.github.wattmeter`;
- own icon, screenshots and descriptions.

Before submitting:

1. **Build compatibility.** Add a `SKIP_SIGN=1` mode that produces an
   unsigned APK for F-Droid to sign. Use `aapt2`, `d8` and `apksigner` from
   `$ANDROID_HOME/build-tools/<version>` instead of the local Termux
   `r8.jar`; the Android SDK prebuilt tools are allowed. The fdroiddata
   recipe can run `bash build.sh` with `output: build/wattmeter-<ver>.apk`.
   No keystore or `KS_PASS` in the F-Droid build.
2. **Signing.** By default F-Droid signs with its own key, so users of the
   GitHub APK must uninstall before switching. To keep our signature we need
   a reproducible build: deterministic ZIP entries/timestamps, a reference
   APK, and `Binaries` + `AllowedAPKSigningKeys` in the metadata. A Java-only
   app is a good candidate, but this is extra work.
3. **Stable tag and version.** The current `v0.2-beta1` is a prerelease.
   Create a stable `v1.0` tag at a commit whose `versionName` matches, and
   let F-Droid autoupdate follow tags. Betas should stay on GitHub for now.
4. **Fastlane metadata** in the repo:
   - `fastlane/metadata/android/en-US/short_description.txt` (<80 chars);
   - `full_description.txt`;
   - `images/icon.png`;
   - `images/phoneScreenshots/1.png`, `2.png`;
   - `changelogs/<versionCode>.txt` (max 500 chars).
   Russian and Ukrainian descriptions can be added as `ru` and `uk`.
5. **fdroiddata metadata.** A GitLab account, a fork of `fdroiddata`, and
   `metadata/io.github.wattmeter.yml` with `License: GPL-3.0-only`,
   `Categories`, `SourceCode`, `IssueTracker`, `RepoType: git`, `Repo`,
   `Builds` (`versionName`, `versionCode`, `commit`, `subdir`, `build`,
   `output`), `AutoUpdateMode`, `UpdateCheckMode: Tags`, `CurrentVersion` and
   `CurrentVersionCode`. Open a merge request with the `New App` label and
   respond to the review.
6. **Review questions to expect:** the `io.github.*` package ID (policy
   prefers a domain owned by the author), optional `su` usage, and
   `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. None is an anti-feature by
   itself, but the metadata and README should explain them.

After a merge, the build cycle and signing usually take 24–48 hours; the
review itself can take weeks.

Alternatives while waiting:

- **IzzyOnDroid** — a third-party F-Droid-compatible repository with its own
  rules; usually faster for apps distributed through GitHub Releases.
- **Self-hosted fdroidserver repository** — full control and our own signing
  key; users add the repository URL.
- **GitHub Releases** remain the primary channel.

## Localization

Target UI languages: **Ukrainian, English, Russian**.

- Default resources (`res/values/`) are English, so any unsupported locale
  falls back to English.
- `values-uk/` and `values-ru/` carry the translations.
- User-facing strings that are currently hardcoded in Java (activity labels,
  notification title pieces, mode names) must move into resources first.
- Code, comments, commit messages and documentation stay English.
- The test device runs a Ukrainian system locale, so the app should appear in
  Ukrainian there; the system permission dialog already does.

Implementation (done):

- All UI strings moved from Java to resources: notification title/text,
  channel name and description, mode names, SOH/port/VOOC lines, activity
  labels, buttons, monitor states, battery-optimisation prompts, root toggle.
- Units live in resources too (`Вт`/`W`, `мА·ч`/`mAh`/`мА·год`).
- Numbers are formatted with the active locale, so Russian and Ukrainian show
  a decimal comma (`13,0 Вт`) while English shows a dot.
- Verified on the test device: the whole UI renders in Ukrainian.

## Backlog

Open items, in rough order:

- **History screen (24 h / week).** A separate view, not a wider session
  chart: aggregate to 15-minute buckets, store energy per bucket in its own
  file, draw bars of charged/discharged Wh, add a day/week toggle. A 24 h
  window on the session chart would compress a 20-minute charge to one pixel,
  so it needs aggregation rather than a stretched axis.
- **Chart composition: current session vs history.** The current session is a
  time-axis chart; aggregation across sessions is only meaningful as
  power-by-charge-level, because every session has its own duration. Options:
  A) two cards on the Charts tab — current session plus history P(SOC) with a
  period selector; B) four charts (charge/discharge × current/history), needs
  scrolling; C) a "session / history" switch above one card. History depends
  on session logging; the empty state must say so.
- **Run window and chart sources.** Stage 24 reads the last meaningful run
  from files within 7 days, merges the live buffer, and skips runs under 2 %.
  Open: should the window follow the retention setting (30 days by default),
  be selectable, and should the charge chart also fall back beyond 7 days?
  `SessionStore.latest()` is only a fallback when no stored run exists.
- **Light theme.** The app is dark-only and forces `Theme.DeviceDefault`. A
  real light theme needs the hardcoded colors in Java and drawables
  (`card_bg`, `pill_bg`, chart grids and labels, status text) extracted into
  `values/colors.xml` + `values-night/`, a light palette, light status-bar
  icons, and a check of all tabs, dialogs and the history table.
- **ETA to full** based on the measured curve, not a linear extrapolation.
- **Optional rolling sparkline** for the last 30–60 min, independent of
  sessions.

- **Single source of power state.** Make the service the only owner of
  `PowerEngine` and publish an immutable snapshot (power, current, factor,
  calibrated flags, window) for the Activity to render. Removes the second
  engine and the remaining screen/notification smoothing differences, but
  needs lifecycle/threading work and a fallback when the service is stopped.
  Larger refactor; not planned yet.

From the 0.6.5 review (ideas only; not necessarily worth changing):

- **Even-count median.** `ChartGap.threshold()` takes the upper median
  (`gaps[count / 2]`). If exactly half of the intervals were large outages,
  the threshold would follow them and the line would not break. Consider the
  lower median or the mean of the two middle values; unclear whether a real
  session can look like that.

From the ACol-Battery review (ideas only; no code copied):

- **Public cycle count.** Use `BatteryManager.EXTRA_CYCLE_COUNT` where Android
  provides it (14+) before falling back to the root `cycle_count` node. The
  public value is the gauge count (5 here), not the OPLUS equivalent (1174),
  so label them separately.
- **SOH/FCC compensation probe.** Blocked on the Ace 2 Pro:
  `/proc/oplus-votable/GAUGE_TERM_VOLTAGE/status`, the device-tree
  `deep_spec,term_coeff` table and `battery_type` are missing. Revisit on a
  device that exposes them; do not store the battery serial.
- **Session energy and rate.** Add Wh per charge/discharge run, average power,
  `%/h` and remaining/screen-on time estimates; overlaps the ETA and history
  items above.


Removed from the backlog:

- Session storage growth — implemented in stage 26 (30-day retention,
  presets, manual purge).
- Discharge chart source — implemented in stage 24 (last meaningful run).
- Chart gaps — implemented in stage 43 (line breaks at data gaps).
- Quick Settings tile — rejected; not planned.

---

## Decisions

- Package name stays neutral (`io.github.wattmeter`); VOOC/SuperVOOC are
  trademarks and the engine is not protocol-specific.
- Notification is the primary UI; the activity is secondary.
- No AndroidX, no Kotlin, no Gradle: plain Java keeps the APK small (about
  124 KB at 0.6.22; see the status line) and the build at a few seconds
  on-device.
- No custom `RemoteViews` in notifications: ColorOS restyles them.
