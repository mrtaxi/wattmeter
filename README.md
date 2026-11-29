# Wattmeter

An Android battery monitor that shows the **real** charge and discharge power
on devices where the stock `CURRENT_NOW` value lies.

Many phones with a charge pump report bus-side current instead of pack current,
so generic battery apps show about half the real wattage. Wattmeter derives
power from the battery's coulomb counter, calibrates the result per mode, and
marks provisional values with `≈` until enough data has been collected.

The app was built and tested on a ColorOS/Android 14 device with a 2S battery
pack (two cells, bq28z610 gauge). It targets Android 10+ and works without
root; root only unlocks vendor health data.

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
- pack voltage for 2S batteries (`cell × 2 = pack`);
- CSV session recording with configurable retention (30 days by default),
  manual cleanup and a share action;
- foreground service with a notification, a JobScheduler watchdog, boot
  restore and start-on-charger;
- English, Russian and Ukrainian UI; Android 13+ per-app language picker;
- no `INTERNET` permission: all data stays on the device.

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

`build.sh` never stores the keystore password. The output is
`build/wattmeter-<version>.apk`.

For a local Android SDK layout with `platform34/android-34-ext12/android.jar`,
pass `ANDROID_JAR` explicitly.

## How it works

1. `BatteryManager` provides the charge counter, voltage, current, temperature
   and charging state.
2. `PowerEngine` differentiates the charge counter over a window (60–120 s,
   because the LSB is about 2 mAh), applies a per-mode calibration factor and
   smooths the result. `CURRENT_NOW` is used only as a fallback and for unit
   detection: values above 20 000 are treated as µA, otherwise mA.
3. The UI marks a value with `≈` until the calibration has enough samples.
4. With root, `RootReader` reads the OPLUS `power_supply`/`oplus_chg` files and
   `dmesg` for cell data; without root those cards stay empty.
5. Sessions are written to `files/sessions/*.csv` (ISO time plus epoch
   milliseconds). Retention deletes whole files older than the configured
   age and never touches the active session or `files/history/`.

The measurements, calibration model and design decisions behind these choices
are documented in [docs/ENGINEERING.md](docs/ENGINEERING.md).

## Limitations

- The calibration and unit heuristic are tuned for the test device; other
  vendors may need different factors. Values marked `≈` are provisional.
- A force-stop by the user cannot be recovered by any job, alarm or boot
  receiver; Android blocks the app until the user opens it again.
- Some OEM battery managers freeze foreground services aggressively. The
  watchdog, battery-optimisation exemption and vendor autostart help but do
  not override a force-stop.
- The health/cell cards need root and vendor-specific sysfs nodes.

## License

Copyright (C) 2026 mrtaxi.

Licensed under the GNU General Public License v3.0 only
(`GPL-3.0-only`). See [LICENSE](LICENSE).

Source: <https://github.com/mrtaxi/wattmeter>
