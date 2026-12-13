package ru.mts.itmo.finalwork;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
class UiStudentTest {
    @Test @Tag("ui") @DisplayName("UI01: В реальном Chromium создайте заказ из 3 единиц: успех, сумма 2700 и NEW. Затем отмените его и проверьте CANCELLED.")
    @Disabled("TODO: снимите после реализации сценария UI01")
    void UI01_createAndCancelInBrowser() throws Exception {
        // В реальном Chromium создайте заказ из 3 единиц: успех, сумма 2700 и NEW. Затем отмените его и проверьте CANCELLED.
        fail("TODO UI01: реализуйте assertions самостоятельно");
    }

    @Test @Tag("ui") @DisplayName("UI02: Отправьте пустое название. Форма имеет novalidate: запрос доходит до API. Проверьте текст серверной ошибки и отсутствие строки.")
    @Disabled("TODO: снимите после реализации сценария UI02")
    void UI02_showServerValidationError() throws Exception {
        // Отправьте пустое название. Форма имеет novalidate: запрос доходит до API. Проверьте текст серверной ошибки и отсутствие строки.
        fail("TODO UI02: реализуйте assertions самостоятельно");
    }

}
