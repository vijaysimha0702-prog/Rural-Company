#!/usr/bin/env bash
set -eu
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
export ANDROID_AVD_HOME="$HOME/.android/avd"
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_EMULATOR_HOME="$HOME/.android"
mkdir -p screens "$ANDROID_AVD_HOME"
trap 'timeout 10 adb logcat -d -b crash >screens/crash.log || true; timeout 10 adb emu kill || true' EXIT
image='system-images;android-30;google_apis;x86_64'
sdkmanager "$image" "emulator" "platform-tools"
echo no | avdmanager create avd --name rural --package "$image" --force --path "$ANDROID_AVD_HOME/rural.avd" --device pixel_5
if ! test -f "$ANDROID_AVD_HOME/rural.ini";then
  test -s "$ANDROID_AVD_HOME/rural.avd/config.ini"
  printf 'avd.ini.encoding=UTF-8\npath=%s/rural.avd\ntarget=android-30\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/rural.ini"
fi
emulator -list-avds
cat "$ANDROID_AVD_HOME/rural.ini"
emulator -avd rural -no-window -no-audio -no-boot-anim -gpu swiftshader -no-snapshot -memory 2048 >screens/emulator.log 2>&1 &
pid=$!
sleep 5
kill -0 "$pid" || { cat screens/emulator.log; exit 1; }
timeout 90 adb wait-for-device
for i in $(seq 1 90); do
 if adb shell getprop sys.boot_completed | grep -q 1; then break; fi
 sleep 2
done
adb shell wm dismiss-keyguard
adb shell input keyevent 82
adb shell wm size 1080x2340
adb shell wm density 420
if [[ -n "${PREVIEW_REF:-}" ]]; then
 mkdir -p out
 for name in RuralCompany RuralPartner; do
   curl -fsSL --retry 3 "https://raw.githubusercontent.com/vijaysimha0702-prog/Rural-Company/$PREVIEW_REF/$name-Preview.apk" -o "out/$name.apk"
 done
 sha256sum -c tests/preview.sha256
fi
adb install out/RuralCompany.apk
adb install out/RuralPartner.apk
adb shell am start -W -n com.ruralcompany.preview.app/rc.Main
python3 tests/android-ui.py
