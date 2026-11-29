package tuke.sk.clearify.sources;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tuke.sk.clearify.backend.identity.*;
import static org.junit.jupiter.api.Assertions.*;

/** Normal HTTP entry point with production adapters talking to isolated protocol providers. */
@EnabledIfEnvironmentVariable(named="CLEARIFY_DATABASE_TEST_URL",matches="jdbc:postgresql://.+/clearify_test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "clearify.database.enabled=true","clearify.database.url=${CLEARIFY_DATABASE_TEST_URL}",
    "clearify.database.username=${CLEARIFY_DATABASE_TEST_USER:clearify_test}","clearify.database.password=${CLEARIFY_DATABASE_TEST_PASSWORD}",
    "clearify.bootstrap.admin-email=","clearify.bootstrap.admin-password=","clearify.bootstrap.user-email=","clearify.bootstrap.user-password="
})
class SourceHttpPostgresTests {
    private static final JsonMapper JSON=JsonMapper.builder().build();
    private static HttpServer provider;private static ExecutorService providerWorkers;
    private static final AtomicBoolean loginRequired=new AtomicBoolean(),manuallyLoggedIn=new AtomicBoolean();
    private static final AtomicReference<String> firecrawlAuthorization=new AtomicReference<>();
    private static final AtomicReference<String> modelInput=new AtomicReference<>();
    @Autowired IdentityAccess identities;@LocalServerPort int port;
    private HttpClient client;private String parent;private final String password="test-local-password";

    @DynamicPropertySource static void providers(DynamicPropertyRegistry properties)throws Exception{
        providerWorkers=Executors.newVirtualThreadPerTaskExecutor();provider=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);provider.setExecutor(providerWorkers);
        provider.createContext("/tika/rmeta/text",exchange->{
            exchange.getRequestBody().readAllBytes();reply(exchange,200,"[{\"Content-Type\":\"text/plain\",\"tk:content\":\"Pravidlá pobočky Košice.\"}]");
        });
        provider.createContext("/model/chat/completions",exchange->{
            modelInput.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
            String chunk=JSON.writeValueAsString(Map.of("choices",List.of(Map.of("delta",Map.of("content","Dokument opisuje pravidlá pobočky Košice."),"finish_reason","stop"))));
            byte[] content=("data: "+chunk+"\n\ndata: [DONE]\n\n").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type","text/event-stream");exchange.sendResponseHeaders(200,content.length);exchange.getResponseBody().write(content);exchange.close();
        });
        provider.createContext("/web/",exchange->{
            firecrawlAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String body=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8),path=exchange.getRequestURI().getPath();
            String response;
            if(path.equals("/web/search"))response="{\"success\":true,\"data\":{\"web\":[{\"url\":\"https://93.184.216.34/discovered\",\"markdown\":\"Verejné podklady\",\"metadata\":{\"title\":\"Nájdený podklad\"}}]}}";
            else if(path.equals("/web/scrape"))response=loginRequired.get()?"{\"success\":true,\"data\":{\"html\":\"<input type='password'>\",\"metadata\":{\"statusCode\":401}}}":"{\"success\":true,\"data\":{\"markdown\":\"Verejné pravidlá\",\"metadata\":{\"url\":\"https://93.184.216.34/policy\"}}}";
            else if(path.equals("/web/interact"))response="{\"success\":true,\"id\":\"session-test\",\"interactiveLiveViewUrl\":\"https://hangar.firecrawl.dev/live#private-test\"}";
            else if(path.endsWith("/execute")){
                var request=JSON.readTree(body);String code=request.path("code").asString();assertFalse(code.contains("context.cookies"));
                String stdout=code.contains("page.evaluate")?JSON.writeValueAsString(manuallyLoggedIn.get()?Map.of("kind","clearify-content","pending",false,"url","https://93.184.216.34/policy","title","Internal policy","text","Interné pravidlá"):Map.of("kind","clearify-content","pending",true)):"";
                response=JSON.writeValueAsString(Map.of("success",true,"stdout",stdout,"exitCode",0));
            }else response="{\"success\":true}";
            reply(exchange,200,response);
        });provider.start();String base="http://127.0.0.1:"+provider.getAddress().getPort();
        properties.add("clearify.tika.base-url",()->base+"/tika");properties.add("clearify.firecrawl.base-url",()->base+"/web");
        properties.add("clearify.firecrawl.api-key",()->"test-web-key");properties.add("clearify.ai.base-url",()->base+"/model");
        properties.add("clearify.ai.api-key",()->"test-model-key");properties.add("clearify.ai.model",()->"test-model");
    }
    @AfterAll static void stopProviders(){if(provider!=null)provider.stop(0);if(providerWorkers!=null)providerWorkers.shutdownNow();}
    @BeforeEach void setup()throws Exception{
        loginRequired.set(false);manuallyLoggedIn.set(false);client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
        String admin=email(),main=email();identities.bootstrap(admin,password,Account.Role.ADMIN);login(admin);
        var created=send("POST","/api/institutions",Map.of("name","Inštitúcia pre HTTP zdroje","representativeEmail",main,"initialPassword",password),Map.of("Idempotency-Key",UUID.randomUUID().toString()));
        assertEquals(200,created.statusCode());parent=JSON.readTree(created.body()).get("institutionId").asString();login(main);
    }
    @AfterEach void closeClient(){client.close();}

    @Test void fileUploadThroughProductionAdaptersRequiresGrillMeBeforePublicOriginal()throws Exception{
        String boundary="clearify-boundary-"+UUID.randomUUID();
        String file="Pravidlá pobočky Košice."+" ".repeat(70000);
        String multipart="--"+boundary+"\r\nContent-Disposition: form-data; name=\"name\"\r\n\r\nPravidlá\r\n--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"policy.txt\"\r\nContent-Type: text/plain\r\n\r\n"+file+"\r\n--"+boundary+"--\r\n";
        var request=HttpRequest.newBuilder(uri("/api/institutions/"+parent+"/sources/files")).header("X-XSRF-TOKEN",csrf())
                .header("Content-Type","multipart/form-data; boundary="+boundary).POST(HttpRequest.BodyPublishers.ofString(multipart)).build();
        var uploaded=client.send(request,HttpResponse.BodyHandlers.ofString());assertEquals(202,uploaded.statusCode(),uploaded.body());
        var body=JSON.readTree(uploaded.body());assertTrue(body.path("limitation").isNull());var review=body.path("review");
        assertTrue(modelInput.get().contains("Pravidlá pobočky Košice."));assertTrue(modelInput.get().contains("system"));
        String source=body.path("upload").path("sourceId").asString(),revision=body.path("upload").path("revisionId").asString();
        String original="/api/public-sources/"+source+"/revisions/"+revision+"/original";
        assertEquals(403,send("GET",original,null,Map.of()).statusCode());
        var confirmation=send("POST","/api/source-reviews/"+review.path("sessionId").asString()+"/confirm",Map.of("targetId",review.path("interpretationId").asString(),"sessionVersion",review.path("sessionVersion").asLong(),"observedDecisionOrder",review.path("latestDecisionOrder").asLong()),Map.of());
        assertEquals(200,confirmation.statusCode(),confirmation.body());assertTrue(confirmation.body().contains("ACCEPTED"));
        var accepted=send("GET",original,null,Map.of());assertEquals(200,accepted.statusCode());assertEquals(file,accepted.body());
        assertFalse(confirmation.body().contains("test-model-key"));assertFalse(uploaded.body().contains(password));
    }
    @Test void discoveryCapturesEvidenceWithoutCreatingAnotherInstitutionOrClaimingReview()throws Exception{
        int before=JSON.readTree(send("GET","/api/institutions",null,Map.of()).body()).size();
        var response=send("POST","/api/institutions/"+parent+"/sources/discover",Map.of("query","pravidlá po škole"),Map.of());
        assertEquals(200,response.statusCode(),response.body());var result=JSON.readTree(response.body());
        assertEquals("CAPTURED",result.path("outcome").asString());assertEquals(1,result.path("captures").size());
        assertEquals("CAPTURED_NOT_REVIEWED",result.path("captures").get(0).path("state").asString());
        assertEquals(before,JSON.readTree(send("GET","/api/institutions",null,Map.of()).body()).size());
        assertEquals("Bearer test-web-key",firecrawlAuthorization.get());assertFalse(response.body().contains("test-web-key"));
    }
    @Test void manualSignInCaptureStaysInternalAndItsBrowserHandleIsNotPublic()throws Exception{
        var registered=send("POST","/api/institutions/"+parent+"/sources/links",Map.of("name","Interný zdroj","url","https://93.184.216.34/policy"),Map.of());
        String id=JSON.readTree(registered.body()).path("id").asString();loginRequired.set(true);
        var refreshed=JSON.readTree(send("POST","/api/sources/"+id+"/refresh",Map.of("version",0),Map.of()).body());
        assertEquals("AUTH_REQUIRED",refreshed.path("outcome").asString());
        var handoff=send("POST","/api/sources/"+id+"/manual-session",Map.of("version",refreshed.path("sourceVersion").asLong()),Map.of());
        assertEquals(200,handoff.statusCode(),handoff.body());String handle=JSON.readTree(handoff.body()).path("handle").asString();
        var pending=send("POST","/api/manual-source-sessions/"+handle+"/capture",null,Map.of());assertEquals("AUTH_REQUIRED",JSON.readTree(pending.body()).path("outcome").asString());
        manuallyLoggedIn.set(true);var result=send("POST","/api/manual-source-sessions/"+handle+"/capture",null,Map.of());assertEquals(200,result.statusCode(),result.body());
        String revision=JSON.readTree(result.body()).path("revisionId").asString();
        assertEquals(403,send("GET","/api/public-sources/"+id+"/revisions/"+revision+"/original",null,Map.of()).statusCode());
        var attribution=JSON.readTree(send("GET","/api/sources/"+id+"/revisions/"+revision+"/attribution",null,Map.of()).body());
        assertEquals(2,attribution.size());assertEquals("internal file",attribution.path("label").asString());
    }
    private void login(String email)throws Exception{assertEquals(200,send("POST","/api/auth/login",Map.of("email",email,"password",password),Map.of()).statusCode());}
    private String csrf()throws Exception{return JSON.readTree(client.send(HttpRequest.newBuilder(uri("/api/auth/session")).GET().build(),HttpResponse.BodyHandlers.ofString()).body()).path("csrfToken").asString();}
    private HttpResponse<String> send(String method,String path,Object body,Map<String,String> headers)throws Exception{
        var request=HttpRequest.newBuilder(uri(path));if(!method.equals("GET"))request.header("X-XSRF-TOKEN",csrf());
        headers.forEach(request::header);if(body!=null)request.header("Content-Type","application/json");
        request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        return client.send(request.build(),HttpResponse.BodyHandlers.ofString());
    }
    private URI uri(String path){return URI.create("http://localhost:"+port+path);}
    private String email(){return UUID.randomUUID()+"@example.test";}
    private static void reply(com.sun.net.httpserver.HttpExchange exchange,int status,String body)throws java.io.IOException{byte[] bytes=body.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type","application/json");exchange.sendResponseHeaders(status,bytes.length);exchange.getResponseBody().write(bytes);exchange.close();}
}
