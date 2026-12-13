package ru.mts.itmo.finalwork;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
class DbStudentTest {
    @Test @Tag("db") @DisplayName("DB01: Создайте заказ и проверьте его через прямой SELECT: owner/title/quantity/total_rub/status.")
    @Disabled("TODO: снимите после реализации сценария DB01")
    void DB01_savedOrderHasExpectedColumns() throws Exception {
        // Создайте заказ и проверьте его через прямой SELECT: owner/title/quantity/total_rub/status.
        fail("TODO DB01: реализуйте assertions самостоятельно");
    }

    @Test @Tag("db") @DisplayName("DB02: Через прямой INSERT попытайтесь записать quantity=0: SQLState 23513. Проверьте отсутствие строки.")
    @Disabled("TODO: снимите после реализации сценария DB02")
    void DB02_databaseRejectsInvalidQuantity() throws Exception {
        // Через прямой INSERT попытайтесь записать quantity=0: SQLState 23513. Проверьте отсутствие строки.
        fail("TODO DB02: реализуйте assertions самостоятельно");
    }

}
