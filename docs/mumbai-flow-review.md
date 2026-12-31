# Rural Company 1.2 test · Booking flow review

The Mumbai storefront was reviewed as a guest. Listings, quoted prices, availability and policies vary by location and service. The 16 linked pages below were inspected for their published options. Only the AC path was navigated through checkout. No account was used, no order was submitted and the sample item was removed.

## Guest journey

| Step | Urban Company observation | Rural Company test build |
| --- | --- | --- |
| [Mumbai home](https://www.urbancompany.com/mumbai) | Delivery location, search, profile, featured offers, category menus, curated rows, quick add, products and section tabs | Manual or approximate town lookup, category grid, photos, local bookmarks, search, home and farm lists. No serviceability check. |
| Open AC and appliance repair | A second menu leads to the AC catalogue. Packages and single services appear separately. | AC care opens the cleaning service. No multi-unit discounts or gas refills. |
| Inspect two-unit AC package | Earliest time, review count, procedure, FAQs, coverage and package details | Illustrative duration, scope, price, quantity, saved state and test scheduling explanations. No real reviews or warranty. |
| Add and view cart | Quantity, item total, offer and cart shortcut | Quantity from 1 to 9, cart shortcut, line totals, zero fees. One capped test discount. |
| Checkout | Example observed for two units was ₹1,250 less ₹100 plus ₹99 in fees, resulting in ₹1,249. A preference to avoid pre-arrival calls appeared. Login was required to proceed and see eligible offers. | Manual address, next 14 days, three fixed slots, cash or simulated success and failure. Simulated code and RURAL10 discount, no money movement or calls. |
| Account and aftercare | AC service page describes payment, cancellation and rescheduling. These were not exercised. | Test cancellation before acceptance and simulated refund flag. No self-service rescheduling, payment gateway or case tracking. |

## Catalogue comparison

| Public page | Distinct choice shown | Gap or equivalent in Rural Company |
| --- | --- | --- |
| [Instant help](https://www.urbancompany.com/mumbai-insta-help) | Instant help and saver packs | No immediate dispatch or visit credits |
| [Women's salon](https://www.urbancompany.com/mumbai-salon-at-home) | Treatment groups and packages | Facial and hair styling, no salon bundles |
| [Men's salon](https://www.urbancompany.com/mumbai-mens-grooming) | Grooming options, instant estimate | One basic haircut |
| [Spa](https://www.urbancompany.com/mumbai-spa-at-home) | Treatment types and add-ons | One generic spa visit |
| [Massage](https://www.urbancompany.com/mumbai-massage-for-men) | Duration and therapy variants | Missing |
| [Home cleaning](https://www.urbancompany.com/mumbai-professional-home-cleaning) | Furnishing, home type and room scope | Bathroom, sofa, kitchen and two-bedroom package |
| [Pest control](https://www.urbancompany.com/mumbai-pest-control) | Property and area choices with service coverage | Basic treatment only |
| [Wall panels](https://www.urbancompany.com/mumbai-wall-makeover) | Design consultation | Missing |
| [Painting](https://www.urbancompany.com/mumbai-painting-shp-sku-survey) | Site consultation | Estimate visit only, no quote approval |
| [AC](https://www.urbancompany.com/mumbai-ac-service-repair) | Cleaning bundles, installation, diagnosis and refills | Cleaning only |
| [Fridge](https://www.urbancompany.com/mumbai-refrigerator-repair) | Diagnosis and coverage | Missing |
| [Electrician](https://www.urbancompany.com/mumbai-electrician-density) | Specific fixtures and consultations | General call-out |
| [Plumber](https://www.urbancompany.com/mumbai-plumbers-density) | Taps, drains, tanks and installations | General call-out and separate pump inspection |
| [Carpenter](https://www.urbancompany.com/mumbai-carpenters-density) | Specific furniture and fitting jobs | General call-out |
| [Purifiers](https://www.urbancompany.com/mumbai-ro-purchase) | Product model and options | Installation only, no product sales |
| [Smart locks](https://www.urbancompany.com/mumbai-epc-stores-smarthome) | Model-specific features | Installation only, no product sales |

## Untested on Urban Company

Signed-in identity, saved addresses, actual slot reservation, checkout payment, professional assignment, live updates, support claims, refunds, ratings, partner onboarding, payouts and administrator operations were not accessed. Public product descriptions are not proof that those flows have been tested.

## Recommended next acceptance tests

1. Two customer accounts cannot access each other's addresses or bookings.
2. A selected PIN code filters available services and qualified partners.
3. Two customers trying to claim the last slot see exactly one confirmation.
4. A provider inspection generates a quote that the customer can accept or decline before any charge.
5. A reschedule releases the previous slot only after the new one is reserved.
6. A cancelled prepaid booking creates one refund and a customer-visible status.
7. A completed job creates a receipt, review opportunity and eligible warranty window.

## 1.2.3 checkout iteration

Preserve the home/catalogue visual design. Split checkout into four explicit steps after cart and test verification: sample address, time, simulated payment and review. A successful submission shows a booking reference and routes to Bookings. Edits return to review without losing the other selections; decline/slot errors stay on review. The local cart and coupon survive restart in the same install. Address and verification remain session-only. CI acceptance tests cover cart persistence, review edit, declined payment retry and partner completion. No real identity, slot availability, payment or dispatch is added.
