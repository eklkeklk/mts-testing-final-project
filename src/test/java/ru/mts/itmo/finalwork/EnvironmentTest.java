package ru.mts.itmo.finalwork;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("infra")
class EnvironmentTest {
    @Test void httpAndRealDatabase() throws Exception {
        try(TestSupport t=new TestSupport();var c=t.app.database().connection();var s=c.createStatement();var r=s.executeQuery("SELECT COUNT(*) FROM orders")) {
            assertEquals(200,t.request("GET","/api/health",null,null).statusCode()); assertTrue(r.next());assertEquals(0,r.getInt(1));
        }
    }
    @Test void browserCanOpenApplication() throws Exception {
        try(TestSupport t=new TestSupport()) { assertEquals("Заказы · Учебный релиз",t.page().title()); }
    }
    @Test void pipelineSignal() { assertFalse(Boolean.getBoolean("demo.fail"),"Контролируемое падение CI: demo.fail=true"); }
}
