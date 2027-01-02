# Service coverage tracker — 2027-01-01 (India)

Purpose: research the public catalogue by city, then implement original Rural Company test services with clear booking choices. Prices can vary by address, time and promotions. A reference is not a guaranteed live quote. No external reviews, availability or images are imported. Every pending item needs review, variant-level price evidence where accessible, original scope, exclusions, end-to-end tests and a published release.

| Area | Coverage state | Next audit |
|---|---|---|
| Electrician | 9 grouped job sections; partial screenshot-based rates | Research remaining variants, combos, fees and exact options |
| AC care | Package choice for 1–9 units, install/repair/removal | Recheck city rates and gas refill variants |
| Plumber | First public Bengaluru catalogue audit; 9 job sections, 7 existing variants plus 18 new tasks | More toilet, leakage, grouting, drainage, tank and appliance variants; all package prices and fees |
| Carpenter | First public Bengaluru catalogue audit; 8 sections, 6 existing variants plus 13 new tasks | Shelves, cabinets, windows, assembly sizes, mesh, locks, repair variants and fees |
| Cleaning / home help | Initial demo categories | Bathroom, kitchen, upholstery, full-house sizes, recurring housekeeping |
| Pest control | Initial demo | Pests, house size, treatment visits and warranty |
| Women's salon and spa | Initial demo | Waxing, threading, facial, mani/pedi, hair services, massage, packages |
| Men's grooming and massage | Initial demo | Haircut, beard, skincare, grooming and massage packages |
| Appliances / smart home | Initial diagnostics | Refrigerator, washer, microwave, geyser, TV, chimney, purifier, lock and device installation |
| Painting / wall work | Estimate | Consultation, rooms, finish, surface, quote and scheduling |
| Rural farm/solar/pumps | Rural-specific demo | Expand original rural offerings, not competitor substitutes |

## Public research sources

Viewed 2027-01-01, local India date. [Bengaluru plumber](https://www.urbancompany.com/bangalore-plumbers) lists taps, toilets, showers, accessories, basins, drains, appliance connections, tanks/motors and consultation; Majestic [local listing](https://www.urbancompany.com/bangalore-plumbers-majestic) shows different starting rates. [Bengaluru carpenter](https://www.urbancompany.com/bangalore-carpenters) shows door, cupboard/drawer, decor, shelf/cabinet, locks/hinges, curtain/window, furniture repair/assembly and additional sections. Individual variant prices behind interactive Add controls, final checkout fees, availability and all package/quote details were not verified. Rural scopes are original, test only. Where the source shows a starting rate, the Rural rate uses it as a proposed starting labour rate, not a claim of exact variant parity. Existing test services retain their prices.

| Rural ID | Task | Rural test price | Price basis |
|---|---|---:|---|
| 226 | Standard tap fault repair | ₹129 | Bengaluru starting-rate reference |
| 227 | Mixer tap fault inspection | ₹249 | Rural demo |
| 228 | Standard tap fitting | ₹129 | Bengaluru starting-rate reference |
| 229 | Tap aerator fitting | ₹49 | Bengaluru starting-rate reference |
| 230 | Toilet hand spray fitting | ₹199 | Bengaluru starting-rate reference |
| 231 | Toilet seat fitting | ₹149 | Bengaluru reference |
| 232 | External cistern replacement | ₹449 | Bengaluru reference |
| 233 | External cistern fault repair | ₹199 | Bengaluru starting-rate reference |
| 234 | Shower mixer fitting | ₹389 | Bengaluru reference |
| 235 | Shower filter fitting | ₹129 | Bengaluru reference |
| 236 | Shower head fault repair | ₹99 | Bengaluru reference |
| 237 | Soap holder fitting | ₹99 | Bengaluru reference |
| 238 | Towel holder fitting | ₹99 | Bengaluru starting-rate reference |
| 239 | Basin drain clearing | ₹199 | Bengaluru reference |
| 240 | Basin fitting | ₹479 | Bengaluru reference |
| 241 | Drain cover fitting | ₹149 | Bengaluru reference |
| 242 | Washing machine inlet connection | ₹199 | Rural demo |
| 243 | Water tank float valve inspection | ₹249 | Rural demo |
| 244 | Basic wooden door adjustment | ₹99 | Bengaluru starting-rate reference |
| 245 | Replacement wooden door fitting | ₹999 | Bengaluru starting-rate reference |
| 246 | Door latch adjustment | ₹99 | Bengaluru starting-rate reference |
| 247 | Basic door lock replacement | ₹129 | Bengaluru starting-rate reference |
| 248 | Cupboard hinge adjustment | ₹89 | Bengaluru starting-rate reference |
| 249 | Drawer runner adjustment | ₹89 | Bengaluru starting-rate reference |
| 250 | Cupboard lock fitting | ₹49 | Bengaluru starting-rate reference |
| 251 | Small wall decoration mounting | ₹79 | Bengaluru starting-rate reference |
| 252 | Mirror mounting | ₹149 | Bengaluru starting-rate reference |
| 253 | Ceiling fastener fitting | ₹99 | Bengaluru reference |
| 254 | Wooden bed adjustment | ₹199 | Bengaluru starting-rate reference |
| 255 | Furniture floor protector fitting | ₹49 | Bengaluru starting-rate reference |
| 256 | Furniture castor fitting | ₹119 | Bengaluru reference |

All 31 new tasks use the existing quantity controls, cart, address/slot/payment review and partner booking flow. Source rates cannot guarantee actual dispatch or availability. Security and test-payment limitations remain. Test status: workflow pending after commit; do not mark published until CI passes.

## Ongoing process

Hourly: check outstanding CI first; if it fails, fix the root cause. Pick one category or missing subsection, capture facts and evidence, update this log with a dated entry, add services and grouping, test checkout and partner lifecycle. Preserve IDs and data. Existing Firebase catalog rows stay intact; only missing catalogue entries are added by the release pipeline.

## Purifier variants — development batch, 2027-01-02 (India)

Eight original demo-rate services added without changing existing IDs or rates. Related public catalogue URLs: https://www.urbancompany.com/bangalore-pureit-ro-repair and https://www.urbancompany.com/bangalore-air-purifier (reported in the earlier audit; not re-fetched in this development batch). No new competitor price validation in this batch; the following are Rural demo labour rates, not checkout totals or promises of availability. Filter kits and membranes are explicitly excluded from the fitting price.

| Rural ID | Variant | Demo rate | Duration (demo) | Status |
|---|---|---:|---:|---|
| 257 | Wall-mounted purifier fitting | ₹449 | 60 min | Implemented; CI pending |
| 258 | Under-counter purifier fitting | ₹599 | 75 min | Implemented; CI pending |
| 259 | RO repair inspection | ₹279 | 45 min | Implemented; CI pending |
| 260 | RO filter assessment | ₹279 | 45 min | Implemented; CI pending |
| 261 | RO filter and membrane fitting | ₹399 | 75 min | Implemented; CI pending |
| 262 | RO water flow check | ₹249 | 30 min | Implemented; CI pending |
| 263 | Air purifier filter cleaning | ₹379 | 30 min | Implemented; CI pending |
| 264 | Air purifier internal cleaning | ₹749 | 75 min | Implemented; CI pending |

Customer: options, quantity, coupon, cart, checkout, persisted booking. Partner: same booked item names and quantities, price, acceptance and completion through existing workflows. Unit and API regressions cover a mixed purifier cart; device/CI results pending. Exact local retailer fees, hardware compatibility, parts procurement, checkout and warranty evidence remain open. Existing farm services, signing and Firebase rules are unchanged.

## Bengaluru cleaning evidence — 2027-01-02

Public listing audit only; source: https://www.urbancompany.com/bangalore-professional-home-cleaning (city), https://www.urbancompany.com/bangalore-professional-home-cleaning-whitefield (Whitefield), https://www.urbancompany.com/bangalore (landing). INR; starting rates are not checkout totals. Proposed Rural demo rates below are research proposals only, not changes to existing catalogue.

| Package | City displayed | Whitefield displayed | Duration | Proposed demo | Implementation/test |
|---|---:|---:|---|---:|---|
| Empty apartment | 3199 | 3399 | 180 min | 3199 | Not compared to code; pending |
| Furnished apartment | 3499 | 3699 | 225 min | 3499 | Pending |
| Empty bungalow | 3999 | 4199 | 300 min | 3999 | Pending |
| Furnished bungalow | 4399 | 4599 | 350 min | 4399 | Pending |
| Custom partial home | 2348 | Not verified | 165 min | 2348 | Pending |
| Custom living/bedroom/balcony | 2799 | Not verified | 135 min | 2799 | Pending |

Full home scope includes room and wet-area cleaning, floor machine scrubbing and overhead dusting; bungalow scope also covers outdoor attached areas. Exact room counts, exclusions, equipment requirements, final fees, address/slot/payment, partner workflow and post-service screens remain unverified. City landing also advertises two-bathroom intensive cleaning at 958 (reference 1098), 70 min; fabric sofa cleaning from 399, 45 min; fan cleaning 99, 10 or 15 min depending on listing. These are not yet variant-level comparisons. Housekeeping, car cleaning, laptop repair, stove repair, wall panels, women's hair studio and Native AC are additional discovery items to track. No live arrival time or review claim. No code or release changes in this research batch.

Prior purifier commit 45f64611c6526f29f062f7cd8583d2ddd0ca486a: GitHub Actions run 53243576750 completed successfully; individual release and device verification must be assessed from job steps, not inferred from overall status.
