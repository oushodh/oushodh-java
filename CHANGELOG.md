# Changelog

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
