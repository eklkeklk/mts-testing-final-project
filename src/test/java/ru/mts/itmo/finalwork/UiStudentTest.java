package ru.mts.itmo.finalwork;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Allure;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("ui")
class UiStudentTest {
    @Test
    @Tag("smoke")
    @DisplayName("UI01. Алиса создает заказ, открывает детали и отменяет его")
    void UI01_createAndCancelInBrowser() throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            page.getByLabel("Название заказа").fill("Книга");
            page.getByLabel("Количество").fill("3");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Создать заказ")).click();

            Locator message = page.getByRole(AriaRole.ALERT);
            assertThat(message).hasText("Заказ создан");
            Locator row = page.locator("#orders tr");
            assertThat(row).hasCount(1);
            assertCellVisible(row, "Книга");
            assertCellVisible(row, "3");
            assertCellVisible(row, "2700");
            assertCellVisible(row, "NEW");

            Locator view = row.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Подробнее"));
            Locator cancel = row.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Отменить"));
            Locator details = page.locator("#details");
            view.click();
            assertThat(details).containsText("Книга");
            JsonNode order = App.JSON.readTree(details.innerText());
            assertEquals(row.getAttribute("data-id"), order.required("id").textValue());
            assertEquals("alice", order.required("owner").textValue());
            assertEquals(2700, order.required("totalRub").intValue());
            assertEquals("NEW", order.required("status").textValue());

            cancel.click();
            assertThat(message).hasText("Заказ отменён");
            assertThat(row).hasAttribute("data-id", order.required("id").textValue());
            assertCellVisible(row, "CANCELLED");
            assertThat(cancel).isDisabled();
            attachScreenshot(page, "После отмены до повторного открытия деталей");

            view.click();
            assertThat(details).containsText("CANCELLED");
        }
    }

    @Test
    @DisplayName("UI02. При пустом названии показана ошибка API, заказ не добавлен")
    void UI02_showServerValidationError() throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            Locator rows = page.locator("#orders tr");
            assertThat(rows).hasCount(0);
            page.getByLabel("Название заказа").fill("");
            page.getByLabel("Количество").fill("1");

            Response response = page.waitForResponse(
                    r -> r.url().equals(t.app.baseUrl() + "/api/orders") && r.request().method().equals("POST"),
                    () -> page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Создать заказ")).click());

            JsonNode sent = App.JSON.readTree(response.request().postData());
            assertEquals("", sent.required("title").textValue());
            assertEquals(1, sent.required("quantity").intValue());
            assertEquals(400, response.status());
            JsonNode error = App.JSON.readTree(response.text());
            assertEquals("VALIDATION", error.required("code").textValue());
            String message = error.required("message").textValue();
            assertFalse(message.isBlank());
            Locator alert = page.getByRole(AriaRole.ALERT);
            assertThat(alert).hasText(message);
            assertThat(alert).isVisible();
            assertThat(rows).hasCount(0);
            attachScreenshot(page, "Ошибка при пустом названии");
        }
    }

    @Test
    @DisplayName("UI03. При смене пользователя обновляется список и очищаются детали чужого заказа")
    void UI03_switchUserClearsOrderDetails() throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            Locator user = page.getByLabel("Учебный пользователь");
            Locator title = page.getByLabel("Название заказа");
            Locator create = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Создать заказ"));
            Locator rows = page.locator("#orders tr");
            Locator view = rows.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Подробнее"));
            Locator details = page.locator("#details");
            String emptyDetails = "Выберите заказ для просмотра.";

            assertThat(user).hasValue("alice");
            title.fill("Книга");
            create.click();
            assertThat(rows).hasCount(1);
            assertCellVisible(rows, "Книга");
            view.click();
            assertThat(details).containsText("Книга");
            JsonNode aliceOrder = App.JSON.readTree(details.innerText());
            assertEquals("alice", aliceOrder.required("owner").textValue());

            user.selectOption("bob");
            assertThat(rows).hasCount(0);
            assertThat(details).hasText(emptyDetails);

            title.fill("Блокнот");
            create.click();
            assertThat(rows).hasCount(1);
            assertCellVisible(rows, "Блокнот");
            view.click();
            assertThat(details).containsText("Блокнот");
            assertEquals("bob", App.JSON.readTree(details.innerText()).required("owner").textValue());

            user.selectOption("alice");
            assertThat(rows).hasCount(1);
            assertThat(rows).hasAttribute("data-id", aliceOrder.required("id").textValue());
            assertCellVisible(rows, "Книга");
            assertThat(details).hasText(emptyDetails);
            attachScreenshot(page, "После возвращения к Алисе");
        }
    }

    private static void assertCellVisible(Locator row, String value) {
        Locator cell = row.getByRole(AriaRole.CELL, new Locator.GetByRoleOptions().setName(value).setExact(true));
        assertThat(cell).isVisible();
    }

    private static void attachScreenshot(Page page, String name) {
        byte[] image = page.screenshot(new Page.ScreenshotOptions().setFullPage(true));
        Allure.addAttachment(name, "image/png", new ByteArrayInputStream(image), ".png");
    }
}
