package dev.oushodh;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import dev.oushodh.errors.ApiConnectionException;
import dev.oushodh.errors.ApiTimeoutException;
import dev.oushodh.errors.AuthenticationException;
import dev.oushodh.errors.InternalServerException;
import dev.oushodh.errors.NotFoundException;
import dev.oushodh.errors.OushodhException;
import dev.oushodh.errors.RateLimitException;
import dev.oushodh.http.Transport;
import dev.oushodh.models.LookupResult;
import dev.oushodh.models.Manufacturer;
import dev.oushodh.models.ManufacturerCard;
import dev.oushodh.models.Medicine;
import dev.oushodh.models.MedicineCard;
import dev.oushodh.models.MedicineDetail;
import dev.oushodh.models.Meta;
import dev.oushodh.models.Page;
import dev.oushodh.models.SearchResult;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OushodhTest {
  private static final String KEY = "oush_test_123";

  private static final String MEDICINE =
      """
      {
        "id": "MED-012933",
        "uuid": "01a1ba6f-f4d6-7143-ac84-9376f520eef8",
        "brand": "Napa",
        "display_brand": "Napa",
        "category": null,
        "product_name": "Napa 500 mg Tablet",
        "product_image": "https://api.oushodh.dev/v1/images/abc.jpg",
        "images": ["https://api.oushodh.dev/v1/images/abc.jpg"],
        "unit": "Strip",
        "size": "10 Tablets",
        "price": 1.2,
        "price_per": "unit",
        "price_source": "dgda_price",
        "unit_prices": [{"size": "15 gm in Tube Pack", "price": 3.5}],
        "prices": {
          "currency": "BDT",
          "unit": {"amount": 1.2, "source": "dgda_price"},
          "sizes": [{"size": null, "amount": 3.5, "source": "dgda_price"}],
          "strip": {"amount": 12, "units": 10, "source": "dgda_price", "strip_note": "new"},
          "packs": [{"amount": 120, "units": null, "label": "100's pack", "source": "dgda_price"}]
        },
        "description_en": null,
        "description_bn": null,
        "dosage_form": "Tablet",
        "strength": "500 mg",
        "generic_name": "Paracetamol",
        "manufacturer": {
          "id": 7,
          "name": "Beximco Pharmaceuticals PLC.",
          "names": [{"name": "Beximco Pharma", "role": "name"}],
          "about": {"paragraphs": ["One."], "reviewed": false}
        },
        "last_updated": "2026-11-09T15:27:34Z",
        "dgda_listed": true,
        "medicine_type": "allopathic",
        "added_later": {"kept": true}
      }
      """;

  private HttpServer server;
  private ExecutorService executor;
  private final Deque<Reply> replies = new ConcurrentLinkedDeque<>();
  private final List<Request> requests = new CopyOnWriteArrayList<>();

  private record Reply(int status, byte[] body, Map<String, String> headers, long delayMillis) {
    static Reply json(int status, String body) {
      return new Reply(status, body.getBytes(StandardCharsets.UTF_8), Map.of(), 0);
    }

    static Reply error(int status, String code) {
      return json(
          status, "{\"error\":{\"code\":\"" + code + "\",\"message\":\"Says " + code + "\"}}");
    }

    Reply header(String name, String value) {
      return new Reply(status, body, Map.of(name, value), delayMillis);
    }
  }

  private record Request(String method, String path, String query, Headers headers, String body) {}

  @BeforeEach
  void start() throws IOException {
    executor = Executors.newCachedThreadPool();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.setExecutor(executor);
    server.createContext(
        "/",
        exchange -> {
          requests.add(
              new Request(
                  exchange.getRequestMethod(),
                  exchange.getRequestURI().getRawPath(),
                  exchange.getRequestURI().getRawQuery(),
                  exchange.getRequestHeaders(),
                  new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));

          Reply reply = replies.isEmpty() ? Reply.error(500, "internal") : replies.poll();

          sleep(reply.delayMillis());
          reply.headers().forEach(exchange.getResponseHeaders()::add);
          exchange.sendResponseHeaders(reply.status(), reply.body().length);

          try (OutputStream body = exchange.getResponseBody()) {
            body.write(reply.body());
          }
        });
    server.start();
  }

  @AfterEach
  void stop() {
    server.stop(0);
    executor.shutdownNow();
  }

  private Oushodh client() {
    return client(2);
  }

  private Oushodh client(int maxRetries) {
    return Oushodh.builder()
        .apiKey(KEY)
        .baseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/")
        .maxRetries(maxRetries)
        .build();
  }

  private static String page(String next, String... ids) {
    List<String> items = new ArrayList<>();

    for (String id : ids) {
      items.add(MEDICINE.replace("MED-012933", id));
    }

    String cursor = next == null ? "null" : "\"" + next + "\"";

    return "{\"items\":[" + String.join(",", items) + "],\"next\":" + cursor + ",\"total\":3}";
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  @Test
  void metaSendsTheKeyAndReadsTheAccount() {
    replies.add(
        Reply.json(
            200,
            "{\"client\":\"Acme\",\"id_profile\":\"MED\",\"medicines\":58937,"
                + "\"last_import\":\"2026-11-09T15:27:40Z\"}"));

    Meta meta = client().meta();
    Request request = requests.get(0);

    assertEquals("/v1/meta", request.path());
    assertNull(request.query());
    assertEquals("Bearer " + KEY, request.headers().getFirst("Authorization"));
    assertEquals("application/json", request.headers().getFirst("Accept"));
    assertEquals(
        "oushodh-java/" + System.getProperty("oushodh.version"),
        request.headers().getFirst("User-Agent"));
    assertEquals("Acme", meta.getClient());
    assertEquals("MED", meta.getIdProfile());
    assertEquals(58937, meta.getMedicines());
    assertEquals(Instant.parse("2026-11-09T15:27:40Z"), meta.getLastImport());
  }

  @Test
  void listMedicinesFullSendsEveryParameterAndReadsTheMedicine() {
    replies.add(Reply.json(200, page(null, "MED-012933")));

    Page<Medicine> result =
        client()
            .listMedicinesFull(
                new MedicineQuery()
                    .limit(10)
                    .cursor("abc")
                    .updatedSince(Instant.parse("2026-11-08T09:30:00.789Z"))
                    .q("napa 500")
                    .expand("manufacturer"));
    Request request = requests.get(0);
    Medicine medicine = result.getItems().get(0);

    assertEquals("/v1/medicines", request.path());
    assertEquals(
        "limit=10&cursor=abc&updated_since=2026-11-08T09%3A30%3A00Z&q=napa%20500"
            + "&expand=manufacturer&view=full",
        request.query());
    assertNull(result.getNext());
    assertEquals(3, result.getTotal());
    assertEquals("MED-012933", medicine.getId());
    assertEquals("Napa 500 mg Tablet", medicine.getProductName());
    assertNull(medicine.getCategory());
    assertEquals(new BigDecimal("1.2"), medicine.getPrice());
    assertEquals(new BigDecimal("3.5"), medicine.getUnitPrices().get(0).getPrice());
    assertEquals("BDT", medicine.getPrices().getCurrency());
    assertEquals(new BigDecimal("1.2"), medicine.getPrices().getUnit().getAmount());
    assertNull(medicine.getPrices().getSizes().get(0).getSize());
    assertEquals(new BigDecimal("10"), medicine.getPrices().getStrip().getUnits());
    assertEquals("100's pack", medicine.getPrices().getPacks().get(0).getLabel());
    assertNull(medicine.getPrices().getPacks().get(0).getUnits());
    assertEquals(Instant.parse("2026-11-09T15:27:34Z"), medicine.getLastUpdated());
    assertTrue(medicine.isDgdaListed());
    assertEquals("allopathic", medicine.getMedicineType());
    assertEquals(7, medicine.getManufacturer().getId());
    assertEquals("Beximco Pharmaceuticals PLC.", medicine.getManufacturer().getName());
    assertEquals("Beximco Pharma", medicine.getManufacturer().getNames().get(0).getName());
    assertEquals(List.of("One."), medicine.getManufacturer().getAbout().getParagraphs());
    assertEquals(Map.of("kept", true), medicine.getExtra().get("added_later"));
    assertEquals("new", medicine.getPrices().getStrip().getExtra().get("strip_note"));
  }

  @Test
  void medicinesPagesToTheEnd() {
    replies.add(Reply.json(200, page("c1", "MED-1", "MED-2")));
    replies.add(Reply.json(200, page("c2")));
    replies.add(Reply.json(200, page(null, "MED-3")));

    List<String> ids = new ArrayList<>();

    for (MedicineCard medicine : client().medicines(new MedicineQuery().limit(2).q("napa"))) {
      ids.add(medicine.getId());
    }

    assertEquals(List.of("MED-1", "MED-2", "MED-3"), ids);
    assertEquals(3, requests.size());
    assertEquals("limit=2&q=napa", requests.get(0).query());
    assertEquals("limit=2&cursor=c1&q=napa", requests.get(1).query());
    assertEquals("limit=2&cursor=c2&q=napa", requests.get(2).query());
  }

  @Test
  void searchSendsQAndLimit() {
    replies.add(Reply.json(200, "{\"items\":[" + MEDICINE + "],\"total\":41}"));

    SearchResult<MedicineCard> result = client().search("napa 500", 5);

    assertEquals("/v1/medicines/search", requests.get(0).path());
    assertEquals("q=napa%20500&limit=5", requests.get(0).query());
    assertEquals(41, result.getTotal());
    assertEquals("Napa", result.getItems().get(0).getBrand());
  }

  @Test
  void searchSendsOffsetAndTheFiltersOnlyWhenSet() {
    replies.add(Reply.json(200, "{\"items\":[],\"total\":0}"));
    replies.add(Reply.json(200, "{\"items\":[],\"total\":0}"));

    client()
        .search(
            new SearchQuery("napa")
                .limit(10)
                .offset(20)
                .form("Tablet")
                .manufacturer(42)
                .type("allopathic")
                .dgdaListed(false));
    client().search(new SearchQuery("napa"));

    assertEquals(
        "q=napa&limit=10&offset=20&form=Tablet&manufacturer=42&type=allopathic&dgda_listed=false",
        requests.get(0).query());
    assertEquals("q=napa", requests.get(1).query());
  }

  @Test
  void searchWithoutTheNewArgumentsSendsTheSameRequest() {
    replies.add(Reply.json(200, "{\"items\":[],\"total\":0}"));
    replies.add(Reply.json(200, "{\"items\":[],\"total\":0}"));

    client().search("napa");
    client().search("napa", 5);

    assertEquals("q=napa", requests.get(0).query());
    assertEquals("q=napa&limit=5", requests.get(1).query());
  }

  @Test
  void listMedicinesSendsTypeAndDgdaListed() {
    replies.add(Reply.json(200, page(null)));

    client().listMedicines(new MedicineQuery().type("herbal").dgdaListed(true));

    assertEquals("type=herbal&dgda_listed=true", requests.get(0).query());
  }

  @Test
  void displayBrandIsReadWhenPresentNullOrAbsent() {
    String nulled = MEDICINE.replace("\"display_brand\": \"Napa\"", "\"display_brand\": null");
    String absent = MEDICINE.replaceAll("\\s*\"display_brand\": \"Napa\",", "");
    replies.add(Reply.json(200, "{\"items\":[" + MEDICINE + "],\"total\":1}"));
    replies.add(Reply.json(200, "{\"items\":[" + nulled + "],\"total\":1}"));
    replies.add(Reply.json(200, "{\"items\":[" + absent + "],\"total\":1}"));

    assertEquals(
        "Napa", client().searchFull(new SearchQuery("napa")).getItems().get(0).getDisplayBrand());
    assertNull(client().searchFull(new SearchQuery("napa")).getItems().get(0).getDisplayBrand());
    assertNull(client().searchFull(new SearchQuery("napa")).getItems().get(0).getDisplayBrand());
  }

  @Test
  void aMedicineWithoutAManufacturerReadsNull() {
    String none =
        MEDICINE.replaceAll(
            "(?s)\"manufacturer\": \\{.*?\\},\\n(\\s+\"last_updated\")",
            "\"manufacturer\": null,\n$1");
    replies.add(Reply.json(200, "{\"items\":[" + none + "],\"total\":1}"));

    assertNull(client().search("napa", 5).getItems().get(0).getManufacturer());
  }

  private static final String CARD =
      """
      {
        "id": "MED-012933",
        "uuid": "01a1ba6f-f4d6-7143-ac84-9376f520eef8",
        "product_name": "Napa 500 mg Tablet",
        "brand": "Napa",
        "strength": "500 mg",
        "generic_name": "Paracetamol",
        "manufacturer": {"id": 7, "name": "Beximco Pharmaceuticals PLC."},
        "price": 1.2,
        "price_per": "unit",
        "product_image": null,
        "last_updated": "2026-11-09T15:27:34Z"
      }
      """;

  @Test
  void listsAndSearchReadCardsAndWholeRecords() {
    String items = "{\"items\":[" + CARD + "," + MEDICINE + "],\"next\":null,\"total\":2}";
    replies.add(Reply.json(200, items));
    replies.add(Reply.json(200, items));

    for (List<MedicineCard> cards :
        List.of(client().listMedicines().getItems(), client().search("napa").getItems())) {
      MedicineCard card = cards.get(0);

      assertEquals("Napa", card.getBrand());
      assertEquals("500 mg", card.getStrength());
      assertEquals(new BigDecimal("1.2"), card.getPrice());
      assertEquals("unit", card.getPricePer());
      assertEquals(Instant.parse("2026-11-09T15:27:34Z"), card.getLastUpdated());
      // The card above leaves dosage_form out.
      assertNull(card.getDosageForm());
      assertEquals("Tablet", cards.get(1).getDosageForm());
      assertEquals("Strip", cards.get(1).getExtra().get("unit"));
    }

    assertNull(requests.get(0).query());
    assertEquals("q=napa", requests.get(1).query());
  }

  @Test
  void aShortManufacturerHasNoFalseDefaults() {
    replies.add(Reply.json(200, CARD));

    Manufacturer manufacturer = client().getMedicine("MED-012933").getManufacturer();

    assertEquals(7, manufacturer.getId());
    assertEquals("Beximco Pharmaceuticals PLC.", manufacturer.getName());
    assertNull(manufacturer.getDgdaListed());
    assertNull(manufacturer.getMedicines());
    assertNull(manufacturer.getNames());
    assertNull(manufacturer.getUpdatedAt());
  }

  @Test
  void manufacturerListsReadCards() {
    replies.add(
        Reply.json(
            200,
            "{\"items\":[{\"id\":7,\"name\":\"B\",\"medicine_type\":null,\"medicines\":120,"
                + "\"updated_at\":\"2026-11-09T15:27:34Z\"}],\"next\":null,\"total\":1}"));

    ManufacturerCard card = client().listManufacturers().getItems().get(0);

    assertNull(requests.get(0).query());
    assertEquals(120, card.getMedicines());
    assertNull(card.getMedicineType());
  }

  @Test
  void fullLoopsAskForWholeRecordsOnEveryPage() {
    replies.add(Reply.json(200, page("c1", "MED-1")));
    replies.add(Reply.json(200, page(null, "MED-2")));
    replies.add(Reply.json(200, "{\"items\":[" + MANUFACTURER + "],\"next\":\"c1\",\"total\":2}"));
    replies.add(Reply.json(200, "{\"items\":[],\"next\":null,\"total\":2}"));

    for (Medicine medicine : client().medicinesFull(new MedicineQuery())) {
      assertTrue(medicine.isDgdaListed());
    }

    for (Manufacturer manufacturer : client().manufacturersFull(new ManufacturerQuery())) {
      assertEquals("L-1", manufacturer.getLicence());
    }

    assertEquals(
        List.of("view=full", "cursor=c1&view=full", "view=full", "cursor=c1&view=full"),
        requests.stream().map(Request::query).toList());
  }

  @Test
  void searchGetAndLookupSendExpand() {
    replies.add(Reply.json(200, "{\"items\":[],\"total\":0}"));
    replies.add(Reply.json(200, MEDICINE));
    replies.add(Reply.json(200, "{\"items\":[]}"));

    client().search(new SearchQuery("napa").expand("manufacturer"));
    client().getMedicine("MED-012933", "manufacturer");
    client().lookupMedicines(List.of("MED-012933"), "manufacturer");

    assertEquals("q=napa&expand=manufacturer", requests.get(0).query());
    assertEquals("expand=manufacturer", requests.get(1).query());
    assertEquals("expand=manufacturer", requests.get(2).query());
  }

  @Test
  void searchByBarcodeSendsCodeAndOptions() {
    replies.add(Reply.json(200, "{\"items\":[" + MEDICINE + "],\"total\":1}"));

    SearchResult<Medicine> result = client().searchByBarcode("036000291452", 5, 10, "manufacturer");

    assertEquals("/v1/medicines/barcode", requests.get(0).path());
    assertEquals(
        "code=036000291452&limit=5&offset=10&expand=manufacturer", requests.get(0).query());
    assertEquals(1, result.getTotal());
  }

  @Test
  void getMedicineEscapesTheRefAndReadsTheMonograph() {
    String detail =
        MEDICINE.replace(
            "\"added_later\"",
            "\"monograph\": {\"source\": \"label\", \"indications\": \"Fever\","
                + " \"composition\": null, \"pharmacology\": null, \"dosage\": null,"
                + " \"interactions\": null, \"contraindications\": null, \"side_effects\": \"Rash\","
                + " \"pregnancy_lactation\": null, \"precautions\": null, \"overdose\": null,"
                + " \"storage\": null}, \"added_later\"");

    replies.add(Reply.json(200, detail));
    replies.add(Reply.json(200, MEDICINE.replace("\"added_later\"", "\"monograph\": null, \"x\"")));

    MedicineDetail medicine = client().getMedicine("MED/1 2?");
    MedicineDetail bare = client().getMedicine("MED-012933");

    assertEquals("/v1/medicines/MED%2F1%202%3F", requests.get(0).path());
    assertEquals("Fever", medicine.getMonograph().getIndications());
    assertEquals("Rash", medicine.getMonograph().getSideEffects());
    assertNull(bare.getMonograph());
  }

  @Test
  void listMedicinesSendsTheFiltersOnlyWhenSet() {
    replies.add(Reply.json(200, page(null)));
    replies.add(Reply.json(200, page(null)));

    client().listMedicines(new MedicineQuery().limit(10));
    client()
        .listMedicines(new MedicineQuery().generic("Paracetamol").form("Tablet").manufacturer(7));

    assertEquals("limit=10", requests.get(0).query());
    assertEquals("generic=Paracetamol&form=Tablet&manufacturer=7", requests.get(1).query());
  }

  @Test
  void lookupMedicinesPostsTheRefsAndReadsFoundAndMissing() {
    replies.add(
        Reply.json(
            200,
            "{\"items\":[{\"ref\":\"MED-012933\",\"medicine\":"
                + MEDICINE
                + "},"
                + "{\"ref\":\"MED-0\",\"medicine\":null,\"error\":"
                + "{\"code\":\"not_found\",\"message\":\"No such medicine\"}}]}"));

    LookupResult result = client().lookupMedicines(List.of("MED-012933", "MED-0"));
    Request request = requests.get(0);
    LookupResult.Item found = result.getItems().get(0);
    LookupResult.Item missing = result.getItems().get(1);

    assertEquals("POST", request.method());
    assertEquals("/v1/medicines/lookup", request.path());
    assertEquals("{\"refs\":[\"MED-012933\",\"MED-0\"]}", request.body());
    assertEquals("application/json", request.headers().getFirst("Content-Type"));
    assertEquals("Bearer " + KEY, request.headers().getFirst("Authorization"));
    assertEquals("MED-012933", found.getRef());
    assertEquals("Napa", found.getMedicine().getBrand());
    assertNull(found.getError());
    assertNull(missing.getMedicine());
    assertEquals("not_found", missing.getError().getCode());
    assertEquals("No such medicine", missing.getError().getMessage());
  }

  @Test
  void lookupMedicinesIsRetriedLikeARead() {
    replies.add(Reply.error(503, "internal"));
    replies.add(Reply.json(200, "{\"items\":[]}"));

    client().lookupMedicines(List.of("MED-1"));

    assertEquals(2, requests.size());
    assertEquals("POST", requests.get(1).method());
    assertEquals("{\"refs\":[\"MED-1\"]}", requests.get(1).body());
  }

  private static final String MANUFACTURER =
      """
      {
        "id": 7,
        "name": "Beximco Pharmaceuticals PLC.",
        "names": [{"name": "Beximco Pharma", "role": "name"}],
        "dgda_listed": true,
        "address": "Dhaka",
        "licence": "L-1",
        "licence_bio": null,
        "licence_non_bio": null,
        "licence_valid_until": null,
        "dgda_status": "Active",
        "medicine_type": "allopathic",
        "website": "https://www.example.com",
        "about": {"paragraphs": ["One.", "Two."], "reviewed": false},
        "medicines": 120,
        "updated_at": "2026-11-09T15:27:34Z"
      }
      """;

  @Test
  void listManufacturersSendsTheOptionsAndReadsThePage() {
    replies.add(Reply.json(200, "{\"items\":[" + MANUFACTURER + "],\"next\":\"c2\",\"total\":1}"));

    Page<Manufacturer> page =
        client()
            .listManufacturersFull(
                new ManufacturerQuery()
                    .limit(5)
                    .cursor("c1")
                    .updatedSince(Instant.parse("2026-11-08T09:30:00.789Z")));
    Manufacturer maker = page.getItems().get(0);

    assertEquals("/v1/manufacturers", requests.get(0).path());
    assertEquals(
        "limit=5&cursor=c1&updated_since=2026-11-08T09%3A30%3A00Z&view=full",
        requests.get(0).query());
    assertEquals("c2", page.getNext());
    assertEquals(1, page.getTotal());
    assertEquals(7, maker.getId());
    assertEquals("name", maker.getNames().get(0).getRole());
    assertEquals("Beximco Pharma", maker.getNames().get(0).getName());
    assertTrue(maker.getDgdaListed());
    assertNull(maker.getLicenceBio());
    assertEquals(List.of("One.", "Two."), maker.getAbout().getParagraphs());
    assertFalse(maker.getAbout().isReviewed());
    assertEquals(120, maker.getMedicines());
    assertEquals(Instant.parse("2026-11-09T15:27:34Z"), maker.getUpdatedAt());
  }

  @Test
  void manufacturersPagesToTheEnd() {
    replies.add(Reply.json(200, "{\"items\":[" + MANUFACTURER + "],\"next\":\"c1\",\"total\":2}"));
    replies.add(
        Reply.json(
            200,
            "{\"items\":["
                + MANUFACTURER.replace("\"id\": 7", "\"id\": 8")
                + "],"
                + "\"next\":null,\"total\":2}"));

    List<Integer> ids = new ArrayList<>();

    for (ManufacturerCard maker : client().manufacturers(new ManufacturerQuery().limit(1))) {
      ids.add(maker.getId());
    }

    assertEquals(List.of(7, 8), ids);
    assertEquals("limit=1&cursor=c1", requests.get(1).query());
  }

  @Test
  void getManufacturerReadsOneAndNullAbout() {
    replies.add(
        Reply.json(
            200,
            MANUFACTURER.replace(
                "{\"paragraphs\": [\"One.\", \"Two.\"], \"reviewed\": false}", "null")));

    Manufacturer maker = client().getManufacturer(7);

    assertEquals("/v1/manufacturers/7", requests.get(0).path());
    assertNull(maker.getAbout());
  }

  @Test
  void getManufacturerMissingIsNotFound() {
    replies.add(Reply.error(404, "not_found"));

    assertThrows(NotFoundException.class, () -> client().getManufacturer(999));
  }

  @Test
  void imagesNeedNoKey() {
    byte[] jpeg = {(byte) 0xff, (byte) 0xd8, 1, 2};

    replies.add(new Reply(200, jpeg, Map.of("Content-Type", "image/jpeg"), 0));

    Oushodh client = client();

    assertArrayEquals(jpeg, client.getImage("abc.jpg"));
    assertEquals("/v1/images/abc.jpg", requests.get(0).path());
    assertNull(requests.get(0).headers().getFirst("Authorization"));
    assertTrue(client.imageUrl("a/b.jpg").endsWith("/v1/images/a%2Fb.jpg"));
  }

  @ParameterizedTest
  @CsvSource({
    "400, bad_request, dev.oushodh.errors.BadRequestException",
    "401, unauthorized, dev.oushodh.errors.AuthenticationException",
    "403, plan_expired, dev.oushodh.errors.PermissionDeniedException",
    "403, plan_required, dev.oushodh.errors.PermissionDeniedException",
    "400, invalid_cursor, dev.oushodh.errors.BadRequestException",
    "413, body_too_large, dev.oushodh.errors.OushodhException",
    "503, busy, dev.oushodh.errors.InternalServerException",
    "403, some_new_code, dev.oushodh.errors.PermissionDeniedException",
    "404, not_found, dev.oushodh.errors.NotFoundException",
    "429, rate_limited, dev.oushodh.errors.RateLimitException",
    "500, internal, dev.oushodh.errors.InternalServerException",
    "409, internal, dev.oushodh.errors.OushodhException",
  })
  void errorsHaveAClassPerFamily(int status, String code, String type) throws Exception {
    replies.add(Reply.error(status, code).header("Retry-After", "7"));

    OushodhException error = assertThrows(OushodhException.class, () -> client(0).meta());

    assertEquals(Class.forName(type), error.getClass());
    assertEquals(status, error.getStatus());
    assertEquals(code, error.getCode());
    assertEquals("Says " + code, error.getMessage());

    if (error instanceof RateLimitException rateLimit) {
      assertEquals(7L, rateLimit.getRetryAfter());
    }
  }

  @Test
  void rateLimitedIsRetriedAfterRetryAfter() {
    replies.add(Reply.error(429, "rate_limited").header("Retry-After", "1"));
    replies.add(Reply.json(200, page(null)));

    long started = System.nanoTime();

    client().listMedicines();

    assertEquals(2, requests.size());
    assertTrue(Duration.ofNanos(System.nanoTime() - started).toMillis() >= 1000);
  }

  @Test
  void quotaExceededIsNotRetried() {
    replies.add(Reply.error(429, "quota_exceeded").header("Retry-After", "1728000"));

    RateLimitException error = assertThrows(RateLimitException.class, () -> client().meta());

    assertEquals(1, requests.size());
    assertEquals("quota_exceeded", error.getCode());
    assertEquals(1728000L, error.getRetryAfter());
  }

  @ParameterizedTest
  @CsvSource({
    "quota_exceeded",
    "daily_page_limit",
    "daily_search_limit",
    "sweep_paused",
    "daily_limit"
  })
  void longWaitLimitsAreNotRetried(String code) {
    replies.add(Reply.error(429, code).header("Retry-After", "40000"));

    RateLimitException error = assertThrows(RateLimitException.class, () -> client().meta());

    assertEquals(1, requests.size());
    assertEquals(code, error.getCode());
    assertEquals(40000L, error.getRetryAfter());
  }

  @Test
  void serverErrorIsRetriedThenSucceeds() {
    replies.add(Reply.error(503, "internal"));
    replies.add(Reply.json(200, "{\"items\":[],\"total\":0}"));

    assertEquals(0, client().search("napa").getTotal());
    assertEquals(2, requests.size());
  }

  @Test
  void serverErrorStopsAfterMaxRetries() {
    assertThrows(InternalServerException.class, () -> client(1).meta());
    assertEquals(2, requests.size());
  }

  @Test
  void notFoundIsNotRetried() {
    replies.add(Reply.error(404, "not_found"));

    assertThrows(NotFoundException.class, () -> client().getMedicine("MED-000000"));
    assertEquals(1, requests.size());
  }

  @Test
  void anErrorThatIsNotJsonHasNoCode() {
    replies.add(
        new Reply(502, "<html>Bad gateway</html>".getBytes(StandardCharsets.UTF_8), Map.of(), 0));

    OushodhException error = assertThrows(InternalServerException.class, () -> client(0).meta());

    assertNull(error.getCode());
    assertEquals("HTTP 502", error.getMessage());
  }

  @Test
  void aNetworkFailureIsAConnectionError() throws IOException {
    int port;

    try (ServerSocket socket = new ServerSocket(0)) {
      port = socket.getLocalPort();
    }

    Oushodh client =
        Oushodh.builder().apiKey(KEY).baseUrl("http://127.0.0.1:" + port).maxRetries(0).build();
    ApiConnectionException error = assertThrows(ApiConnectionException.class, client::meta);

    assertNull(error.getStatus());
    assertKeyNotIn(error);
  }

  @Test
  void aSlowAnswerIsATimeout() {
    replies.add(new Reply(200, "{}".getBytes(StandardCharsets.UTF_8), Map.of(), 2000));

    Oushodh client =
        Oushodh.builder()
            .apiKey(KEY)
            .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
            .timeout(Duration.ofMillis(200))
            .maxRetries(0)
            .build();

    assertKeyNotIn(assertThrows(ApiTimeoutException.class, client::meta));
  }

  @Test
  void theKeyIsNeverInAnError() {
    replies.add(Reply.error(401, "unauthorized"));

    assertKeyNotIn(assertThrows(AuthenticationException.class, () -> client().meta()));
  }

  @Test
  void aTransportCanBeInjected() {
    List<String> uris = new ArrayList<>();
    Oushodh client =
        Oushodh.builder()
            .apiKey(KEY)
            .transport((uri, headers, timeout) -> {
              uris.add(uri.toString());

              return new Transport.Response(
                  200,
                  Map.of("content-type", List.of("application/json")),
                  "{\"items\":[],\"total\":0}".getBytes(StandardCharsets.UTF_8));
            })
            .build();

    client.search("napa");

    assertEquals(List.of("https://api.oushodh.dev/v1/medicines/search?q=napa"), uris);
  }

  @Test
  void noKeyFailsAtBuild() {
    Assumptions.assumeTrue(System.getenv("OUSHODH_API_KEY") == null);

    OushodhException error = assertThrows(OushodhException.class, () -> Oushodh.builder().build());

    assertTrue(error.getMessage().contains("OUSHODH_API_KEY"));
  }

  private static void assertKeyNotIn(Throwable error) {
    StringWriter trace = new StringWriter();

    error.printStackTrace(new PrintWriter(trace));

    assertFalse(trace.toString().contains(KEY));
    assertInstanceOf(OushodhException.class, error);
  }
}
