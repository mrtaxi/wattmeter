#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Copyright (C) 2026 mrtaxi
#
# Build Wattmeter on-device: aapt2 -> javac -> d8 -> apksigner.
# No Gradle, no AndroidX, no Kotlin.
#
# Required environment for a signed build:
#   KS_PASS    keystore password (never put it in this file or in git)
# Optional:
#   SKIP_SIGN  set to 1 to build an unsigned APK (no keystore required)
#   SDK        Android SDK root            (default: $HOME/android-sdk)
#   ANDROID_JAR path to android.jar        (default: $SDK/platforms/android-34/android.jar)
#   R8_JAR     path to r8.jar or d8.jar    (default: $SDK/r8.jar)
#   KEYSTORE   release keystore            (default: $HOME/keystore/wattmeter.jks)
#   KEY_PASS   private-key password        (default: same as KS_PASS)
#   VERSION_CODE / VERSION_NAME            (default: 1 / 0.1)

set -euo pipefail
cd "$(dirname "$0")"

MIN_SDK=29
TARGET_SDK=34
VERSION_CODE="${VERSION_CODE:-20}"
VERSION_NAME="${VERSION_NAME:-0.6.13}"

SDK="${SDK:-$HOME/android-sdk}"
ANDROID_JAR="${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}"
R8_JAR="${R8_JAR:-$SDK/r8.jar}"
KEYSTORE="${KEYSTORE:-$HOME/keystore/wattmeter.jks}"
SKIP_SIGN="${SKIP_SIGN:-0}"

for f in "$ANDROID_JAR" "$R8_JAR"; do
  if [ ! -f "$f" ]; then
    echo "missing file: $f" >&2
    exit 1
  fi
done

OUT=build
BASE_APK="$OUT/base.apk"
if [ "$SKIP_SIGN" = "1" ]; then
  FINAL_APK="$OUT/wattmeter-$VERSION_NAME-unsigned.apk"
else
  if [ ! -f "$KEYSTORE" ]; then
    echo "missing file: $KEYSTORE" >&2
    exit 1
  fi
  : "${KS_PASS:?set KS_PASS to your keystore password, or SKIP_SIGN=1 for an unsigned build}"
  KEY_PASS="${KEY_PASS:-$KS_PASS}"
  export KS_PASS KEY_PASS
  FINAL_APK="$OUT/wattmeter-$VERSION_NAME.apk"
fi

rm -rf "$OUT" gen classes dex
mkdir -p "$OUT" gen classes dex

echo "==> resources"
aapt2 compile --dir res -o "$OUT/res.zip"

echo "==> link"
aapt2 link -o "$BASE_APK" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java gen \
  --min-sdk-version "$MIN_SDK" \
  --target-sdk-version "$TARGET_SDK" \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME" \
  "$OUT/res.zip"

echo "==> javac"
mapfile -t SOURCES < <(find src gen -name '*.java')
javac -encoding UTF-8 --release 8 -Xlint:-options \
  -cp "$ANDROID_JAR" -d classes "${SOURCES[@]}"

echo "==> d8"
mapfile -t CLASSES < <(find classes -name '*.class')
java -cp "$R8_JAR" com.android.tools.r8.D8 \
  --release --min-api "$MIN_SDK" --lib "$ANDROID_JAR" \
  --output dex "${CLASSES[@]}"

echo "==> package"
python3 - "$BASE_APK" dex/classes.dex <<'PY'
import sys, zipfile
apk, dex = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, "a", zipfile.ZIP_DEFLATED) as z:
    z.write(dex, "classes.dex")
PY

if [ "$SKIP_SIGN" = "1" ]; then
  echo "==> unsigned (SKIP_SIGN=1)"
  cp "$BASE_APK" "$FINAL_APK"
else
  echo "==> sign"
  apksigner sign \
    --ks "$KEYSTORE" \
    --ks-pass env:KS_PASS \
    --key-pass env:KEY_PASS \
    --out "$FINAL_APK" \
    "$BASE_APK"

  echo "==> verify"
  apksigner verify --print-certs "$FINAL_APK" | head -4
fi
ls -lh "$FINAL_APK"
echo "==> done: $FINAL_APK"
