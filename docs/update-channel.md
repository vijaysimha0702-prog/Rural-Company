# Persistent Android updates (Rural Company and Rural Partner)

**One-time migration:** the old preview APKs have unique package IDs and temporary signing keys. They cannot be updated in place. Install the first permanent-signed customer and partner apps once. Their package IDs are `com.ruralcompany.mobile.app` and `com.ruralcompany.mobile.partner`. Subsequent versions retain app data, use the same private certificate, and have increasing version codes. The two roles use the same key so the local demo content provider can authenticate the partner.

## Firebase one-time setup

The separate Rural Company Firebase project `rural-company-78e5c` was created on Spark (free) plan. Singapore Realtime Database was enabled and `docs/firebase-release-rules.json` published. Database URL: `https://rural-company-78e5c-default-rtdb.asia-southeast1.firebasedatabase.app`. Only release metadata is publicly readable; client writes are forbidden. The APK bytes stay in public GitHub releases. No customer data belongs in this database.

In GitHub repository Settings → Secrets and variables → Actions, configure:

* Variable `RC_FIREBASE_DATABASE_URL`: the exact HTTPS Realtime Database root URL, without /.json.
* Secret `FIREBASE_RELEASE_SERVICE_ACCOUNT`: service account JSON from this separate project, with the least privilege required to administer Realtime Database (never upload it to source code or chat). Admin credentials bypass client rules; protect them.
* Secret `RC_SIGNING_KEY_B64`: base64-encoded permanent PKCS12 keystore, alias `rc`.
* Secret `RC_SIGNING_PASSWORD`: strong keystore and key password.
* Variable `RC_SIGNER_SHA256`: lowercase SHA256 certificate fingerprint without colons. Do not change this after distributing the initial permanent APK.

Generate the key locally using the owner's secure terminal:

```bash
keytool -genkeypair -alias rc -keyalg RSA -keysize 3072 -validity 10000 -storetype PKCS12 -keystore rural-release.p12 -dname 'CN=Rural Company'
keytool -list -v -alias rc -keystore rural-release.p12
# Back up the keystore securely outside the repository and remember its password.
# If gh CLI is authenticated:
base64 -w0 rural-release.p12 | gh secret set RC_SIGNING_KEY_B64 -R vijaysimha0702-prog/Rural-Company
# Enter password through gh secret set RC_SIGNING_PASSWORD (not a command argument).
```

Store the service account key using a secure local file and `gh secret set FIREBASE_RELEASE_SERVICE_ACCOUNT < file.json` (never commit either private key). GitHub Actions will continue to build isolated previews until all five configuration values are present. Restrict GitHub repo write access, because workflows can access signing credentials.

## Publication and user experience

After both emulator tests pass, the workflow publishes a permanent signed release, then records the exact version, package name, URL, size and SHA256 for each role under `/releases/versions/{versionCode}` and `/releases/latest/{app|partner}`. An ETag conditional write prevents older runs overwriting newer latest records. The publisher verifies the public version entry afterward.

Customer: Account → Check for updates. Partner: Check for updates in footer. The app checks Firebase, downloads a newer compatible APK, validates checksum, package, version and signature, then invokes Android's installer. First installation permission and final installation always require the user's consent. No silent installation is attempted. Offline, missing metadata, corruption, downgrade and signing mismatch do not install an APK.

**Firebase created; signing and publishing credentials required:** until the GitHub signing and publishing secrets are configured, no permanent APK is generated and no Firebase record is written.
