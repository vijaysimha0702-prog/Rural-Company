# Direct UPI collection (manual verification)

No gateway account, card capture or gateway keys are included in the APK. An administrator configures the intended receiving UPI ID in Account → Admin dashboard → Configure UPI recipient. Keep disabled for simulated bookings; before enabling, verify that receiving account can accept business UPI transfers. A private recipient ID is not included in this public repository.

Once enabled, customer chooses Pay after service · direct UPI at checkout. No payment is taken in advance. For an actual completed cloud service, My bookings offers PhonePe or generic UPI intent with the booking amount and reference prefilled. The payer must verify recipient and amount in their chosen app and authorizes the transfer there. The APK never asks for UPI PIN, password or OTP.

Customer submits the 12-digit transaction reference after paying. Firebase ties the claim to the booking owner, completed service, payment method, amount and configured recipient. Never rely on the customer's screenshot or app-return status. Admin checks actual bank credit and verifies the reference. One bank transaction reference may only verify one claim; the verification and reference index are written atomically. No automatic bank settlement API, refund engine, or card processing is implemented. Contact the administrator for disputed payments; do not send a second payment to retry.

All existing demo methods remain test only. Do not enable direct collection until you have real service delivery and any required bank/business enrollment in place. Do not change the receiving UPI ID while payments are outstanding. No real payment was sent as part of development/testing.


## Optional real PhonePe advance at checkout

Admin must independently enable real UPI and **Enable UPI advance at checkout** after confirming merchant receiving eligibility, pricing and a manual refund process. Existing configuration defaults advance to off. The customer selects Live bookings, an installed UPI app, reviews, and taps Pay now. The live request is saved before opening the UPI app; the exact stored amount, unique booking ID and immutable recipient are passed to Android's UPI intent. The customer explicitly confirms the real transfer in PhonePe and submits the successful bank reference. Neither opening PhonePe nor returning to the app verifies payment. Admin verifies the real bank credit against the agreed amount and unique reference. Partner acceptance is blocked until verified; partner sees only the payment status, not the bank reference. If a request is cancelled, a late payment reference can still be submitted for manual reconciliation; refunds are not automatic. Do not retry a payment without checking your bank. Test mode never opens a real payment app. No gateway or paid service was added. A live merchant UPI transfer requires a compatible receiving account and payment app; actual authorization and settlement must be tested by the owner, not by CI.


## Grouped checkout and UPI app discovery

The customer selects a compatible installed UPI app (Android resolves the UPI pay intent) or opens the system chooser. The selected app is a local checkout preference, not proof of payment provider or transfer. The stored advance method continues to use its legacy PHONEPE_ADVANCE code for compatibility with old bookings, while the UI says UPI advance. The admin switch enables any compatible UPI app. CRED, Samsung Pay, Amazon Pay wallet, MobiKwik and LazyPay also have explicitly simulated variants in the test queue; no wallet account linking, balances, card data, lending or merchant gateway is implemented.
