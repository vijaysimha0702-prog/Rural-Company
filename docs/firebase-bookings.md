# Cloud test bookings (Firebase Spark)

Sign in with an email/password account in the customer app, complete the profile, and use checkout. Sign in with a **different** Firebase account in Rural Partner, then tap Request partner access and copy its Partner ID. A trusted repository administrator can verify the applicant and run the **Approve Rural Partner** workflow on main with that ID, or set `/partners/<uid>` to boolean true in Firebase Console. Do not approve unknown applicants. Revocation: remove that approval in Firebase Console. No client can self-approve.

Customer and approved partner can refresh from different phones; the partner queue also polls every 15 seconds while open. Signed-in accounts default to cloud bookings. Connection settings allows the existing separate on-device demo, which does not migrate any historical sample jobs automatically.

## Database
- `users/{uid}`: owner-only Firebase profile (existing).
- `partners/{uid}`: administrative approval flag; `partnerApplications/{uid}`: self-submitted request.
- `addresses/{uid}`: one optional owner-only saved service address with coordinates.
- `services/{id}`: read-only catalogue seeded by release deployment.
- `bookingQueue/{id}`: indexed job summary, customer/partner UID, appointment, service summary, total, simulated payment method/status, lifecycle timestamps, rescheduling counter and rating.
- `bookingDetails/{id}`: private immutable booking contact, address, coordinates and cart quantities. Owner or the assigned approved partner may read it; an open queue item never exposes it.
- `releases`: signed APK records (existing).

Creation uses a single multi-location update. Acceptance uses an ETag conditional write and server-side state transition rules so only one partner wins. Rules enforce ownership, partner approval and immutable booking identity. An approved partner cannot see another assigned partner's details. Firebase ID tokens, never admin credentials, are used by the Android client. Existing release/user rules are retained on deployment. Tests exercise data access and transitions using the local Firebase emulator before deployment.

This is a working **cloud test** booking channel, not a production marketplace. Prices and payment methods are simulations, not server-authorized charges. No live payment, KYC, SMS OTP, service fulfilment, real-time push notification, or partner availability/route optimization is enabled. Historical status timestamps and review scores are stored in the booking; full reschedule audit history and pagination are future work. The on-device demo remains isolated. Firebase Spark usage quotas still apply.
