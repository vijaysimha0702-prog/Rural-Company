# Direct UPI collection (manual verification)

No gateway account, card capture or gateway keys are included in the APK. An administrator configures the intended receiving UPI ID in Account → Admin dashboard → Configure UPI recipient. Keep disabled for simulated bookings; before enabling, verify that receiving account can accept business UPI transfers. A private recipient ID is not included in this public repository.

Once enabled, customer chooses Pay after service · direct UPI at checkout. No payment is taken in advance. For an actual completed cloud service, My bookings offers PhonePe or generic UPI intent with the booking amount and reference prefilled. The payer must verify recipient and amount in their chosen app and authorizes the transfer there. The APK never asks for UPI PIN, password or OTP.

Customer submits the 12-digit transaction reference after paying. Firebase ties the claim to the booking owner, completed service, payment method, amount and configured recipient. Never rely on the customer's screenshot or app-return status. Admin checks actual bank credit and verifies the reference. One bank transaction reference may only verify one claim; the verification and reference index are written atomically. No automatic bank settlement API, refund engine, or card processing is implemented. Contact the administrator for disputed payments; do not send a second payment to retry.

All existing demo methods remain test only. Do not enable direct collection until you have real service delivery and any required bank/business enrollment in place. Do not change the receiving UPI ID while payments are outstanding. No real payment was sent as part of development/testing.
