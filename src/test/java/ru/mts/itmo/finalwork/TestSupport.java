package ru.mts.itmo.finalwork;
import com.microsoft.playwright.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

/** Готовая инфраструктура: новая настоящая БД и HTTP-сервер для каждого теста. */
public final class TestSupport implements AutoCloseable {
    public final App app;
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private Playwright playwright;
    private Browser browser;
    public TestSupport() throws Exception { app=new App(0,"jdbc:h2:mem:test_"+UUID.randomUUID()); }
    public HttpResponse<String> request(String method,String path,String user,String json) throws Exception {
        HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(app.baseUrl()+path)).timeout(Duration.ofSeconds(5)).header("Content-Type","application/json");
        if(user!=null)b.header("Authorization","Bearer student-"+user);
        return client.send(b.method(method,json==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json)).build(),HttpResponse.BodyHandlers.ofString());
    }
    public Page page() {
        playwright=Playwright.create(); BrowserType.LaunchOptions options=new BrowserType.LaunchOptions().setHeadless(true);
        // Необязательный путь нужен только для диагностики локальной среды преподавателя.
        String executable=System.getenv("WORKSHOP_BROWSER");if(executable!=null&&!executable.isBlank())options.setExecutablePath(Path.of(executable));
        browser=playwright.chromium().launch(options);Page p=browser.newPage();p.setDefaultTimeout(5000);p.navigate(app.baseUrl());return p;
    }
    public void close() throws Exception {
        try { if(browser!=null)browser.close(); }
        finally { try { if(playwright!=null)playwright.close(); } finally { client.close();app.close(); } }
    }
}
