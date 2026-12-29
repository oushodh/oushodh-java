# Changelog

## 0.6.0 (29 Dec, 2026)

- **Breaking:** `listMedicines`, `medicines` and `search` give the new `MedicineCard`, and `listManufacturers` and
  `manufacturers` the new `ManufacturerCard`: the short records the API sends by default. API spec 1.20.0. `Medicine`
  extends `MedicineCard`.
- **Breaking:** `Page` and `SearchResult` take the type of their items, such as `Page<MedicineCard>`.
  `Page<ManufacturerCard>` replaces `ManufacturerPage`.
- **Breaking:** on `Manufacturer`, `getNames()`, `getMedicines()` and `getUpdatedAt()` can be `null`, and
  `getDgdaListed()` replaces `isDgdaListed()`. A medicine's manufacturer has only its ID and name unless you ask for more,
  so it no longer reads `false` or 0 for what the API did not send.
- Added `listMedicinesFull`, `medicinesFull`, `searchFull`, `listManufacturersFull` and `manufacturersFull` for whole
  records, on a paid plan.
- Added `expand` to `MedicineQuery` and `SearchQuery`, `getMedicine(ref, expand)` and `lookupMedicines(refs, expand)`.
  `manufacturer` gives the whole manufacturer, on a paid plan.
- Docs: `daily_search_limit`: a free or test key reached its searches for the day. It is not retried.
- Docs: the barcode call is in the list of methods, and the README says manufacturers.

How to upgrade: `brand`, `strength`, `dosageForm`, `price`, `pricePer`, `productImage` and the IDs are on the card.
For more, get one medicine with `getMedicine`, or call the `Full` method on a paid plan.

## 0.5.0 (21 Dec, 2026)

- `search(SearchQuery)` takes `offset` to page through the matches, and the filters `form`, `manufacturer`, `type` and `dgdaListed`.
- `MedicineQuery` takes `type` and `dgdaListed`.
- `Medicine.getDisplayBrand()`: the brand to show people. The API has always sent it.
- Docs and comments match the API: free plan 300 requests a month, pages and lookups of at most 10, `403 app_limit`, no Agency plan.
- Document every API error code. `daily_page_limit`, `sweep_paused` and `daily_limit` are not retried, like `quota_exceeded`.
- Add `searchByBarcode` for exact GTIN lookup with paging and manufacturer expansion.

## 0.4.0 (2 Dec, 2026)

- **Breaking:** `Medicine.getManufacturer()` is now the `Manufacturer` object (what `getManufacturer(id)` answers), or
  `null` when a medicine has none. Migrate: read `getManufacturer().getName()`, null-safe.
- **Breaking:** removed `Medicine.getManufacturerId()`. Read `getManufacturer().getId()`.

## 0.3.0 (2 Dec, 2026)

- Added `lookupMedicines(refs)`: up to 100 medicines by ID, old ID or UUID in one `POST /v1/medicines/lookup`. A ref
  that names no medicine comes back with a `null` medicine and an error (`not_found` or `ambiguous`). Each ref counts
  as one request.
- Added `listManufacturers()`, `manufacturers()` (pages to the end) and `getManufacturer(id)`, with the models
  `Manufacturer`, `ManufacturerPage` and `LookupResult`, and `ManufacturerQuery`.
- `MedicineQuery` takes `generic`, `form` and `manufacturer` filters.
- `Medicine.getManufacturerId()`: the manufacturer's ID for `getManufacturer(id)`.
- `Transport` has a `post` method, which `JdkTransport` implements. The default throws, so a transport written as a
  lambda still compiles; override it to use `lookupMedicines`.
- Removed the deprecated `plan_limit` code from the docs. An unknown code is still read as before.

## 0.2.0 (29 Nov, 2026)

- Removed `Medicine.getSourceUrl()`. The API no longer sends `source_url`, the page a record was read from.
- Every picture in `product_image` and `images` is one Oushodh keeps, at `/v1/images/<sha256>.<jpg|png|webp>`: a picture can now be PNG or WebP as well as JPEG. The address of a picture at its source is never given.
- `price_source` and each price's and monograph's `source` are `dgda` or `other`.

## 0.1.0 (12 Nov, 2026)

- First version of the Java SDK for the Oushodh API `/v1`. It runs on Java 17 or later and from Kotlin.
- `Oushodh` client, made with `Oushodh.builder()`: `meta()`, `listMedicines()`, `medicines()` (pages to the end),
  `search()`, `getMedicine()`, `imageUrl()` and `getImage()`.
- Packages: `Oushodh` and `MedicineQuery` in `dev.oushodh`, the models in `dev.oushodh.models`, the exceptions in
  `dev.oushodh.errors`, and `Transport` and `JdkTransport` in `dev.oushodh.http`.
- Models for `Medicine`, `MedicineDetail`, `Monograph`, `Page`, `SearchResult`, `Meta` and `Prices`. Unknown fields
  are kept in `getExtra()`.
- Exceptions by family, each with `getStatus()`, `getCode()` and `getMessage()`.
- Retries on `429 rate_limited` (honours `Retry-After`), `5xx` and network errors.
- A `Transport` interface, so Android apps can send requests with their own HTTP client.
