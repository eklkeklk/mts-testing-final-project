package ru.mts.itmo.finalwork;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@Tag("assignment")
@Tag("unit")
class UnitStudentTest {
    @Test
    @DisplayName("UT01. Одна единица стоит 1000 рублей")
    void UT01_oneItemPrice() {
        assertEquals(1000, OrderService.totalRub(1));
    }

    @ParameterizedTest(name = "Количество {0}, ожидаемая сумма {1} руб.")
    @CsvSource({
        "2, 2000",
        "3, 2700",
        "4, 3600",
        "5, 4500"
    })
    @Tag("smoke")
    @DisplayName("UT02. Скидка действует на весь заказ начиная с трех единиц")
    void UT02_discountBoundary(int quantity, int expectedTotal) {
        assertEquals(expectedTotal, OrderService.totalRub(quantity));
    }

    @ParameterizedTest(name = "Количество {0}")
    @NullSource
    @ValueSource(ints = {-1, 0, 6})
    @DisplayName("UT03. Сервис отклоняет заказ с недопустимым количеством")
    void UT03_invalidQuantityDoesNotWrite(Integer quantity) {
        OrderRepository repository = mock(OrderRepository.class);
        OrderService service = new OrderService(repository);

        assertThrows(IllegalArgumentException.class, () -> service.create("alice", "Книга", quantity));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @MethodSource("invalidTitles")
    @DisplayName("UT04. Сервис отклоняет заказ с недопустимым названием")
    void UT04_invalidTitleDoesNotWrite(String title) {
        OrderRepository repository = mock(OrderRepository.class);
        OrderService service = new OrderService(repository);

        assertThrows(IllegalArgumentException.class, () -> service.create("alice", title, 1));
        verifyNoInteractions(repository);
    }

    static String[] invalidTitles() {
        return new String[] {null, "", "   ", "а".repeat(81)};
    }

    @ParameterizedTest(name = "Длина названия {0}, количество {1}")
    @CsvSource({"1, 1", "80, 5"})
    @DisplayName("UT05. Сервис проверяет длину после удаления пробелов и сохраняет заказ")
    void UT05_validBoundariesAreAccepted(int titleLength, int quantity) {
        OrderRepository repository = mock(OrderRepository.class);
        OrderService service = new OrderService(repository);
        String title = "а".repeat(titleLength);

        Order order = service.create("alice", "  " + title + "  ", quantity);

        assertEquals(title, order.title());
        assertEquals(quantity, order.quantity());
        verify(repository).insert(order);
    }
}
