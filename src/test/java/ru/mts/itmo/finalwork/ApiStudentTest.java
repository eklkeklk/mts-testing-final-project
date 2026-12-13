package ru.mts.itmo.finalwork;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
class ApiStudentTest {
    @Test @Tag("api") @DisplayName("API01: POST /api/orders от alice: статус 201, поля владельца/суммы/состояния и чтение созданного ID.")
    @Disabled("TODO: снимите после реализации сценария API01")
    void API01_createOrderOverHttp() throws Exception {
        // POST /api/orders от alice: статус 201, поля владельца/суммы/состояния и чтение созданного ID.
        fail("TODO API01: реализуйте assertions самостоятельно");
    }

    @Test @Tag("api") @DisplayName("API02: POST с количеством 6: статус 400, code VALIDATION, новая запись не появилась.")
    @Disabled("TODO: снимите после реализации сценария API02")
    void API02_invalidQuantityIsRejected() throws Exception {
        // POST с количеством 6: статус 400, code VALIDATION, новая запись не появилась.
        fail("TODO API02: реализуйте assertions самостоятельно");
    }

    @Test @Tag("api") @DisplayName("API03: Создайте заказ alice, прочитайте его от bob: 403, FORBIDDEN, ответ не содержит название заказа.")
    @Disabled("TODO: снимите после реализации сценария API03")
    void API03_anotherUserCannotRead() throws Exception {
        // Создайте заказ alice, прочитайте его от bob: 403, FORBIDDEN, ответ не содержит название заказа.
        fail("TODO API03: реализуйте assertions самостоятельно");
    }

}
