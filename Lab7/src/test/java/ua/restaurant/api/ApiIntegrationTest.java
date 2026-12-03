package ua.restaurant.api;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.restaurant.model.RestaurantTable;
import ua.restaurant.model.TableZone;
import ua.restaurant.repository.RestaurantOrderRepository;
import ua.restaurant.repository.RestaurantTableRepository;

class ApiIntegrationTest {
    private ValidatorFactory factory;
    private RestaurantTableRepository tables;
    private RestaurantOrderRepository orders;
    private ApiServer server;
    private HttpClient client;
    private ObjectMapper mapper;
    private String base;

    @BeforeEach
    void setUp() throws Exception {
        factory = Validation.buildDefaultValidatorFactory();
        tables = new RestaurantTableRepository();
        orders = new RestaurantOrderRepository();
        tables.add(new RestaurantTable(1, 2, TableZone.MAIN_HALL));
        tables.add(new RestaurantTable(2, 6, TableZone.TERRACE));
        server = new ApiServer(0, tables, orders,
                new JsonSupport(factory.getValidator()));
        server.start();
        base = "http://localhost:" + server.port();
        client = HttpClient.newHttpClient();
        mapper = new ObjectMapper();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (server != null) server.stop();
        if (factory != null) factory.close();
    }

    private HttpResponse<String> send(String method, String path, String body, String contentType)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path));
        if (contentType != null) builder.header("Content-Type", contentType);
        if (body == null) builder.method(method, HttpRequest.BodyPublishers.noBody());
        else builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void getCollectionReturnsJsonArray() throws Exception {
        var response = send("GET", "/api/tables", null, null);
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("")
                .toLowerCase(java.util.Locale.ROOT).contains("application/json"));
        assertTrue(response.headers().firstValue("Content-Type").orElse("")
                .toLowerCase(java.util.Locale.ROOT).contains("charset=utf-8"));
        assertEquals(2, mapper.readTree(response.body()).size());
    }

    @Test void getByIdReturnsTable() throws Exception {
        var response = send("GET", "/api/tables/1", null, null);
        assertEquals(200, response.statusCode());
        assertEquals(1, mapper.readTree(response.body()).get("tableNumber").asInt());
    }

    @Test void missingIdReturnsApiError() throws Exception {
        var response = send("GET", "/api/tables/99", null, null);
        assertEquals(404, response.statusCode());
        assertEquals("Not Found", mapper.readTree(response.body()).get("error").asText());
    }

    @Test void postCreatesAndReturnsLocation() throws Exception {
        var response = send("POST", "/api/tables",
                "{\"tableNumber\":3,\"capacity\":4,\"zone\":\"MAIN_HALL\"}", "application/json");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Location").orElse("").endsWith("/3"));
        assertEquals(200, send("GET", "/api/tables/3", null, null).statusCode());
    }

    @Test void duplicatePostReturnsConflict() throws Exception {
        String body = "{\"tableNumber\":3,\"capacity\":4,\"zone\":\"MAIN_HALL\"}";
        assertEquals(201, send("POST", "/api/tables", body, "application/json").statusCode());
        assertEquals(409, send("POST", "/api/tables", body, "application/json").statusCode());
    }

    @Test void invalidPostReturnsValidationDetailsAndDoesNotMutateRepository() throws Exception {
        var response = send("POST", "/api/tables",
                "{\"tableNumber\":0,\"capacity\":-1,\"zone\":null}", "application/json");
        assertEquals(400, response.statusCode());
        assertTrue(mapper.readTree(response.body()).get("violations").size() >= 2);
        assertEquals(2, tables.size());
    }

    @Test void malformedJsonReturnsBadRequest() throws Exception {
        assertEquals(400, send("POST", "/api/tables", "{", "application/json").statusCode());
    }

    @Test void wrongContentTypeReturnsUnsupportedMediaType() throws Exception {
        assertEquals(415, send("POST", "/api/tables", "hello", "text/plain").statusCode());
    }

    @Test void putReplacesExistingItem() throws Exception {
        var response = send("PUT", "/api/tables/1",
                "{\"tableNumber\":1,\"capacity\":5,\"zone\":\"MAIN_HALL\"}", "application/json");
        assertEquals(200, response.statusCode());
        assertEquals(5, tables.findByIdentity("1").orElseThrow().capacity());
    }

    @Test void putRejectsIdentityMismatch() throws Exception {
        assertEquals(400, send("PUT", "/api/tables/1",
                "{\"tableNumber\":2,\"capacity\":5,\"zone\":\"MAIN_HALL\"}", "application/json").statusCode());
    }

    @Test void deleteReturnsNoContentAndRemovesItem() throws Exception {
        assertEquals(204, send("DELETE", "/api/tables/1", null, null).statusCode());
        assertEquals(404, send("GET", "/api/tables/1", null, null).statusCode());
    }

    @Test void unsupportedMethodReturnsMethodNotAllowedApiError() throws Exception {
        var response = send("PATCH", "/api/tables", "", null);
        assertEquals(405, response.statusCode());
        assertEquals("Method Not Allowed", mapper.readTree(response.body()).get("error").asText());
    }

    @Test void sortDescendingReversesOrder() throws Exception {
        var response = send("GET", "/api/tables?sort=capacity&order=DESC", null, null);
        JsonNode rows = mapper.readTree(response.body());
        assertEquals(6, rows.get(0).get("capacity").asInt());
        assertEquals(2, rows.get(1).get("capacity").asInt());
    }

    @Test void unknownSortReturnsBadRequest() throws Exception {
        assertEquals(400, send("GET", "/api/tables?sort=unknown", null, null).statusCode());
    }

    @Test void filtersAndPaginationCanBeCombined() throws Exception {
        var response = send("GET", "/api/tables?minCapacity=3&maxCapacity=8&limit=1&offset=0", null, null);
        JsonNode rows = mapper.readTree(response.body());
        assertEquals(1, rows.size());
        assertEquals(6, rows.get(0).get("capacity").asInt());
    }

    @Test void invalidLimitReturnsBadRequest() throws Exception {
        assertEquals(400, send("GET", "/api/tables?limit=-5", null, null).statusCode());
    }

    @Test void statsEndpointReturnsAggregates() throws Exception {
        var response = send("GET", "/api/tables/stats", null, null);
        assertEquals(200, response.statusCode());
        assertEquals(2, mapper.readTree(response.body()).get("count").asInt());
    }

    @Test void unknownNestedPathReturnsNotFound() throws Exception {
        assertEquals(404, send("GET", "/api/tables/1/extra", null, null).statusCode());
    }

    @Test void concurrentDuplicatePostsHaveExactlyOneWinner() throws Exception {
        String body = "{\"tableNumber\":77,\"capacity\":4,\"zone\":\"MAIN_HALL\"}";
        try (var executor = Executors.newFixedThreadPool(8)) {
            List<java.util.concurrent.Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                results.add(executor.submit(() -> send("POST", "/api/tables", body, "application/json").statusCode()));
            }
            int created = 0, conflicts = 0;
            for (var result : results) {
                int status = result.get();
                if (status == 201) created++;
                if (status == 409) conflicts++;
            }
            assertEquals(1, created);
            assertEquals(7, conflicts);
        }
    }

    private static final String VALID_ORDER = """
            {
              "orderId":"ORD-2026-01",
              "reservation":{
                "customer":{"phone":"+380501234567","name":"Test Customer","email":"test@example.com"},
                "table":{"tableNumber":4,"capacity":4,"zone":"MAIN_HALL"},
                "reservationDate":"2026-12-04",
                "startTime":"18:00:00",
                "endTime":"20:00:00",
                "guestCount":2,
                "status":"CONFIRMED"
              },
              "totalAmount":120.0,
              "discountAmount":10.0
            }
            """;

    @Test void ordersCollectionAndStatsAreAvailable() throws Exception {
        assertEquals(200, send("GET", "/api/orders", null, null).statusCode());
        assertEquals(200, send("GET", "/api/orders/stats", null, null).statusCode());
    }

    @Test void orderCanBeCreatedAndFetchedById() throws Exception {
        var created = send("POST", "/api/orders", VALID_ORDER, "application/json");
        assertEquals(201, created.statusCode());
        assertTrue(created.headers().firstValue("Location").orElse("").endsWith("/ORD-2026-01"));
        assertEquals(200, send("GET", "/api/orders/ORD-2026-01", null, null).statusCode());
    }

    @Test void duplicateOrderReturnsConflict() throws Exception {
        assertEquals(201, send("POST", "/api/orders", VALID_ORDER, "application/json").statusCode());
        assertEquals(409, send("POST", "/api/orders", VALID_ORDER, "application/json").statusCode());
    }

    @Test void invalidNestedReservationIsRejected() throws Exception {
        String invalid = VALID_ORDER.replace("\"guestCount\":2", "\"guestCount\":9");
        var response = send("POST", "/api/orders", invalid, "application/json");
        assertEquals(400, response.statusCode());
        assertTrue(mapper.readTree(response.body()).get("violations").size() > 0);
        assertEquals(0, orders.size());
    }

    @Test void invalidOrderDiscountCustomConstraintIsRejected() throws Exception {
        String invalid = VALID_ORDER.replace("\"discountAmount\":10.0", "\"discountAmount\":200.0");
        var response = send("POST", "/api/orders", invalid, "application/json");
        assertEquals(400, response.statusCode());
        assertTrue(mapper.readTree(response.body()).get("violations").toString().contains("discountAmount"));
        assertEquals(0, orders.size());
    }

    @Test void putWithWrongContentTypeReturnsUnsupportedMediaType() throws Exception {
        assertEquals(415, send("PUT", "/api/tables/1", "{}", "text/plain").statusCode());
    }

    @Test void orderCanBeDeleted() throws Exception {
        assertEquals(201, send("POST", "/api/orders", VALID_ORDER, "application/json").statusCode());
        assertEquals(204, send("DELETE", "/api/orders/ORD-2026-01", null, null).statusCode());
        assertEquals(404, send("GET", "/api/orders/ORD-2026-01", null, null).statusCode());
    }


    @Test
    void serverUsesAvailablePortWhenConfiguredWithZero() {
        assertTrue(server.port() > 0);
    }

    @Test
    void unknownQueryParametersAreRejectedOnItemAndStatsRoutes() throws Exception {
        assertEquals(400, send("GET", "/api/tables/1?unexpected=true", null, null).statusCode());
        assertEquals(400, send("GET", "/api/tables/stats?unexpected=true", null, null).statusCode());
    }

    @Test
    void unknownJsonPropertiesAreRejected() throws Exception {
        String body = "{\"tableNumber\":3,\"capacity\":4,\"zone\":\"MAIN_HALL\",\"unexpected\":true}";
        assertEquals(400, send("POST", "/api/tables", body, "application/json").statusCode());
        assertEquals(2, tables.size());
    }

    @Test
    void unsupportedMethodOnUnknownNestedPathReturnsNotFound() throws Exception {
        assertEquals(404, send("PATCH", "/api/tables/1/extra", "", null).statusCode());
    }

    @Test
    void orderCanBeUpdatedAndIdentityMustMatch() throws Exception {
        assertEquals(201, send("POST", "/api/orders", VALID_ORDER, "application/json").statusCode());
        String updated = VALID_ORDER.replace("\"totalAmount\":120.0", "\"totalAmount\":150.0");
        var response = send("PUT", "/api/orders/ORD-2026-01", updated, "application/json");
        assertEquals(200, response.statusCode());
        assertEquals(150.0, orders.findByIdentity("ORD-2026-01").orElseThrow().getTotalAmount());

        String wrongIdentity = updated.replace("ORD-2026-01", "ORD-2026-02");
        assertEquals(400, send("PUT", "/api/orders/ORD-2026-01", wrongIdentity, "application/json").statusCode());
    }

    @Test
    void orderSearchFiltersUseRepositorySearchMethods() throws Exception {
        assertEquals(201, send("POST", "/api/orders", VALID_ORDER, "application/json").statusCode());
        var response = send("GET", "/api/orders?q=ORD&minAmount=100&maxAmount=150", null, null);
        assertEquals(200, response.statusCode());
        assertEquals(1, mapper.readTree(response.body()).size());
    }

    @Test
    void orderIdentitySupportsCyrillicSpacesAndPlusSign() throws Exception {
        String localizedOrder = VALID_ORDER.replace("ORD-2026-01", "ЗАМОВЛЕННЯ +1");
        var created = send("POST", "/api/orders", localizedOrder, "application/json");
        assertEquals(201, created.statusCode());

        String encodedId = java.net.URLEncoder.encode(
                "ЗАМОВЛЕННЯ +1", java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
        assertTrue(created.headers().firstValue("Location").orElse("").endsWith("/" + encodedId));
        assertEquals(200, send("GET", "/api/orders/" + encodedId, null, null).statusCode());
    }

    @Test
    void invalidOrderDirectionReturnsBadRequest() throws Exception {
        assertEquals(400, send("GET", "/api/orders?order=SIDEWAYS", null, null).statusCode());
    }

    @Test
    void tableZoneFilterWorksWithCapacityRange() throws Exception {
        var response = send("GET", "/api/tables?zone=TERRACE&minCapacity=1&maxCapacity=8", null, null);
        JsonNode rows = mapper.readTree(response.body());
        assertEquals(1, rows.size());
        assertEquals(2, rows.get(0).get("tableNumber").asInt());
    }


    @Test
    void methodsNotSupportedForKnownResourceShapeReturnMethodNotAllowed() throws Exception {
        assertEquals(405, send("POST", "/api/tables/1", "{}", "application/json").statusCode());
        assertEquals(405, send("PUT", "/api/tables", "{}", "application/json").statusCode());
        assertEquals(405, send("DELETE", "/api/tables", null, null).statusCode());
    }


    @Test
    void formEncodedBodyReturnsUnsupportedMediaTypeInsteadOfParameterError() throws Exception {
        assertEquals(415, send("POST", "/api/tables",
                "tableNumber=3&capacity=4&zone=MAIN_HALL",
                "application/x-www-form-urlencoded").statusCode());
    }


    @Test
    void jsonNullIsRejectedWithBadRequestForPostAndPut() throws Exception {
        assertEquals(400, send("POST", "/api/tables", "null", "application/json").statusCode());
        assertEquals(400, send("PUT", "/api/tables/1", "null", "application/json").statusCode());
        assertEquals(2, tables.size());
    }

    @Test
    void unknownApiRootRouteReturnsApiErrorNotJettyHtml() throws Exception {
        var response = send("GET", "/api/unknown", null, null);
        assertEquals(404, response.statusCode());
        assertEquals("Not Found", mapper.readTree(response.body()).get("error").asText());
    }


    @Test
    void postToCollectionWithTrailingSlashBuildsCleanLocationHeader() throws Exception {
        var response = send("POST", "/api/tables/",
                "{\"tableNumber\":3,\"capacity\":4,\"zone\":\"MAIN_HALL\"}",
                "application/json");
        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Location").orElse("")
                .endsWith("/api/tables/3"));
        assertFalse(response.headers().firstValue("Location").orElse("")
                .contains("//3"));
    }

}
