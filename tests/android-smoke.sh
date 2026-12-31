#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
export ANDROID_AVD_HOME="$HOME/.android/avd"
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_EMULATOR_HOME="$HOME/.android"
mkdir -p screens "$ANDROID_AVD_HOME"
trap 'timeout 10 adb logcat -d -b crash >screens/crash.log || true; timeout 10 adb emu kill || true' EXIT
api=${ANDROID_TEST_API:-30}
package_prefix=${RC_PACKAGE_PREFIX:-com.ruralcompany.preview}
if [[ -f out/package-prefix.txt ]]; then
  package_prefix=$(cat out/package-prefix.txt)
fi
[[ "$package_prefix" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]]
export RC_PACKAGE_PREFIX="$package_prefix"
image="system-images;android-$api;google_apis;x86_64"
sdkmanager "$image" "emulator" "platform-tools"
echo no | avdmanager create avd --name rural --package "$image" --force --path "$ANDROID_AVD_HOME/rural.avd" --device pixel_5
if ! test -f "$ANDROID_AVD_HOME/rural.ini";then
  test -s "$ANDROID_AVD_HOME/rural.avd/config.ini"
  printf 'avd.ini.encoding=UTF-8\npath=%s/rural.avd\ntarget=android-%s\n' "$ANDROID_AVD_HOME" "$api" > "$ANDROID_AVD_HOME/rural.ini"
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
adb shell getprop sys.boot_completed | grep -q 1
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
if [[ "$package_prefix" == com.ruralcompany.mobile ]]; then
  python3 tests/previous_release.py
  for name in RuralCompany RuralPartner; do
    if [[ -f "out/previous-$name.apk" ]]; then
      adb install "out/previous-$name.apk" | tee "screens/previous-$name.txt"
      grep -qx Success "screens/previous-$name.txt"
    fi
  done
fi
adb install -r out/RuralCompany.apk | tee screens/customer-install.txt
grep -qx Success screens/customer-install.txt
adb install -r out/RuralPartner.apk | tee screens/partner-install.txt
grep -qx Success screens/partner-install.txt
adb shell pm path "$package_prefix.app"
adb shell pm path "$package_prefix.partner"
adb shell am start -W -n "$package_prefix.app/rc.Main"
python3 tests/android-ui.py

