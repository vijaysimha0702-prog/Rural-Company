#!/usr/bin/env bash
set -eu
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
mkdir -p screens
trap 'timeout 10 adb logcat -d -b crash >screens/crash.log || true; timeout 10 adb emu kill || true' EXIT
image='system-images;android-30;google_apis;x86_64'
sdkmanager "$image" "emulator" "platform-tools"
echo no | avdmanager create avd --name rural --package "$image" --force
emulator -avd rural -no-window -no-audio -no-boot-anim -gpu swiftshader -no-snapshot -memory 2048 >screens/emulator.log 2>&1 &
timeout 90 adb wait-for-device
for i in $(seq 1 90); do
 if adb shell getprop sys.boot_completed | grep -q 1; then break; fi
 sleep 2
done
adb shell wm dismiss-keyguard
adb shell input keyevent 82
adb shell wm size 1080x2340
adb shell wm density 420
adb install out/RuralCompany.apk
adb install out/RuralPartner.apk
adb shell am start -W -n com.ruralcompany.app/rc.Main
python3 tests/android-ui.py
