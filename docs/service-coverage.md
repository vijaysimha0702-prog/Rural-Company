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

## Bengaluru painting audit — 2027-01-02 IST

Source A: https://www.urbancompany.com/bangalore-painting-shp-sku (public indexed catalogue, crawled today). All UC amounts are displayed starting INR prices; location, offers, material and surface choices may change totals. Rural amounts are proposed demo starting estimates only, not validated against current app code or costs. All rows: listing compared; exact options, fees, inclusions/exclusions, implementation and tests pending. Add controls visible, not exercised.

| Subcategory | Package | UC INR | Rural proposed INR | Displayed duration |
|---|---|---:|---:|---|
| Walls | 1 wall | 2499 | 2399 | 9 h |
| Walls | 2+ walls | 3999 | 3799 | 2 d |
| Room | Bedroom | 5499 | 5299 | 2 d |
| Room | Living room | 6999 | 6699 | 2 d |
| Room | Living + dining | 9999 | 9599 | 2 d |
| Room | Lobby | 3999 | 3799 | 2 d |
| Room | Kitchen | 3499 | 3299 | 2 d |
| Room | Bathroom | 2999 | 2899 | 9 h |
| Room | Storage | 2999 | 2899 | 9 h |
| Room | Laundry area | 2999 | 2899 | 9 h |
| Room | Balcony | 3999 | 3799 | 9 h |
| Exterior | Terrace/exterior | 1999 | 1899 | 9 h |
| Multiroom | 2 rooms | 9999 | 9599 | 3 d |
| Multiroom | 3 rooms | 13999 | 13499 | 3 d |
| Fixtures | Door | 2199 | 2099 | 9 h |
| Fixtures | Grill | 1999 | 1899 | 3 h |
| Fixtures | Cabinet | 1999 | 1899 | 3 h |
| Fixtures | Metal gate | 2499 | 2399 | 9 h |
| Waterproofing | Wall | 4998 | 4799 | 9 h |
| Waterproofing | Terrace | 5499 | 5299 | 9 h |
| Grouting | Tile | 2399 | 2299 | 3 h |
| Full home | Unfurnished 1 BHK | 12749 | 12299 | 9 h |
| Full home | Unfurnished 2 BHK | 20499 | 19999 | 3 d |
| Full home | Unfurnished 3 BHK | 25999 | 24999 | 4 d |
| Full home | Furnished 1 BHK | 16499 | 15999 | 3 d |
| Full home | Furnished 2 BHK | 21999 | 20999 | 4 d |
| Full home | Furnished 3 BHK | 32499 | 30999 | 5 d |
| Full home | 4 BHK | 43999 | 41999 | 6 d |

Source B: https://www.urbancompany.com/bangalore-painting-rentals (indexed three months ago): wall panel/texture/moulding consultation INR 49, 10 min; proposed Rural demo INR 49. Published process: site survey, itemized quote, schedule, final inspection. Published minimum project above INR 25,000; 35% advance and 65% on completion; cancellation INR 1,000 outside free window. Recheck terms before implementation. No real payments. Source C: https://www.urbancompany.com/bangalore-painting-shp-sku-survey (crawled today): painting consultation INR 49, 60 min; proposed INR 49. Source D: https://www.urbancompany.com/bangalore-painting-shp-fulfilment (crawled yesterday): material/finish options visible, but pricing unit and exact options not verified; do not import as package prices. Wall waterproofing excludes active leaks per source A. Full-home 1–3 BHK scope lists bedrooms, living room, kitchen and corresponding bathrooms. Remaining scope and warranty unverified.

Rural design backlog: separate survey and quote from fixed-price cart; store surface, room count, finish, material scope, quote revisions, customer acceptance, multi-day scheduling and final inspection. Partner sees agreed scope, address, schedule and completion checklist. Test quote changes, authorization, duplicate booking prevention, cancellation and simulated payment only. Actual checkout, partner screens, reviews and availability not verified. Existing CI run 53124800091 succeeded for e8c8d89; no new app tests or release verified for this audit. Keep farm services intact.

## Bengaluru smart products audit — 2027-01-02 IST

Public store https://www.urbancompany.com/bangalore/store (indexed today); smart-lock category https://www.urbancompany.com/bangalore-epc-stores-smarthome (indexed yesterday). Prices in INR, starting prices except video demo. Different storefronts disagree; do not collapse them into a single quote. Rural proposed product rates are deferred until procurement costs are known; demo video consultation proposed INR 19. All rows listing compared only; implementation and tests pending.

| Product/variant | Store INR | Category INR | Duration | Rural proposed INR |
|---|---:|---:|---|---|
| Lock Pro | 18499 | 17299 | Unknown | TBD |
| Lock Ultra | 25999 | 24999 | Unknown | TBD |
| Purifier M0 | 12499 | Unknown | Unknown | TBD |
| Purifier M1 | 14999 | Unknown | Unknown | TBD |
| Purifier M1 Pro | 16699 | Unknown | Unknown | TBD |
| Purifier M2 Pro | 18199 | Unknown | Unknown | TBD |
| Purifier M3 | 21199 | Unknown | Unknown | TBD |
| Purifier M3 Pro | 25199 | Unknown | Unknown | TBD |
| Purifier video demo | 19 | Unknown | 20 min | 19 |

Product pages https://www.urbancompany.com/native/smart-locks/pro and https://www.urbancompany.com/native/smart-locks/ultra (indexed today) show tax-inclusive prices INR 18999 and 26999 respectively, two finishes each, and three-year warranty. Pro page advertises included installation, wooden doors 30–60 mm thick, clearance above 80 mm, excludes metal/glass, sliding and double doors. Ultra installation scope and fees not confirmed. Store shows Add and two options for hardware; exact option prices, cart behavior, address availability, checkout fees, slot, payment and partner screens not exercised. Do not treat product price as installation labour price.

Proposed Rural original workflow: separate hardware and labour line items, compatibility questionnaire, technician fit assessment, serial-number handover, warranty record, simulated payment and refund on incompatibility; never collect customer unlock credentials. Test variant identity, quantity, server price validation, role authorization, cancellation and duplicate booking. No product procurement or real payment. Main e8c8d8979fab73b73957836ae73ea5378dee27e9 push runs 53202677098 and 53124800091 completed successfully; no new application tests performed. Remaining: smart AC, purifier installation/service variants, exact product options, fees and implementation.
