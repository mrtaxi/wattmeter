# Wattmeter

[![Stars](docs/badges/stars.svg)](https://github.com/mrtaxi/wattmeter/stargazers)
[![Forks](docs/badges/forks.svg)](https://github.com/mrtaxi/wattmeter/forks)
[![Downloads](docs/badges/downloads.svg)](https://github.com/mrtaxi/wattmeter/releases)
[![Open issues](docs/badges/issues.svg)](https://github.com/mrtaxi/wattmeter/issues)
[![Latest release](docs/badges/release.svg)](https://github.com/mrtaxi/wattmeter/releases)

[Stats dashboard](https://mrtaxi.github.io/wattmeter/) ·
[weekly table](docs/STATS.md)

An Android battery monitor that shows the **real** charge and discharge power
on devices where the stock `CURRENT_NOW` value lies.

Many phones with a charge pump report bus-side current instead of pack current,
so generic battery apps show about half the real wattage. Wattmeter derives
power from the battery's coulomb counter, calibrates the result per mode, and
marks provisional values with `≈` until enough data has been collected.

The app was built and tested on a ColorOS/Android 14 device with a 2S battery
pack (two cells, bq28z610 gauge). It targets Android 10+ and works without
root; root only unlocks vendor health data.

> **Personal project.** Wattmeter was written for my own phone and published
> as-is. It is not a universal battery calibration tool: vendor behaviour
> varies, and only the device below has been tested.

> **Built on the phone.** The whole app was developed, compiled and signed on
> an Android phone in Termux — no desktop, no Android Studio, no Gradle.

## Tested on

- **OnePlus Ace 2 Pro** (12/24 GB RAM), Android 14 (ColorOS 14),
  Snapdragon 8 Gen 2, 5000 mAh 2S pack, 150 W SuperVOOC charger.
- The current-unit heuristic was also checked on a OnePlus 7.
- **OnePlus 7 (GM1900), Android 10, no root:** public values only; the diagnostics export and the µA heuristic were verified with `current_now=-996000` (treated as µA, not 854 A).

Other devices are untested. See [Device support](#device-support) if you want
your phone added.

## Screenshots

| Now | Charts |
|---|---|
| ![Now](docs/images/now.png) | ![Charts](docs/images/charts.png) |

| History | Settings |
|---|---|
| ![History](docs/images/history.png) | ![Settings](docs/images/settings.png) |

## Features

- live charge/discharge power from the coulomb counter, with per-mode
  calibration and a provisional `≈` marker;
- charge and discharge charts with a dual axis (W and %), a 24-hour ribbon,
  and the last meaningful run restored from session files;
- battery health: SOH, full-charge capacity, per-cell qmax, cell balance and
  cycle count (root required for vendor values);
- remaining charge in mAh and an approximate Wh figure from the vendor
  gauge (requires root); the public charge counter is shown in diagnostics
  only, because its scale varies between devices;
- charge protocol (USB, PD, PPS, Quick Charge, VOOC, SUPERVOOC, UFCS) from
  the vendor battery log, without treating `voocchg_ing` as proof of VOOC;
- pack voltage for 2S batteries (`cell × 2 = pack`);
- CSV session recording with configurable retention (30 days by default),
  manual cleanup and a share action, plus full cell-history CSV export from
  the History tab. New history rows include sample age, kernel-log timestamp
  and design capacity in the export for diagnostics;
- foreground service with a notification, a JobScheduler watchdog, boot
  restore and start-on-charger;
- English, Russian and Ukrainian UI; Android 13+ per-app language picker;
- an allowlisted diagnostics export with an editable preview for
  device-support requests;
- no `INTERNET` permission; Auto Backup and device-to-device transfer are
  disabled, so app data stays on the device.

### Root: what works without it

Without root the app uses the public `BatteryManager` API. Live power,
voltage, current, temperature, charge level, both charts, CSV sessions,
notifications, the watchdog, boot/charger autostart, retention and language
selection all work.

Root is needed only for vendor data:

- SOH (vendor estimate) and real full-charge capacity;
- cycle count from the gauge;
- per-cell qmax, cell voltages and balance;
- bus/charger voltage and VOOC/SuperVOOC state;
- the cell measurement history.

Without root the Health and Cells cards and the Health history tab explain
that root is required (cell values saved during an earlier root session may
still be shown). Nothing else is disabled.

## Requirements

- Android 10 or newer (`minSdk 29`, target 34).
- Root is optional. With Magisk/KernelSU, the app can read vendor sysfs files
  for SOH, real capacity, cycle count, cell voltages and the charge protocol.
  Without root it falls back to the public `BatteryManager` API.
- No Google Play services are required.

## Install

Download the APK from [Releases](https://github.com/mrtaxi/wattmeter/releases)
and allow installation from unknown sources for your browser or file manager.
Beta builds are marked as pre-releases.

The APK is signed with a local release key (V3). Future updates must be signed
with the same key; the keystore is not part of this repository.

## Why not Google Play

The app requests `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` so that the monitor is
not frozen by the system. That permission is restricted for Play-distributed
apps and needs a policy declaration. GitHub Releases are used instead.

## Build

The project is built on-device in Termux without Gradle, AndroidX or Kotlin:

```
aapt2 -> javac -> d8 -> apksigner
```

Tools:

- JDK 17 (or newer);
- `aapt2` and `apksigner` in `PATH`;
- `android.jar` for platform 34;
- `r8.jar` (the `d8` entry point);
- `python3`.

The build reads paths and secrets from the environment:

```bash
SDK=$HOME/android-sdk \
ANDROID_JAR=$HOME/android-sdk/platforms/android-34/android.jar \
R8_JAR=$HOME/android-sdk/r8.jar \
KEYSTORE=$HOME/keystore/wattmeter.jks \
KS_PASS='your-keystore-password' \
bash build.sh
```

Optional: `KEY_PASS` if the private key has a different password,
`VERSION_CODE` and `VERSION_NAME`.

For an unsigned build without a keystore, set `SKIP_SIGN=1`:

```bash
SKIP_SIGN=1 bash build.sh
```

The output is `build/wattmeter-<version>-unsigned.apk`. The Android smoke CI
job uses this mode.

`build.sh` never stores the keystore password. A signed build is written to
`build/wattmeter-<version>.apk`.

For a local Android SDK layout with `platform34/android-34-ext12/android.jar`,
pass `ANDROID_JAR` explicitly.

## How it works

1. `BatteryManager` provides the charge counter, voltage, current, temperature
   and charging state.
2. `PowerEngine` differentiates the charge counter over a window (60–120 s,
   because the LSB is about 2 mAh), applies a per-mode calibration factor and
   smooths the result. `CURRENT_NOW` is used only as a fallback and for unit
   detection. The engine starts from the 1:1 µA default; a value above 20 000
   confirms µA. Low values are ambiguous and never latch mA, so a mA-only
   device stays provisional until calibration settles; the µA default is
   trusted on discharge.
3. The UI marks a value with `≈` until the calibration has enough samples.
4. With root, `RootReader` reads the OPLUS `power_supply`/`oplus_chg` files and
   `dmesg` for cell data; without root those cards stay empty.
5. Sessions are written to `files/sessions/*.csv` (ISO time, epoch
   milliseconds, and a trailing `trusted` flag). Retention deletes whole files
   older than the configured age and never touches the active session or
   `files/history/`.

The measurements, calibration model and design decisions behind these choices
are documented in [docs/ENGINEERING.md](docs/ENGINEERING.md).

## Limitations

- The calibration and unit heuristic are tuned for the test device; other
  vendors may need different factors. Values marked `≈` are provisional.
- The `≈` marker is per mode: a saved charging factor does not cover
  discharge (and vice versa). A mode that has never been calibrated stays
  provisional for at least 60–180 s, and longer while the counter does not
  step (very low current).
- On a microamp device the default unit is trusted on discharge only. While
  charging, a charge pump can scale the reported current, so charging rows are
  charted after that mode calibrates; the live value shows `≈` until then.
- A force-stop by the user cannot be recovered by any job, alarm or boot
  receiver; Android blocks the app until the user opens it again.
- Some OEM battery managers freeze foreground services aggressively. The
  watchdog, battery-optimisation exemption and vendor autostart help but do
  not override a force-stop.
- The health/cell cards need root and vendor-specific sysfs nodes.

## Device support

Only the device above is verified. If you want your phone added, open a
[Device support issue](https://github.com/mrtaxi/wattmeter/issues/new?template=device-support.yml)
and attach the diagnostics file. Do **not** paste a full `logcat` or a full
`dumpsys`; they can contain identifiers.

**Required**

- exact model, region/SKU, Android version, ROM build number and root status;
- `getprop` for `ro.product.manufacturer`, `ro.product.model`,
  `ro.product.device`, `ro.build.version.release`, `ro.build.version.sdk`,
  `ro.build.display.id` and `ro.build.fingerprint`;
- battery sysfs: `current_now`, `voltage_now`, `charge_counter`,
  `charge_full`, `charge_full_design`, `cycle_count`, `status`, `temp`,
  `technology`, `health` from `/sys/class/power_supply/battery/`;
- USB/charger: `voltage_now`, `current_now`, `online`, `voltage_max` from
  `/sys/class/power_supply/usb/`;
- OPLUS-specific values if present: `battery_soh`, `battery_fcc`,
  `design_capacity`, `battery_cc`, `voocchg_ing` under
  `/sys/class/oplus_chg/battery/`;
- if rooted and the phone uses a bq28z610 gauge:
  `dmesg | grep bq28z610_get_battery_bcc_parameters | tail -1`;
- one charge and one discharge CSV session exported from the app;
- a screenshot of the Now tab and what the stock battery screen shows;
- charger model and wattage, cable, and whether the phone is 1S or 2S.

The easiest route is **Settings → Export diagnostics** in the app. It builds a
report from the device/build strings, public and vendor battery values and the
app settings, then shows an editable preview before sharing. Remove any serial
number or other identifier from the preview; session data is limited to a
summary and outlier rows. Attach that file to the issue. The commands below are
a fallback.

Collecting the values (run in Termux; some files need root):

```bash
getprop ro.product.manufacturer; getprop ro.product.model
getprop ro.product.device; getprop ro.build.version.release
getprop ro.build.version.sdk; getprop ro.build.display.id
getprop ro.build.fingerprint

for f in current_now voltage_now charge_counter charge_full \
         charge_full_design cycle_count status temp technology health; do
    printf '%s=' "$f"
    cat "/sys/class/power_supply/battery/$f" 2>/dev/null || echo n/a
done
```

Do not `cat` the full `uevent` file blindly: some devices put a battery serial
number there.

**Privacy**

Redact serial numbers, IMEI/MEID, Android ID, advertising ID, MAC/IP, email,
phone number and location. Send only the files above; do not attach a full
`dumpsys` or `logcat`.

The app disables Android Auto Backup and device-to-device transfer. The
diagnostics file contains only the allowlisted fields above; raw vendor `dmesg`
is optional and off by default. Review the editable in-app preview before
attaching and remove any identifier. The report never includes full session
contents, but it does show your exact model and build.

## Contributing

Read [AGENTS.md](AGENTS.md) before changing a version, committing a release or
pushing a tag. It defines the release flow and the files that must stay local.

## License

Copyright (C) 2026 mrtaxi.

Licensed under the GNU General Public License v3.0 only
(`GPL-3.0-only`). See [LICENSE](LICENSE).

Source: <https://github.com/mrtaxi/wattmeter>
