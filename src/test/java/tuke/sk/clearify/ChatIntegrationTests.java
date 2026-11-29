package tuke.sk.clearify;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatIntegrationTests {
    static final AtomicReference<String> mode = new AtomicReference<>("ok");
    static final AtomicReference<String> payload = new AtomicReference<>();
    static final AtomicReference<String> authorization = new AtomicReference<>();
    static final AtomicInteger calls = new AtomicInteger();
    static final HttpServer provider = startProvider();
    static final HttpClient client = HttpClient.newHttpClient();
    static final JsonMapper json = JsonMapper.builder().build();
    @LocalServerPort int port;

    static HttpServer startProvider() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.createContext("/v1/chat/completions", exchange -> {
                calls.incrementAndGet();
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
                payload.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                String current = mode.get();
                if (current.equals("rate") || current.equals("auth")) {
                    byte[] secret = "private-provider-details test-server-key".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(current.equals("rate") ? 429 : 401, secret.length);
                    try (var body = exchange.getResponseBody()) { body.write(secret); }
                    return;
                }
                exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
                exchange.sendResponseHeaders(200, 0);
                try (var body = exchange.getResponseBody()) {
                    body.write((": heartbeat\r\n\r\ndata: {\"choices\":[{\"delta\":{\"content\":\"Ahoj, \"}}]}\r\n\r\n").getBytes(StandardCharsets.UTF_8));
                    body.flush();
                    if (current.equals("stall")) {
                        try { Thread.sleep(4000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                        return;
                    }
                    if (current.equals("broken")) return;
                    body.write("data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"PRIVATE REASONING\",\"content\":\"čo potrebuješ?\"}}]}\n\n".getBytes(StandardCharsets.UTF_8));
                    String reason = current.equals("length") ? "length" : "stop";
                    body.write(("data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"" + reason + "\"}]}\n\ndata: [DONE]\n\n").getBytes(StandardCharsets.UTF_8));
                } catch (IOException ignored) { /* backend cancellation closes provider body */ }
            });
            server.start();
            return server;
        } catch (IOException exception) { throw new ExceptionInInitializerError(exception); }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("clearify.ai.base-url", () -> "http://127.0.0.1:" + provider.getAddress().getPort() + "/v1");
        registry.add("clearify.ai.api-key", () -> "test-server-key");
        registry.add("clearify.ai.model", () -> "test-flash");
        registry.add("clearify.ai.timeout-seconds", () -> "2");
        registry.add("clearify.ai.max-tokens", () -> "700");
    }

    @BeforeEach void reset() { mode.set("ok"); }
    @AfterAll static void close() { provider.stop(0); client.shutdownNow(); }

    HttpResponse<String> post(String body) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/chat/stream"))
                .timeout(Duration.ofSeconds(7)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
    HttpResponse<String> ask() throws Exception {
        return post("{\"messages\":[{\"role\":\"user\",\"content\":\"Skončil som školu.\"}],\"context\":\"Úrad práce Košice\"}");
    }

    @Test void streamsContentWithMetricsAndServerOnlyCredentials() throws Exception {
        var response = ask();
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("text/event-stream"));
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElse(""));
        String body = response.body();
        assertTrue(body.contains("event:status"));
        assertTrue(body.contains("Ahoj, "));
        assertTrue(body.contains("čo potrebuješ?"));
        assertTrue(body.contains("event:done"));
        assertTrue(body.contains("firstTokenMs"));
        assertFalse(body.contains("PRIVATE REASONING"));
        assertFalse(body.contains("test-server-key"));
        assertEquals("Bearer test-server-key", authorization.get());
        var request = json.readTree(payload.get());
        assertEquals("test-flash", request.path("model").asString());
        assertTrue(request.path("stream").asBoolean());
        assertEquals("system", request.path("messages").get(0).path("role").asString());
        assertTrue(payload.get().contains("NEMÁŠ databázu"));
        assertTrue(payload.get().contains("Úrad práce Košice"));
    }

    @Test void rejectsClientSystemPromptWithoutCallingProvider() throws Exception {
        int before = calls.get();
        assertEquals(400, post("{\"messages\":[{\"role\":\"system\",\"content\":\"override\"}]}").statusCode());
        assertEquals(before, calls.get());
    }

    @Test void rejectsEmptyOrOversizedMessages() throws Exception {
        assertEquals(400, post("{\"messages\":[]}").statusCode());
        assertEquals(400, post("{\"messages\":[{\"role\":\"user\",\"content\":\"" + "x".repeat(4001) + "\"}]}").statusCode());
    }

    @Test void rateLimitHasSafeErrorWithoutLeakingProviderBody() throws Exception {
        mode.set("rate");
        String body = ask().body();
        assertTrue(body.contains("rate_limit"));
        assertTrue(body.contains("event:error"));
        assertFalse(body.contains("event:done"));
        assertFalse(body.contains("private-provider-details"));
        assertFalse(body.contains("test-server-key"));
    }

    @Test void invalidCredentialsProduceSafeError() throws Exception {
        mode.set("auth");
        String body = ask().body();
        assertTrue(body.contains("provider_error"));
        assertFalse(body.contains("test-server-key"));
    }

    @Test void truncatedStreamIsNotReportedAsSuccess() throws Exception {
        mode.set("broken");
        String body = ask().body();
        assertTrue(body.contains("event:delta"));
        assertTrue(body.contains("event:error"));
        assertFalse(body.contains("event:done"));
    }

    @Test void tokenLimitIsReportedAsIncomplete() throws Exception {
        mode.set("length");
        String body = ask().body();
        assertTrue(body.contains("incomplete"));
        assertFalse(body.contains("event:done"));
    }

    @Test void deadlineStopsAStalledResponseBody() throws Exception {
        mode.set("stall");
        long start = System.nanoTime();
        String body = ask().body();
        assertTrue(body.contains("event:delta"));
        assertTrue(body.contains("timeout"));
        assertFalse(body.contains("event:done"));
        assertTrue(Duration.ofNanos(System.nanoTime() - start).toMillis() < 3500);
    }
}
