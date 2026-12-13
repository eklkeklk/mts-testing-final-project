package ru.mts.itmo.finalwork;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
class UnitStudentTest {
    @Test @Tag("unit") @DisplayName("UT01: Проверьте цену одной единицы: 1000 рублей.")
    @Disabled("TODO: снимите после реализации сценария UT01")
    void UT01_oneItemPrice() throws Exception {
        // Проверьте цену одной единицы: 1000 рублей.
        fail("TODO UT01: реализуйте assertions самостоятельно");
    }

    @Test @Tag("unit") @DisplayName("UT02: Проверьте обе стороны границы скидки: количество 2 и 3. Один сценарий, даже при параметризации.")
    @Disabled("TODO: снимите после реализации сценария UT02")
    void UT02_discountBoundary() throws Exception {
        // Проверьте обе стороны границы скидки: количество 2 и 3. Один сценарий, даже при параметризации.
        fail("TODO UT02: реализуйте assertions самостоятельно");
    }

    @Test @Tag("unit") @DisplayName("UT03: Создайте Mockito mock OrderRepository. При количестве 0 ждите IllegalArgumentException и отсутствие обращений к репозиторию.")
    @Disabled("TODO: снимите после реализации сценария UT03")
    void UT03_invalidQuantityDoesNotWrite() throws Exception {
        // Создайте Mockito mock OrderRepository. При количестве 0 ждите IllegalArgumentException и отсутствие обращений к репозиторию.
        fail("TODO UT03: реализуйте assertions самостоятельно");
    }

}
