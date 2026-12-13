package ru.mts.itmo.finalwork;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("api")
class ApiStudentTest {
    private static final String ORDERS = "/api/orders";
    private static final String BOOK = """
            {"title":"Книга","quantity":3}
            """;
    private static final ObjectMapper JSON = new ObjectMapper();

    @ParameterizedTest(name = "Количество {1}, сумма {2} руб.")
    @MethodSource("validOrders")
    @DisplayName("API01. Алиса создает заказ и читает его по полученному ID")
    void API01_createOrderOverHttp(String title, int quantity, int total) throws Exception {
        try (TestSupport t = new TestSupport()) {
            String body = JSON.createObjectNode().put("title", "  " + title + "  ")
                    .put("quantity", quantity).toString();

            JsonNode created = response(t.request("POST", ORDERS, "alice", body), 201);
            String id = created.required("id").asText();
            assertEquals(UUID.fromString(id).toString(), id);
            JsonNode expected = JSON.createObjectNode().put("id", id).put("owner", "alice")
                    .put("title", title).put("quantity", quantity).put("totalRub", total).put("status", "NEW");
            assertEquals(expected, created);
            assertEquals(expected, response(t.request("GET", ORDERS + "/" + id, "alice", null), 200));
        }
    }

    static Stream<Arguments> validOrders() {
        return Stream.of(Arguments.of("Книга", 3, 2700), Arguments.of("А", 1, 1000),
                Arguments.of("А".repeat(80), 5, 4500));
    }

    @Test
    @DisplayName("API02. При количестве 6 заказ не появляется в списке")
    void API02_invalidQuantityIsRejected() throws Exception {
        assertRejectedOrder("""
                {"title":"Книга","quantity":6}
                """);
    }

    @Test
    @Tag("smoke")
    @DisplayName("API03. Борис не получает данные заказа Алисы")
    void API03_anotherUserCannotRead() throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode order = createOrder(t, "alice");
            JsonNode error = assertError(t.request("GET", path(order), "bob", null), 403, "FORBIDDEN");

            assertEquals(2, error.size(), "В отказе ожидаются только code и message");
            assertFalse(error.toString().contains(order.required("title").asText()));
            assertFalse(error.toString().contains(order.required("id").asText()));
        }
    }

    @Test
    @DisplayName("API04. Каждый пользователь видит все свои заказы и только их")
    void API04_listOwnOrders() throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode first = createOrder(t, "alice");
            JsonNode other = createOrder(t, "bob");
            JsonNode second = createOrder(t, "alice");

            JsonNode aliceOrders = list(t, "alice");
            assertEquals(2, aliceOrders.size());
            assertNotEquals(first.required("id"), second.required("id"));
            assertEquals(Set.of(first, second), Set.of(aliceOrders.get(0), aliceOrders.get(1)));
            assertEquals(JSON.createArrayNode().add(other), list(t, "bob"));
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "unknown")
    @DisplayName("API05. Без действующего токена недоступны все операции с заказами")
    void API05_requiresAuthentication(String user) throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode order = createOrder(t, "alice");
            String path = path(order);

            assertError(t.request("GET", ORDERS, user, null), 401, "UNAUTHORIZED");
            assertError(t.request("POST", ORDERS, user, BOOK), 401, "UNAUTHORIZED");
            assertError(t.request("GET", path, user, null), 401, "UNAUTHORIZED");
            assertError(t.request("POST", path + "/cancel", user, null), 401, "UNAUTHORIZED");

            assertEquals(JSON.createArrayNode().add(order), list(t, "alice"));
            assertTrue(list(t, "bob").isEmpty());
        }
    }

    @Test
    @DisplayName("API06. Алиса отменяет заказ только один раз")
    void API06_cancelOnce() throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode order = createOrder(t, "alice");
            String path = path(order);
            ObjectNode expected = order.deepCopy();
            expected.put("status", "CANCELLED");

            assertEquals(expected, response(t.request("POST", path + "/cancel", "alice", null), 200));
            assertError(t.request("POST", path + "/cancel", "alice", null), 409, "ALREADY_CANCELLED");
            assertEquals(expected, response(t.request("GET", path, "alice", null), 200));
        }
    }

    @Test
    @DisplayName("API07. После попытки Бориса отменить заказ Алисы он остается новым")
    void API07_cannotCancelAnotherUsersOrder() throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode order = createOrder(t, "alice");
            String path = path(order);

            assertError(t.request("POST", path + "/cancel", "bob", null), 403, "FORBIDDEN");
            assertEquals(order, response(t.request("GET", path, "alice", null), 200));
        }
    }

    @Test
    @DisplayName("API08. Несуществующий заказ нельзя прочитать или отменить")
    void API08_missingOrder() throws Exception {
        try (TestSupport t = new TestSupport()) {
            String path = ORDERS + "/" + UUID.randomUUID();

            assertError(t.request("GET", path, "alice", null), 404, "NOT_FOUND");
            assertError(t.request("POST", path + "/cancel", "alice", null), 404, "NOT_FOUND");
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidOrders")
    @DisplayName("API09. Некорректные данные не меняют список заказов")
    void API09_invalidOrder(String description, String body) throws Exception {
        assertRejectedOrder(body);
    }

    static Stream<Arguments> invalidOrders() {
        return Stream.of(
                Arguments.of("Нулевое количество", "{\"title\":\"А\",\"quantity\":0}"),
                Arguments.of("Дробное количество", "{\"title\":\"А\",\"quantity\":1.5}"),
                Arguments.of("Количество строкой", "{\"title\":\"А\",\"quantity\":\"3\"}"),
                Arguments.of("Количество null", "{\"title\":\"А\",\"quantity\":null}"),
                Arguments.of("Нет количества", "{\"title\":\"А\"}"),
                Arguments.of("Нет названия", "{\"quantity\":1}"),
                Arguments.of("Название null", "{\"title\":null,\"quantity\":1}"),
                Arguments.of("Название числом", "{\"title\":123,\"quantity\":1}"),
                Arguments.of("Пустое название", "{\"title\":\"\",\"quantity\":1}"),
                Arguments.of("Одни пробелы", "{\"title\":\"   \",\"quantity\":1}"),
                Arguments.of("81 символ", "{\"title\":\"" + "А".repeat(81) + "\",\"quantity\":1}"),
                Arguments.of("Пустое тело", ""),
                Arguments.of("Незакрытый объект", "{\"title\":\"А\",\"quantity\":1")
        );
    }

    private static void assertRejectedOrder(String body) throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode existing = createOrder(t, "alice");
            JsonNode before = list(t, "alice");
            assertEquals(JSON.createArrayNode().add(existing), before);

            assertError(t.request("POST", ORDERS, "alice", body), 400, "VALIDATION");
            assertEquals(before, list(t, "alice"));
        }
    }

    private static JsonNode createOrder(TestSupport t, String user) throws Exception {
        JsonNode order = response(t.request("POST", ORDERS, user, BOOK), 201);
        assertEquals(user, order.required("owner").asText());
        assertEquals("NEW", order.required("status").asText());
        return order;
    }

    private static String path(JsonNode order) {
        return ORDERS + "/" + order.required("id").asText();
    }

    private static JsonNode list(TestSupport t, String user) throws Exception {
        JsonNode orders = response(t.request("GET", ORDERS, user, null), 200);
        assertTrue(orders.isArray());
        return orders;
    }

    private static JsonNode assertError(HttpResponse<String> result, int status, String code) throws IOException {
        JsonNode error = response(result, status);
        assertEquals(code, error.required("code").textValue());
        assertTrue(error.path("message").isTextual() && !error.path("message").asText().isBlank());
        return error;
    }

    private static JsonNode response(HttpResponse<String> result, int status) throws IOException {
        assertEquals(status, result.statusCode(), () -> result.request().method() + " "
                + result.uri().getPath() + " " + result.body());
        return JSON.readTree(result.body());
    }
}
