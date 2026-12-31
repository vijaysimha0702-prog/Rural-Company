# Rural Company 1.3 test catalog and checkout

This is an independent catalog with Rural Company's existing visual style. It has 36 service groups and 135 bookable options including the original rural categories. The service scope, exclusions, duration and rates are example operating data, not a provider agreement or guarantee. All transactions are test-only.

## Price provenance
- Mumbai public AC page reviewed on 31 December 2026: https://www.urbancompany.com/mumbai-ac-repair. The one-to-nine-unit AC cleaning prices, diagnostic starting price and gas refill listing inform selected reference-based rates.
- Bengaluru public salon pages, including https://www.urbancompany.com/bangalore-salon-at-home and https://www.urbancompany.com/bangalore-salon-at-home-j.c.nagar, informed selected waxing, facial, hair application and short massage rates.
- Other prices are independently chosen Rural Company demo rates. Pricing is location dependent in the reference service. Neither these rates nor the ₹79 demo booking fee represent current Urban Company quotes or actual taxes. Duration and descriptions are Rural Company assumptions; no reference reviews, policies, imagery or proprietary UI copied.
- Existing test server administrator price edits are preserved; a fresh database seeds the listed defaults. New catalog IDs are stable across the Android and server representations.

## Booking lifecycle
Category → service → select default or alternate option → add/adjust cart → price and capped test coupon → optional no-call preference → test verification → sample address → visit slot → simulated payment → editable review → test booking confirmation → partner accepts → work starts → completed → test receipt and customer rating. Open/accepted bookings can be cancelled or rescheduled (slot reservation is atomic on the server). The demo app and test server still use shared test identities, not production accounts. No actual serviceability, live professional dispatch, online payment, warranty or refund processing.

## Validation
The catalog has 135 unique IDs, grouped under 36 parent IDs, with equal default prices in the Kotlin and TSV definitions. Automated unit/API tests cover package pricing and quantities, cart fee, role checks, slot conflicts, rescheduling, completion, rating and duplicate ratings. Existing emulator smoke flow covers test installation, cart persistence, checkout and partner lifecycle. A physical device install remains to be verified. The existing release workflow will publish APKs only after build and emulator tests pass.
