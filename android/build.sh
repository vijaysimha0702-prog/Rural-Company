#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 tests/catalog.py
mkdir -p out/kt out/res/drawable
package_prefix=${RC_PACKAGE_PREFIX:-com.ruralcompany.preview}
[[ "$package_prefix" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]] || { echo "Invalid package prefix" >&2; exit 1; }
version_code=${RC_VERSION_CODE:-11}
version_name=${RC_VERSION_NAME:-1.6.0-preview}
[[ "$version_code" =~ ^[1-9][0-9]{0,8}$ && "$version_name" =~ ^[A-Za-z0-9._-]+$ ]]
database_url=${RC_FIREBASE_DATABASE_URL:-}
if [[ -n "$database_url" ]]; then
 [[ "$database_url" =~ ^https://[a-z0-9-]+(\.[a-z0-9-]+)?\.(firebaseio\.com|firebasedatabase\.app)/?$ ]] || { echo "Invalid Realtime Database URL"; exit 1; }
fi
build_label=${RC_BUILD_LABEL:-Preview}
[[ "$build_label" =~ ^[A-Za-z0-9_-]+$ ]] || { echo "Invalid build label" >&2; exit 1; }
kt=${KT_DIR:-$PWD/out/kt}
bt=${BT_DIR:-$ANDROID_HOME/build-tools/35.0.0}
api=${API_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}
for i in org/jetbrains/kotlin/{kotlin-compiler-embeddable,kotlin-stdlib,kotlin-script-runtime,kotlin-reflect}/1.9.24 org/jetbrains/intellij/deps/trove4j/1.0.20200330 org/jetbrains/annotations/13.0 org/json/json/20240303; do
 v=${i##*/}; n=$(basename "$(dirname "$i")")
 test -s "$kt/$n.jar" || curl -fsSL --retry 2 "https://repo.maven.apache.org/maven2/$i/$n-$v.jar" -o "$kt/$n.jar"
done
compile(){ java -cp "$kt/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect "$@"; }
compile -cp "$kt/kotlin-stdlib.jar:$kt/json.jar" tests/DemoTest.kt android/Demo.kt android/Catalog.kt android/ReleaseInfo.kt android/AuthProfile.kt -d out/test.jar
java -cp "out/test.jar:$kt/*" DemoTestKt
compile -cp "$kt/kotlin-stdlib.jar:$api" android/*.kt -d out/app.jar
"$bt/d8" --min-api 26 --lib "$api" --output out out/app.jar "$kt/kotlin-stdlib.jar"
cp -R android/res/. out/res/
cd out
printf '%s\n' "$package_prefix" > package-prefix.txt
mkdir -p res/drawable
if [[ "$package_prefix" == "com.ruralcompany.mobile" ]]; then
 : "${RC_SIGNING_KEY_B64:?Permanent signing key is required}"
 : "${RC_SIGNING_PASSWORD:?Permanent signing password is required}"
 : "${RC_SIGNER_SHA256:?Permanent signer certificate fingerprint is required}"
 [[ -n "$database_url" ]]
 signing_key=$(mktemp)
 trap 'rm -f "$signing_key"' EXIT
 chmod 600 "$signing_key"
 printf '%s' "$RC_SIGNING_KEY_B64" | base64 -d >"$signing_key"
 signing_password=$RC_SIGNING_PASSWORD
else
 test -f demo.p12 || keytool -genkeypair -keystore demo.p12 -alias rc -keyalg RSA -validity 3650 -storepass android -dname 'CN=Rural Company Test'
 signing_key=demo.p12
 signing_password=android
fi
export RC_APK_SIGN_PASSWORD="$signing_password"
mkdir -p res/values
printf '<resources><string name="release_database_url" translatable="false">%s</string></resources>\n' "$database_url" >res/values/update.xml
printf '%s\n' "$version_code" >version-code.txt
printf '%s\n' "$version_name" >version-name.txt
cat >res/drawable/icon.xml <<'XML'
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="96dp" android:height="96dp" android:viewportWidth="96" android:viewportHeight="96">
<path android:fillColor="#062F3E" android:pathData="M0,0H96V96H0Z"/>
<path android:fillColor="#ffffff" android:pathData="M14,46L48,17L82,46L76,53L48,29L20,53Z M26,52L48,34L70,52V76H55V56H41V76H26Z"/>
<path android:fillColor="#FFC268" android:pathData="M65,18H76V29H65Z"/>
</vector>
XML
for role in app partner; do
 name="RuralCompany";label="Rural Company $build_label";provider="<provider android:name=\"rc.Store\" android:authorities=\"$package_prefix.app.demo\" android:exported=\"true\"/>"
 if [ "$role" = partner ];then name=RuralPartner;label="Rural Partner $build_label";provider="";fi
 if [[ "$package_prefix" == "com.ruralcompany.mobile" ]]; then label="Rural Company"; [[ "$role" != partner ]] || label="Rural Partner"; fi
 cat >AndroidManifest.xml <<XML
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$package_prefix.$role" android:versionCode="$version_code" android:versionName="$version_name">
<uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES"/>
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION"/>
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION"/>
<queries><package android:name="$package_prefix.app"/><package android:name="$package_prefix.partner"/></queries>
<application android:label="$label" android:icon="@drawable/icon" android:allowBackup="false" android:usesCleartextTraffic="false" android:theme="@android:style/Theme.Material.Light.NoActionBar">
$provider
<provider android:name="rc.UpdateFileProvider" android:authorities="$package_prefix.$role.updates" android:exported="false" android:grantUriPermissions="true"/>
<activity android:name="rc.Main" android:exported="true" android:windowSoftInputMode="adjustResize">
<intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
</activity></application></manifest>
XML
 "$bt/aapt" package -f -M AndroidManifest.xml -S res -I "$api" -F base.apk
 zip -q base.apk classes.dex
 "$bt/zipalign" -f 4 base.apk aligned.apk
 "$bt/apksigner" sign --ks "$signing_key" --ks-key-alias rc --ks-pass env:RC_APK_SIGN_PASSWORD --key-pass env:RC_APK_SIGN_PASSWORD --out "$name.apk" aligned.apk
 "$bt/zipalign" -c 4 "$name.apk"
 signer=$("$bt/apksigner" verify --verbose --print-certs "$name.apk")
 printf '%s\n' "$signer"
 if [[ "$package_prefix" == "com.ruralcompany.mobile" ]]; then
   actual=$(printf '%s\n' "$signer" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
   [[ "$actual" == "$RC_SIGNER_SHA256" ]] || { echo "Signing fingerprint mismatch"; exit 1; }
 fi
 "$bt/aapt" dump badging "$name.apk" | sed -n '1p'
done


