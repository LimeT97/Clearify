package tuke.sk.clearify.identity;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;
import tuke.sk.clearify.backend.identity.*;
import static org.junit.jupiter.api.Assertions.*;

/** IA-01 acceptance behavior against PostgreSQL and the normal HTTP boundary. */
@EnabledIfEnvironmentVariable(named="CLEARIFY_DATABASE_TEST_URL",matches="jdbc:postgresql://.+/clearify_test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "clearify.database.enabled=true",
    "clearify.database.url=${CLEARIFY_DATABASE_TEST_URL}",
    "clearify.database.username=${CLEARIFY_DATABASE_TEST_USER:clearify_test}",
    "clearify.database.password=${CLEARIFY_DATABASE_TEST_PASSWORD}",
    "clearify.bootstrap.admin-email=", "clearify.bootstrap.admin-password=",
    "clearify.bootstrap.user-email=", "clearify.bootstrap.user-password=", "clearify.ai.api-key="
})
class IdentityPostgresTests {
    @LocalServerPort int port;
    @Autowired IdentityAccess identities;
    @Autowired JdbcClient jdbc;
    @Autowired TestClock clock;
    private final JsonMapper json=JsonMapper.builder().build();
    private HttpClient client;
    private String email;
    private final String password="local-test-only-password";

    @BeforeEach void setUp() {
        clock.time.set(Instant.parse("2026-11-29T10:00:00Z"));
        email=UUID.randomUUID()+"@example.test";
        identities.bootstrap(email,password,Account.Role.USER);
        client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
    }
    @AfterEach void close() { client.close(); }

    @Test void ia01a01_guestCanUsePublicGuidanceButNotProtectedOperations() throws Exception {
        var session=send("GET","/api/auth/session",null,null);
        assertEquals(200,session.statusCode());
        assertTrue(json.readTree(session.body()).get("account").isNull());
        assertEquals(200,send("GET","/api/status",null,null).statusCode());
        assertEquals(401,send("GET","/api/private-test",null,null).statusCode());
        assertEquals(503,send("POST","/api/chat/stream",Map.of("messages",new Object[]{Map.of("role","user","content","Ahoj")}),null).statusCode());
    }

    @Test void ia01a02_validCredentialsEstablishStableIdentityWithoutDisclosingCredentials() throws Exception {
        var response=login("  "+email.toUpperCase(java.util.Locale.ROOT)+"  ",password);
        assertEquals(200,response.statusCode());
        String id=json.readTree(response.body()).get("id").asString();
        assertFalse(response.body().contains(password));
        assertFalse(response.body().contains("verifier"));
        assertEquals(email,json.readTree(response.body()).get("email").asString());
        assertTrue(response.headers().allValues("set-cookie").stream().anyMatch(c -> c.contains("HttpOnly") && c.contains("SameSite=Lax") && c.contains("Max-Age=43200")));
        var session=json.readTree(send("GET","/api/auth/session",null,null).body());
        assertEquals(id,session.get("account").get("id").asString());
        assertEquals("USER",session.get("account").get("role").asString());
        String stored=jdbc.sql("SELECT password_verifier FROM identity_access.account WHERE email_key=:email").param("email",email).query(String.class).single();
        assertNotEquals(password,stored);
    }

    @Test void ia01a03_invalidCredentialsDoNotEstablishSession() throws Exception {
        assertEquals(401,login(email,"incorrect-password").statusCode());
        assertTrue(json.readTree(send("GET","/api/auth/session",null,null).body()).get("account").isNull());
        assertEquals(0,jdbc.sql("SELECT count(*) FROM identity_access.account_session s JOIN identity_access.account a ON a.id=s.account_id WHERE a.email_key=:email")
                .param("email",email).query(Integer.class).single());
    }

    @Test void ia01a03_signOutImmediatelyInvalidatesTheOriginalCredential() throws Exception {
        var login=login(email,password); assertEquals(200,login.statusCode());
        String token=credential(login);
        assertTrue(identities.resolve(token).isPresent());
        assertEquals(204,send("POST","/api/auth/logout",null,csrf()).statusCode());
        assertTrue(identities.resolve(token).isEmpty());
        assertEquals(401,send("GET","/api/private-test",null,null).statusCode());
    }

    @Test void approvedSessionPolicy_expiresAtTwelveHoursWithoutSlidingExtension() throws Exception {
        assertEquals(200,login(email,password).statusCode());
        clock.time.set(Instant.parse("2026-11-29T21:59:59Z"));
        assertFalse(json.readTree(send("GET","/api/auth/session",null,null).body()).get("account").isNull());
        clock.time.set(Instant.parse("2026-11-29T22:00:00Z"));
        assertTrue(json.readTree(send("GET","/api/auth/session",null,null).body()).get("account").isNull());
        assertEquals(401,send("GET","/api/private-test",null,null).statusCode());
    }

    @Test void iaR02_currentRoleIsResolvedOnEveryRequest() throws Exception {
        assertEquals(200,login(email,password).statusCode());
        jdbc.sql("UPDATE identity_access.account SET role='ADMIN' WHERE email_key=:email").param("email",email).update();
        assertEquals("ADMIN",json.readTree(send("GET","/api/auth/session",null,null).body()).get("account").get("role").asString());
    }

    @Test void authenticationMutationsRequireCsrfProtection() throws Exception {
        assertEquals(403,send("POST","/api/auth/login",Map.of("email",email,"password",password),null).statusCode());
        assertEquals(200,login(email,password).statusCode());
        assertEquals(403,send("POST","/api/auth/logout",null,null).statusCode());
    }

    @Test void bootstrapRestartPreservesExistingAccountAndPassword() throws Exception {
        identities.bootstrap(email,"another-initial-password",Account.Role.USER);
        assertEquals(200,login(email,password).statusCode());
        assertEquals(401,login(email,"another-initial-password").statusCode());
    }

    private String csrf() throws Exception { return json.readTree(send("GET","/api/auth/session",null,null).body()).get("csrfToken").asString(); }
    private HttpResponse<String> login(String email,String password) throws Exception {
        return send("POST","/api/auth/login",Map.of("email",email,"password",password),csrf());
    }
    private HttpResponse<String> send(String method,String path,Object body,String csrf) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).timeout(Duration.ofSeconds(10));
        if (csrf!=null) request.header("X-XSRF-TOKEN",csrf);
        if (body!=null) request.header("Content-Type","application/json");
        request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return client.send(request.build(),HttpResponse.BodyHandlers.ofString());
    }
    private String credential(HttpResponse<String> login) {
        return login.headers().allValues("set-cookie").stream().filter(c -> c.startsWith("CLEARIFY_SESSION="))
                .findFirst().orElseThrow().split(";",2)[0].substring("CLEARIFY_SESSION=".length());
    }

    @TestConfiguration static class TimeConfiguration {
        @Bean @Primary TestClock testClock() { return new TestClock(); }
    }
    static class TestClock extends Clock {
        final AtomicReference<Instant> time=new AtomicReference<>(Instant.parse("2026-11-29T10:00:00Z"));
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return time.get(); }
    }
}
