# Partner approval dashboard

Rural Company customer APK → Account → Admin dashboard. The administrator uses a separate Firebase email/password account, preferably with verified email. The dashboard checks `admins/<uid>` and lists only partner applications, not customer addresses or booking details.

## One-time owner setup
1. Register/sign in to the intended administrator account in the customer app (not the partner applicant account).
2. Open Admin dashboard and copy Admin ID.
3. In the Firebase console for rural-company-78e5c, open Realtime Database → Data. Add a child named `admins` at root if it does not exist. Under it add the admin UID with Boolean value `true` (not the string "true"). Never allow public writes. Do not replace existing database data.
4. Return to the dashboard and refresh. Pending partner applications now show Approve and Reject.
5. The partner app refreshes its existing approval status. A rejected request can be reconsidered by an administrator. An approved partner cannot be revoked through this dashboard (avoid interrupting assigned visits).

The role is write-protected from all client apps, including administrators. Only the project owner using Firebase Console or a trusted privileged service account may grant admin rights. All actions use the signed-in user's ID token; no service account credentials are in the APK. The old approval workflow remains available. The dashboard is for cloud test bookings only.

The Firebase security emulator test verifies ordinary users cannot list applications, access admin roles, approve/reject or self-promote. Approved admins can approve existing applications and reject or reconsider pending ones, but cannot access booking details or grant other admins.
