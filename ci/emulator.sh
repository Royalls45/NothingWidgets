#!/usr/bin/env bash
set -euo pipefail
mkdir -p report
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/35.0.0:$PATH"
sudo chmod 666 /dev/kvm
echo no | avdmanager create avd -n glyph -k 'system-images;android-35;google_apis;x86_64' --force
emulator -avd glyph -no-window -no-snapshot -no-boot-anim -no-audio -gpu swiftshader_indirect -cores 2 -memory 2048 > report/emulator.log 2>&1 &
trap 'adb logcat -d > report/logcat.txt || true; adb emu kill || true' EXIT
gradle --no-daemon :app:assembleRelease :host:assembleDebug
if [[ -n "${GLYPH_KEYSTORE_BASE64:-}" && -n "${GLYPH_KEYSTORE_PASSWORD:-}" ]]; then
  printf '%s' "$GLYPH_KEYSTORE_BASE64" | base64 --decode > "$RUNNER_TEMP/glyph.p12"
  export PASS="$GLYPH_KEYSTORE_PASSWORD"
else
  export PASS="$(openssl rand -hex 24)"
keytool -genkeypair -alias glyph -keystore "$RUNNER_TEMP/glyph.p12" -storepass:env PASS -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Glyph Widgets"
fi
apksigner sign --ks "$RUNNER_TEMP/glyph.p12" --ks-pass env:PASS --out Glyph-Widgets.apk app/build/outputs/apk/release/app-release-unsigned.apk
unset PASS GLYPH_KEYSTORE_BASE64 GLYPH_KEYSTORE_PASSWORD
apksigner verify --verbose --print-certs Glyph-Widgets.apk | tee report/signature.txt
aapt dump xmltree Glyph-Widgets.apk AndroidManifest.xml > report/manifest.txt
if grep -E 'BIND_NOTIFICATION_LISTENER_SERVICE|NotificationListenerService|READ_SMS|RECEIVE_SMS|BIND_ACCESSIBILITY_SERVICE' report/manifest.txt; then exit 1; fi
timeout 240 adb wait-for-device
timeout 240 bash -c 'until adb shell getprop sys.boot_completed | grep -q 1; do sleep 2; done'
adb shell input keyevent 82
adb install Glyph-Widgets.apk
adb install host/build/outputs/apk/debug/host-debug.apk
adb shell am start -W -n dev.glyphwidgets/.MainActivity
sleep 3
adb shell dumpsys activity activities > report/activities.txt
grep -E "(mResumedActivity|topResumedActivity|ResumedActivity).*dev.glyphwidgets" report/activities.txt
adb exec-out screencap -p > report/catalog.png
adb shell appwidget grantbind --package dev.widgetcheck
adb shell am start -W -n dev.widgetcheck/.Check
for i in {1..55}; do
  sleep 2
  adb logcat -d -s GlyphCheck:I > report/results.txt
  if grep -q DONE report/results.txt; then break; fi
done
cat report/results.txt
adb logcat -d -s AndroidRuntime:E AppWidgetHostView:W RemoteViews:E | tail -100
grep -q 'DONE total=21 failures=0' report/results.txt
if adb logcat -d -b crash | grep -q 'Process: dev.glyphwidgets'; then exit 1; fi
mkdir -p report/screens
adb shell -T run-as dev.widgetcheck ls files > "$RUNNER_TEMP/names"
mapfile -t names < "$RUNNER_TEMP/names"
for name in "${names[@]}"; do
  echo "Copying $name"
  [[ "$name" =~ ^[A-Za-z]+Widget(-small)?\.png$ ]] || continue
  for attempt in 1 2 3; do
    adb shell -T -n run-as dev.widgetcheck cat "files/$name" > "report/screens/$name"
    if tail -c 8 "report/screens/$name" | grep -aq IEND; then break; fi
  done
  tail -c 8 "report/screens/$name" | grep -aq IEND
done
test "$(find report/screens -name '*.png' | wc -l)" -eq 42
echo "Verified 42 screenshots"
