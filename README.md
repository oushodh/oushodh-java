# Oushodh for Java

The official Java and Kotlin SDK for the [Oushodh](https://oushodh.dev) medicine data API: medicine data for
Bangladesh, checked against the DGDA register. Look up a medicine, search by brand or generic, page through the whole
list, and keep a copy in sync.

- Java 17 or newer. It works from Kotlin, and on Android with your own HTTP client (see [Android](#android)).
- One runtime library: [Jackson](https://github.com/FasterXML/jackson) 3 for JSON, plus the
  [JSpecify](https://jspecify.dev/) annotations, so Kotlin knows which values can be `null`.
- Requests go through the JDK's own `java.net.http.HttpClient`.
- A builder-style client with a blocking API. It is safe to share between threads.

The full API reference is at [oushodh.dev/docs](https://oushodh.dev/docs).

## Install

Install it from Maven Central.

Gradle (Kotlin DSL):

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("dev.oushodh:oushodh:0.6.0")
}
```

Maven:

```xml
<dependency>
  <groupId>dev.oushodh</groupId>
  <artifactId>oushodh</artifactId>
  <version>0.6.0</version>
</dependency>
```

## Quick start

Sign up at [app.oushodh.dev/sign-up](https://app.oushodh.dev/sign-up) with your email or Google. A new account starts
free: one key on a test app, 300 requests a month and 10 a minute. On the API keys page, add a test app, then make a
key for it. A key starts with `oush_` and is shown once. Keep it on your server: a key inside an app can
be copied out of it. A production app needs a plan; plans start at $5 a month ([pricing](https://oushodh.dev/pricing)).

```java
import dev.oushodh.Oushodh;
import dev.oushodh.models.MedicineCard;
import dev.oushodh.models.SearchResult;

Oushodh client = Oushodh.builder().apiKey("YOUR_API_KEY").build(); // or set OUSHODH_API_KEY and leave out apiKey

SearchResult<MedicineCard> result = client.search("napa 500", 5);

for (MedicineCard medicine : result.getItems()) {
    System.out.println(medicine.getId() + " " + medicine.getProductName() + " " + medicine.getGenericName());
}
```

From Kotlin, the getters read as properties:

```kotlin
val client = Oushodh.builder().build()

for (medicine in client.medicines(MedicineQuery().q("napa"))) {
    println("${medicine.id} ${medicine.productName}")
}
```

## Packages

| Package              | What it holds                                                                             |
| -------------------- | ----------------------------------------------------------------------------------------- |
| `dev.oushodh`        | `Oushodh`, the client, and `MedicineQuery`, `ManufacturerQuery`, the list options.      |
| `dev.oushodh.models` | `MedicineCard`, `ManufacturerCard`, `Medicine`, `MedicineDetail`, `Monograph`, `Prices`, `Manufacturer`, `LookupResult`, `Page`, `SearchResult` and `Meta`. |
| `dev.oushodh.errors` | `OushodhException` and one subclass per error family.                                     |
| `dev.oushodh.http`   | `Transport`, the interface that sends a request, and `JdkTransport`, the default.         |

## Configuration

The builder takes these options:

| Option       | Default                   | What it does                                                                         |
| ------------ | ------------------------- | ------------------------------------------------------------------------------------ |
| `apiKey`     | `OUSHODH_API_KEY`         | Your API key. With no key, `build()` throws `OushodhException`.                      |
| `baseUrl`    | `https://api.oushodh.dev` | Where the API is.                                                                    |
| `timeout`    | 30 seconds                | How long to wait for each request, as a `Duration`.                                  |
| `maxRetries` | `2`                       | Retries after a `429 rate_limited`, a `5xx` or a network error. `0` turns them off.  |
| `transport`  | a `JdkTransport`          | How requests are sent. Pass `new JdkTransport(yourHttpClient)` to use your own `HttpClient`. |

```java
Oushodh client = Oushodh.builder()
    .apiKey(System.getenv("OUSHODH_API_KEY"))
    .timeout(Duration.ofSeconds(10))
    .maxRetries(3)
    .build();
```

The client is safe to share between threads. Build one and keep it.

## Methods

| Method                                                                  | Route                              | Returns                      |
| ----------------------------------------------------------------------- | ---------------------------------- | ---------------------------- |
| `meta()`                                                                | `GET /v1/meta`                     | `Meta`                       |
| `listMedicines(query)`                                                  | `GET /v1/medicines`                | `Page<MedicineCard>`         |
| `medicines(query)`                                                      | `GET /v1/medicines`, each page     | `Iterable<MedicineCard>`     |
| `lookupMedicines(refs)`, `lookupMedicines(refs, expand)`                | `POST /v1/medicines/lookup`        | `LookupResult`               |
| `listManufacturers(query)`                                              | `GET /v1/manufacturers`            | `Page<ManufacturerCard>`     |
| `manufacturers(query)`                                                  | `GET /v1/manufacturers`, each page | `Iterable<ManufacturerCard>` |
| `getManufacturer(id)`                                                   | `GET /v1/manufacturers/{id}`       | `Manufacturer`               |
| `search(q)`, `search(q, limit)`, `search(query)`                        | `GET /v1/medicines/search`         | `SearchResult<MedicineCard>` |
| `searchByBarcode(code)`, `searchByBarcode(code, limit, offset, expand)` | `GET /v1/medicines/barcode`        | `SearchResult<Medicine>`     |
| `getMedicine(ref)`, `getMedicine(ref, expand)`                          | `GET /v1/medicines/{ref}`          | `MedicineDetail`             |
| `imageUrl(file)`                                                        | none                               | the picture's address        |
| `getImage(file)`                                                        | `GET /v1/images/{file}`            | the picture's bytes          |

Each model has a getter for every field the API documents. Money is a `BigDecimal` in taka (BDT), and times are
`Instant`s. A value no source gives is `null`. Fields the API adds later are kept in `getExtra()`, by their JSON name.

### Short and whole records

Lists and name search give a short record for each medicine, a `MedicineCard`: the ID, `uuid`, product name, brand,
strength, dosage form, generic name, manufacturer, price, `pricePer`, picture and the time it last changed. Never show
`getPrice()` without `getPricePer()`. A `ManufacturerCard` has the ID, name, medicine type, number of medicines and the
time it last changed.

`getMedicine`, `lookupMedicines` and `searchByBarcode` give whole medicines on every plan. On a paid plan
`listMedicinesFull`, `medicinesFull`, `searchFull`, `listManufacturersFull` and `manufacturersFull` give whole records.
They take the same queries. A free key gets `403 plan_required`.

A medicine's `getManufacturer()` has its ID and name; the other getters give `null`. On a paid plan, `expand` set to
`manufacturer` gives the whole manufacturer.

```java
SearchResult<Medicine> whole = client.searchFull(new SearchQuery("napa").expand("manufacturer"));
MedicineDetail one = client.getMedicine("MED-012933", "manufacturer");
```

### meta()

The account the key belongs to. Call it to check that a key works.

```java
Meta meta = client.meta();

System.out.println(meta.getClient() + " reads " + meta.getMedicines() + " medicines");
```

### listMedicines(query)

One page of medicines, in the order of their permanent number. `MedicineQuery` takes `limit` (1 to 10, default
10; a bigger number returns 10), `cursor`, `updatedSince`, `q` and five filters. Leave out what you do not need, or call `listMedicines()` with no
query.

- `generic`: only medicines with this generic name, written as `getGenericName()` gives it; any case.
- `form`: only medicines in this dosage form, written as `getDosageForm()` gives it; any case.
- `manufacturer`: only medicines of this manufacturer, by `getManufacturer().getId()`. A division's medicines count under its
  company.
- `type`: only medicines of this medicine system: `allopathic`, `homoeopathic`, `herbal`, `ayurvedic` or `unani`.
- `dgdaListed`: `true` keeps only medicines on the DGDA register. `false` keeps only those not on it.

Filters combine with each other, with `q` and with `updatedSince`, and are sent only when set.

```java
Page<MedicineCard> page = client.listMedicines(new MedicineQuery().limit(10).q("napa"));

System.out.println(page.getTotal() + " match, next cursor " + page.getNext());

Page<MedicineCard> tablets = client.listMedicines(new MedicineQuery().generic("Paracetamol").form("Tablet").manufacturer(7));
```

### medicines(query)

Every medicine that matches the query, page after page to the end. See [Paging](#paging).

```java
for (MedicineCard medicine : client.medicines(new MedicineQuery().q("paracetamol"))) {
    System.out.println(medicine.getProductName());
}
```

### lookupMedicines(refs)

Up to 10 medicines in one call. Each ref is an ID in any profile, an old ID, or a UUID. The items come back in the
order of the refs. A ref that names no medicine has a `null` medicine and an error: `not_found`, or `ambiguous` (a
display ID in more than one profile: send the UUID). The answer leaves out the monograph; use `getMedicine` for that.

Each ref counts as one request against the minute and the month, so a batch fits in what is left or is refused whole.
It is retried like any read. A custom `Transport` must override `post` (see [Android](#android)).

```java
LookupResult result = client.lookupMedicines(List.of("MED-012933", "01a1ba6f-f4d6-7143-ac84-9376f520eef8"));

for (LookupResult.Item item : result.getItems()) {
    if (item.getMedicine() != null) {
        System.out.println(item.getRef() + " " + item.getMedicine().getProductName());
    } else {
        System.out.println(item.getRef() + " " + item.getError().getCode());
    }
}
```

### listManufacturers(query) and manufacturers(query)

One page of manufacturers with at least one medicine, in ID order. `ManufacturerQuery` takes `limit` (1 to 10, default
10), `cursor` and `updatedSince`. `manufacturers()` pages to the end, as `medicines()` does.

```java
for (ManufacturerCard manufacturer : client.manufacturers(new ManufacturerQuery().limit(10))) {
    System.out.println(manufacturer.getId() + " " + manufacturer.getName() + " " + manufacturer.getMedicines());
}
```

### getManufacturer(id)

One manufacturer, with its profile and the other names it goes by. `id` is a medicine's `getManufacturer().getId()`; on a medicine, only the `id`
and the name are filled, so call this for the rest. An
unknown ID throws `NotFoundException`. `getAbout()` is `null` when there is no profile; `getAbout().isReviewed()` is
`false` while no person has checked the text.

```java
Manufacturer manufacturer = client.getManufacturer(39);

System.out.println(manufacturer.getName() + ", licence " + manufacturer.getLicence());
```

### search(q, limit) and search(query)

The best matches for what a person typed, best match first. `limit` is 1 to 10, and a bigger number returns 10.

```java
SearchResult<MedicineCard> result = client.search("napa extra", 10);

System.out.println(result.getTotal() + " match");
```

`search(new SearchQuery(q))` adds `offset` and the filters. `offset` skips that many of the best matches, so
`limit(10).offset(10)` gives matches 11 to 20. The filters are `form`, `manufacturer`, `type` and `dgdaListed`, as in
`listMedicines`. Each is sent only when set.

```java
SearchResult<MedicineCard> next =
    client.search(new SearchQuery("napa").limit(10).offset(10).form("Tablet").type("allopathic").dgdaListed(true));
```

`Medicine.getDisplayBrand()`, on a whole medicine, is the brand to show people. A card has `getBrand()`.

### getMedicine(ref)

One medicine with its medical text. `ref` is a medicine's ID in any profile, an old ID, or its UUID. The answer
always carries the medicine's current ID.

```java
MedicineDetail detail = client.getMedicine("MED-012933");
Monograph monograph = detail.getMonograph();

if (monograph != null) {
    System.out.println(monograph.getIndications());
}
```

### imageUrl(file) and getImage(file)

`imageUrl` builds the address of a picture. `getImage` downloads its bytes. Both take the file name, and neither
sends your key. See [Images](#images).

```java
String url = client.imageUrl("abc.jpg");
byte[] jpeg = client.getImage("abc.jpg");
```

## Search by barcode

Use `searchByBarcode` for exact GTIN lookup. Pass the digits as a string to preserve leading zeroes. The API validates the check digit and returns reviewed package matches only. `limit` is 1 to 10 (default 10), `offset` defaults to 0, and `expand` may be `manufacturer`. `expand` needs a paid plan: a free key gets `403 plan_required`, so leave it out.

```java
SearchResult<Medicine> result = client.searchByBarcode("036000291452");
```

The result uses the same `items` and `total` shape as medicine search. A match identifies a product/package; it does not verify a particular pack's authenticity, batch, or expiry.

## Paging

`listMedicines()` gives one page: `getItems()`, `getNext()` and `getTotal()`. Pass `getNext()` back as `cursor` for
the next page. It is `null` on the last page. A page holds 1 to 10 medicines (`limit`, default 10).

`medicines()` does this for you, page after page to the end. It fetches each page as the loop reaches it:

```java
for (MedicineCard medicine : client.medicines(new MedicineQuery().limit(10))) {
    save(medicine);
}
```

To get a `Stream`, use `StreamSupport.stream(client.medicines(query).spliterator(), false)`.

Search has no cursor. Page it with `offset`, or use `medicines(new MedicineQuery().q(...))` to read every match.

## Sync

Copy the whole database once, then fetch only what changed.

1. The first sync pages through `medicines()` to the end. Keep the `getLastUpdated()` of the newest medicine.
2. Each later sync passes that time as `updatedSince` and pages to the end. Medicines come oldest change first.

```java
Instant since = loadLastSync(); // null the first time

for (MedicineCard medicine : client.medicines(new MedicineQuery().limit(10).updatedSince(since))) {
    upsert(medicine.getUuid(), medicine);

    if (since == null || medicine.getLastUpdated().isAfter(since)) {
        since = medicine.getLastUpdated();
    }
}

storeLastSync(since);
```

`updatedSince` takes an `Instant`. The SDK sends it in UTC, in whole seconds, like `2026-11-08T09:30:00Z`. It means
"at or after", so the medicine that set the time comes back once more. Store each medicine by its `uuid`: it never
changes. Medicines are never deleted and IDs are never reused.

## Errors

The exceptions are in `dev.oushodh.errors`. Every one is an `OushodhException`, which is a `RuntimeException`. It
has `getStatus()` (the HTTP status), `getCode()` (the API's error code) and `getMessage()`. Match on the code or on
the class, never on the message: the message is for people and may change. When the answer is not JSON, the code is `null` and the message is
`HTTP <status>`.

| Class                       | Status | Code                                                                      |
| --------------------------- | ------ | ------------------------------------------------------------------------- |
| `BadRequestException`       | 400    | `bad_request`, `invalid_cursor`                                           |
| `AuthenticationException`   | 401    | `unauthorized`                                                            |
| `PermissionDeniedException` | 403    | `plan_required`, `plan_expired`                                           |
| `NotFoundException`         | 404    | `not_found`                                                               |
| `OushodhException`          | 413    | `body_too_large`                                                          |
| `RateLimitException`        | 429    | `rate_limited`, `quota_exceeded`, `daily_page_limit`, `daily_search_limit`, `sweep_paused`, `daily_limit` |
| `InternalServerException`   | 5xx    | `internal`, `busy` (503)                                                  |
| `ApiConnectionException`    | none   | none: the network failed                                                  |
| `ApiTimeoutException`       | none   | none: the request timed out                                               |

```java
try {
    medicine = client.getMedicine("MED-012933");
} catch (NotFoundException error) {
    medicine = null;
} catch (PermissionDeniedException error) {
    if ("plan_expired".equals(error.getCode())) {
        System.out.println("Renew your plan to read medicines.");
    }

    throw error;
}
```

No error message holds your key.

## Retries and rate limits

The SDK retries a `429 rate_limited`, a `5xx` and a network error up to `maxRetries` times. After a `5xx` or a
network error it waits a little longer each time, with jitter. It never retries any other `4xx`: they give the same
answer every time. Every route is a read (`lookupMedicines` is a `POST` that changes nothing), so a retry is always safe.

Your plan sets how many requests each key may make in a minute (60 a minute on Developer). It also sets how many
your account may make in a month.

An account with no plan is on the free tier: test apps only, one key, 10 requests a minute and 300 a month for the
whole account. On a plan, a test app's keys run at 10 a minute and share the plan's monthly requests.

- Over the minute's limit, the API answers `429 rate_limited`. The `Retry-After` header says how many seconds to wait.
  The SDK waits that long and tries again.
- `429 quota_exceeded` means the month's requests are used up. `Retry-After` runs to the start of next month.
- `429 daily_page_limit`, `daily_search_limit`, `sweep_paused` and `daily_limit` mean a daily cap. `Retry-After` runs to
  midnight in Bangladesh (Asia/Dhaka).
- For those five codes the SDK throws `RateLimitException` at once and does not wait. `getRetryAfter()` holds the
  seconds.

## Plans

Every plan reads the same medicines: lists, search, lookups by ID, images and `updated_since` sync. Plans differ in
requests a month, requests a minute per key, the number of API keys, and how many production apps the account may have
(Developer 1, Team up to 5, Custom as agreed in writing). The portal enforces the limit and answers `403 app_limit`.

`PermissionDeniedException` with the code `plan_required` means the call needs a paid plan: the manufacturer endpoints
and `expand=manufacturer`. With the code `plan_expired` it means the account's plan has ended, or a production app's key
has no plan: the free tier runs test apps only. The API no longer sends `plan_limit`.

## Images

`productImage` is the address of a medicine's picture. When it is under `/v1/images/`, Oushodh keeps the copy and
serves it with no key, so an `<img>` tag can show it. The file never changes, so it can be cached for a year.

```java
String url = medicine.getProductImage();

if (url != null && url.startsWith(client.imageUrl(""))) {
    byte[] jpeg = client.getImage(url.substring(url.lastIndexOf('/') + 1));
}
```

`getImage` takes the file name, not the whole address. Any other address belongs to the source, and it can move or
be removed.

## Android

Android has no `java.net.http`, so give the client a `Transport` built on the HTTP client your app uses. This one uses
OkHttp. Call the client off the main thread.

```kotlin
val http = OkHttpClient()

val client = Oushodh.builder()
    .apiKey(key)
    .transport { uri, headers, timeout ->
        val request = Request.Builder().url(uri.toString())
        headers.forEach { (name, value) -> request.header(name, value) }

        http.newBuilder().callTimeout(timeout).build().newCall(request.build()).execute().use { response ->
            Transport.Response(response.code, response.headers.toMultimap(), response.body.bytes())
        }
    }
    .build()
```

`Transport` has `get` and a `post` method with a default that throws. Override `post` to send a JSON body, or
`lookupMedicines` throws `UnsupportedOperationException`.

A transport throws an `InterruptedIOException`, such as a `SocketTimeoutException`, when a request times out, and any
other `IOException` when the network fails. OkHttp already does this.

## Develop

You need a JDK 17 or newer to run Gradle. The build uses a JDK 25 toolchain, and Gradle downloads it when you have
none. It compiles for Java 17.

```sh
./gradlew build          # format check, compile, tests
./gradlew spotlessApply  # format the code with google-java-format
./gradlew javadoc
```

The tests use a local HTTP server from the JDK. They never call the API.

## Release

For maintainers. Pushing a `v*` tag runs the release workflow, which publishes to Maven Central. The tag, `version`
in `gradle.properties` and `Oushodh.VERSION` must match. The workflow's comments list the repository secrets it needs.

## Links

- API documentation: [oushodh.dev/docs](https://oushodh.dev/docs)
- API keys: [app.oushodh.dev](https://app.oushodh.dev)
- Changes: [CHANGELOG.md](CHANGELOG.md)

## License

MIT. See [LICENSE](LICENSE).
