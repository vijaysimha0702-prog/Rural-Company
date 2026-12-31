# Rural Company 1.2.3-test

A home services prototype for a single test customer, partner and operator. Use invented addresses only. No real money, service dispatch, identity verification or SMS is involved.

## Try it on one Android phone

1. CI test releases install separately and do not import data from earlier builds. Download both individual APK assets from the same GitHub prerelease. Install both test APKs from the same build on Android 8 or newer. Open Rural Company first. The default is on-device demo. Open Account to change connection settings.
2. Search for Water pump, tap Add, open Cart, try RURAL10, use the sample mobile and the displayed test code, enter a sample address, choose a future slot and select a simulated payment method. Review all details, edit them if needed and confirm. A declined test payment keeps the checkout draft so you can edit payment and retry.
3. Open Rural Partner and refresh. Accept, start and complete the job. Each action requires confirmation. Return to Rural Company and refresh Bookings.
4. Create a different booking and cancel before acceptance to see TEST_REFUNDED. A time slot is exclusive to one booking across the demo.

The customer app stores demo data locally. The on-device cart and coupon survive app restarts within the same installed build; checkout address, verification, time and payment choices are session-only. Clearing its app data removes demo records. Partner access checks app identity and signing certificate. Server mode is separate and does not sync local records. The two apps use the same test key within a build. Fresh CI runs generate new keys and distinct package IDs, so installs can coexist without signature conflicts or deleting older demo records. This does not migrate data or provide seamless updates. Do not use these keys for public distribution.

## Backend and dashboard

Use JDK 21, Maven 3.9+, Node 22 and PostgreSQL 16. Create an empty test database and set DB_URL (for example jdbc:postgresql://127.0.0.1:5432/rural), DB_USER and DB_PASSWORD. With these unset, a file-backed H2 database is used. Set CUSTOMER_TOKEN, PARTNER_TOKEN and ADMIN_TOKEN to three different random values of at least 16 characters. Keep them out of Git.

Run npm ci and npm run build inside admin to update the bundled dashboard. From the root run mvn package then java -jar target/rural-1.0.0.jar. Open http://127.0.0.1:8080 and enter the admin token. Admin can change catalogue prices, filter bookings and cancel open jobs. For phone server mode, put the loopback service behind a trusted HTTPS reverse proxy on a private test network. Tap Account then Connection settings in the customer app and Demo in the partner app and enter the same HTTPS base URL and the corresponding role token. Settings reset when the activity is recreated. Refresh to see changes. Each role has one shared test account. Do not expose publicly.

## Build and checks

Run bash android/build.sh on Linux with JDK 21, curl, zip and ANDROID_HOME with platform 35 and build tools 35.0.0. No Android Studio required. This runs the Kotlin demo tests and builds and verifies the APKs in out. The workflow runs on push or manual dispatch. On Windows, Publish-Private.ps1 creates a new private GitHub repository from a clean extracted tree with Git and GitHub CLI. It stops if the repository already exists.

Run python tests/api.py against a fresh, isolated database only. It creates bookings and changes prices. With the resulting data, run python tests/browser.py with Playwright and the CHROME executable path set. Logs identify role, job, outcomes and price changes. The API uses X-Key for test access.

## Limits

This is an early booking workflow. Individual user accounts, OTP, partner vetting, routing, real payment processing, live location, push, full translations, production signing and warranty workflows remain out of scope for this build. Test payments are state changes only. Price changes between cart and submission use the server price. CI tests the actual APKs on Android API 30 and 35 before publishing a test prerelease; physical device testing remains necessary.

### Test build 1.2.3

The customer UI now separates cart, address, scheduling, payment and final review, with a dedicated booking confirmation. Review edits return to review and rejected payments remain editable. The Android smoke test covers saved-cart restart, address edits and declined-payment retry in addition to the partner handoff. Test service availability, payments and login are simulations.

The 20-service catalogue includes cleaning, salon, spa, appliance installation and rural services. Search and saved services work on-device. Prices, service scopes and durations are illustrative. The area picker allows manual entry or an optional approximate town lookup. The demo uses Indian rupees and India time. No location is needed for browsing.

The sample phone step never sends an SMS. It is a UI simulation with a two-minute code and is not identity verification. RURAL10 is a test-only 10% discount capped at ₹200. All simulated payment methods share the same TEST state. The Bookings screen polls for status changes every 15 seconds, without tracking a person's location.
