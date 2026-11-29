package tuke.sk.clearify.sources;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import tools.jackson.databind.json.JsonMapper;
import tuke.sk.clearify.backend.integration.*;
import tuke.sk.clearify.backend.sources.*;
import static org.junit.jupiter.api.Assertions.*;

/** Real HTTP adapter contract, isolated from paid providers and internet DNS. */
class SourceAdapterContractTests {
    private HttpServer server;private ExecutorService workers;private HttpClient client;private String base;
    private final JsonMapper json=JsonMapper.builder().build();
    private final AtomicReference<String> response=new AtomicReference<>();
    private final AtomicReference<String> sent=new AtomicReference<>(),authorization=new AtomicReference<>();
    private final AtomicInteger status=new AtomicInteger(200);private final AtomicBoolean stall=new AtomicBoolean();
    @BeforeEach void setup()throws Exception{
        workers=Executors.newVirtualThreadPerTaskExecutor();server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.setExecutor(workers);
        server.createContext("/",exchange->{
            sent.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] bytes=response.get().getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type","application/json");
            exchange.sendResponseHeaders(status.get(),bytes.length);
            try{if(stall.get())Thread.sleep(10000);exchange.getResponseBody().write(bytes);}catch(Exception interrupted){Thread.currentThread().interrupt();}finally{exchange.close();}
        });server.start();base="http://127.0.0.1:"+server.getAddress().getPort();client=HttpClient.newHttpClient();
    }
    @AfterEach void stop(){server.stop(0);workers.shutdownNow();client.close();}
    private TikaDocumentExtractor tika(){return new TikaDocumentExtractor(new BoundedHttp(client),base,2);}
    private FirecrawlWebRetriever firecrawl(){return new FirecrawlWebRetriever(new BoundedHttp(client),base,"test-provider-secret",2);}
    @Test void src03a06_tikaReturnsRealTextButDoesNotInventPublicationOrVerification(){
        response.set("[{\"Content-Type\":\"text/plain; charset=UTF-8\",\"X-TIKA:content\":\"Pravidlá školy\"}]");
        var extracted=tika().extract("Pravidlá školy".getBytes(StandardCharsets.UTF_8),"policy.txt");
        assertTrue(extracted.usable());assertEquals("Pravidlá školy",extracted.text());assertEquals("text/plain",extracted.mediaType());
    }
    @Test void src03a07_emptyAndPartialExtractionAreLimitations(){
        response.set("[{\"Content-Type\":\"application/pdf\",\"X-TIKA:content\":\"\"}]");
        assertEquals("NO_TEXT_LAYER_OR_UNREADABLE_DOCUMENT",tika().extract(new byte[]{1},"scan.pdf").limitation());
        response.set("[{\"Content-Type\":\"text/plain\",\"X-TIKA:content\":\"partial\",\"X-TIKA:EXCEPTION:parse_exception\":\"private diagnostic\"}]");
        var limited=tika().extract(new byte[]{1},"policy.txt");assertFalse(limited.usable());assertNull(limited.text());
    }
    @Test void aDisguisedDocumentDoesNotBypassTheApprovedFormatAllowlist(){
        response.set("[{\"Content-Type\":\"text/html\",\"X-TIKA:content\":\"HTML\"}]");
        assertEquals("DOCUMENT_TYPE_MISMATCH",tika().extract(new byte[]{1},"policy.txt").limitation());
    }
    @Test void extractionHasABoundedDeadlineEvenAfterResponseHeaders(){
        response.set("[]");stall.set(true);
        assertTimeoutPreemptively(Duration.ofSeconds(4),()->assertFalse(tika().extract(new byte[]{1},"policy.txt").usable()));
    }
    @Test void src02a01_firecrawlPreservesCapturedOriginAndOnlyKnownPublicationDate(){
        response.set("{\"success\":true,\"data\":{\"markdown\":\"Pravidlá poisťovne\",\"html\":\"<main>Pravidlá</main>\",\"metadata\":{\"url\":\"https://93.184.216.34/policy\",\"publishedTime\":\"2026-11-01T10:00:00Z\"}}}");
        var result=firecrawl().scrape("https://93.184.216.34/policy");assertEquals(WebRetriever.Outcome.CAPTURED,result.outcome());
        assertEquals(LocalDate.parse("2026-11-01"),result.pages().getFirst().publishedOn());assertEquals("Bearer test-provider-secret",authorization.get());
        assertFalse(sent.get().contains("profile"));assertFalse(result.toString().contains("test-provider-secret"));
    }
    @Test void src02a03_loginRequiredIsDistinctFromProviderAuthenticationFailure(){
        response.set("{\"success\":true,\"data\":{\"markdown\":\"Sign in\",\"html\":\"<form><input type='password' value='MUST-NOT-BE-CAPTURED'></form>\",\"metadata\":{\"statusCode\":200}}}");
        var pending=firecrawl().scrape("https://93.184.216.34/policy");assertEquals(WebRetriever.Outcome.AUTH_REQUIRED,pending.outcome());assertTrue(pending.pages().isEmpty());
        status.set(401);response.set("{\"error\":\"test-provider-secret\"}");
        var failed=firecrawl().scrape("https://93.184.216.34/policy");assertEquals(WebRetriever.Outcome.FAILED,failed.outcome());
        assertEquals("FIRECRAWL_AUTHENTICATION_FAILED",failed.limitation());assertFalse(failed.toString().contains("test-provider-secret"));
    }
    @Test void src02a05_noResultIsDifferentFromMalformedProviderOutput(){
        response.set("{\"success\":true,\"data\":{\"web\":[]}}");assertEquals(WebRetriever.Outcome.NO_RESULT,firecrawl().search("postup po škole").outcome());
        response.set("{\"success\":true,\"data\":{}}");assertEquals(WebRetriever.Outcome.FAILED,firecrawl().search("postup po škole").outcome());
    }
    @Test void srcR12_unknownPublicationDateStaysUnknown(){
        response.set("{\"success\":true,\"data\":{\"markdown\":\"Pravidlá\",\"metadata\":{\"url\":\"https://93.184.216.34/policy\"}}}");
        assertNull(firecrawl().scrape("https://93.184.216.34/policy").pages().getFirst().publishedOn());
    }
    @Test void srcR08_manualCaptureUsesOnlyAllowlistedContentAndNeverRequestsCookies(){
        var captured=Map.of("kind","clearify-content","pending",false,"url","https://93.184.216.34/policy","title","Policy","text","Pravidlá");
        response.set(json.writeValueAsString(Map.of("success",true,"stdout",json.writeValueAsString(captured),"exitCode",0)));
        var browser=new WebRetriever.Browser("test-session","https://hangar.firecrawl.dev/live#private",Instant.now().plusSeconds(300));
        var result=firecrawl().captureManualBrowser(browser,"https://93.184.216.34");assertEquals(WebRetriever.Outcome.CAPTURED,result.outcome());
        assertFalse(sent.get().contains("context.cookies"));assertFalse(sent.get().contains("storageState"));assertFalse(sent.get().contains("localStorage"));
        assertTrue(sent.get().contains("querySelectorAll"));
    }
}
