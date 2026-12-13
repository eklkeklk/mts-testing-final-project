package ru.mts.itmo.finalwork;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("db")
class DbStudentTest {
    @Test
    @DisplayName("DB01. В H2 сохраняются данные заказа, а при отмене меняется только статус")
    void DB01_savedOrderHasExpectedColumns() throws Exception {
        try (TestSupport t = new TestSupport();
             Connection connection = t.app.database().connection()) {
            String id = createBookOrder(t);
            assertBookOrder(connection, id, "NEW");

            var cancelled = t.request("POST", "/api/orders/" + id + "/cancel", "alice", null);
            assertEquals(200, cancelled.statusCode(), cancelled::body);
            assertEquals("CANCELLED", App.JSON.readTree(cancelled.body()).required("status").textValue());
            assertBookOrder(connection, id, "CANCELLED");
        }
    }

    @ParameterizedTest(name = "Количество {0}")
    @ValueSource(ints = {0, 6})
    @DisplayName("DB02. H2 отклоняет количество за пределами диапазона от 1 до 5")
    void DB02_databaseRejectsInvalidQuantity(int quantity) throws Exception {
        try (TestSupport t = new TestSupport();
             Connection connection = t.app.database().connection()) {
            String id = UUID.randomUUID().toString();
            SQLException error = assertThrows(SQLException.class,
                    () -> insertOrder(connection, id, quantity, "NEW"));

            assertEquals("23513", error.getSQLState(), error::getMessage);
            try (PreparedStatement query = connection.prepareStatement("SELECT id FROM orders WHERE id = ?")) {
                query.setString(1, id);
                try (ResultSet rows = query.executeQuery()) {
                    assertFalse(rows.next(), "После отказа в таблице не должно быть этого заказа");
                }
            }
        }
    }

    @ParameterizedTest(name = "Статус {0}, повторный ID {1}, SQLState {2}")
    @CsvSource({"PAID, false, 23513", "NEW, true, 23505"})
    @DisplayName("DB03. H2 отклоняет недопустимый статус и повторный ID")
    void DB03_databaseProtectsStatusAndId(String status, boolean duplicateId, String expectedState)
            throws Exception {
        try (TestSupport t = new TestSupport();
             Connection connection = t.app.database().connection()) {
            String originalId = createBookOrder(t);
            String id = duplicateId ? originalId : UUID.randomUUID().toString();

            SQLException error = assertThrows(SQLException.class,
                    () -> insertOrder(connection, id, 1, status));

            assertEquals(expectedState, error.getSQLState(), error::getMessage);
            assertBookOrder(connection, originalId, "NEW");
        }
    }

    private static String createBookOrder(TestSupport t) throws Exception {
        var created = t.request("POST", "/api/orders", "alice", """
                {"title":"  Книга  ","quantity":3}
                """);
        assertEquals(201, created.statusCode(), created::body);
        return App.JSON.readTree(created.body()).required("id").textValue();
    }

    private static void assertBookOrder(Connection connection, String id, String expectedStatus)
            throws SQLException {
        String sql = "SELECT id, owner, title, quantity, total_rub, status FROM orders";
        try (PreparedStatement query = connection.prepareStatement(sql);
             ResultSet rows = query.executeQuery()) {
            assertTrue(rows.next(), "Заказ не найден в таблице orders");
            assertEquals(id, rows.getString("id"));
            assertEquals("alice", rows.getString("owner"));
            assertEquals("Книга", rows.getString("title"));
            assertEquals(3, rows.getInt("quantity"));
            assertEquals(2700, rows.getInt("total_rub"));
            assertEquals(expectedStatus, rows.getString("status"));
            assertFalse(rows.next(), "В таблице должен быть ровно один заказ");
        }
    }

    private static void insertOrder(Connection connection, String id, int quantity, String status)
            throws SQLException {
        String sql = """
                INSERT INTO orders (id, owner, title, quantity, total_rub, status)
                VALUES (?, 'bob', 'Блокнот', ?, 1000, ?)
                """;
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            insert.setString(1, id);
            insert.setInt(2, quantity);
            insert.setString(3, status);
            insert.executeUpdate();
        }
    }
}
