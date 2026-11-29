package tuke.sk.clearify.institutions;

import java.net.*;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.institutions.InstitutionService;
import static tuke.sk.clearify.backend.institutions.InstitutionService.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLEARIFY_DATABASE_TEST_URL",matches="jdbc:postgresql://.+/clearify_test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "clearify.database.enabled=true","clearify.database.url=${CLEARIFY_DATABASE_TEST_URL}",
    "clearify.database.username=${CLEARIFY_DATABASE_TEST_USER:clearify_test}",
    "clearify.database.password=${CLEARIFY_DATABASE_TEST_PASSWORD}",
    "clearify.bootstrap.admin-email=","clearify.bootstrap.admin-password=",
    "clearify.bootstrap.user-email=","clearify.bootstrap.user-password="
})
class OnboardingRecoveryPostgresTests {
    @Autowired IdentityAccess identities;
    @Autowired InstitutionService institutions;
    @Autowired JdbcClient jdbc;
    @LocalServerPort int port;
    private final String password="local-test-only-password";
    private final JsonMapper json=JsonMapper.builder().build();

    @Test void ib01a04_accountSurvivesFailedAssignmentAndRetryUsesTheSameIdentity() {
        String email=email(),adminEmail=email(),request=UUID.randomUUID().toString();
        identities.bootstrap(adminEmail,password,Account.Role.ADMIN);var admin=login(adminEmail);
        var input=new Onboard("Recovery fixture",null,email,password);
        String suffix=UUID.randomUUID().toString().replace("-","");
        String function="institutions.reject_onboarding_"+suffix,trigger="reject_onboarding_"+suffix;
        jdbc.sql("CREATE FUNCTION "+function+"() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF NEW.name = 'Recovery fixture' THEN RAISE EXCEPTION 'simulated storage failure'; END IF; RETURN NEW; END $$").update();
        jdbc.sql("CREATE TRIGGER "+trigger+" BEFORE INSERT ON institutions.institution FOR EACH ROW EXECUTE FUNCTION "+function+"()").update();
        SessionIdentity created;
        try {
            assertThrows(DataAccessException.class,()->institutions.create(admin,request,input));
            created=login(email);
            assertTrue(institutions.scopes(created).isEmpty());
        } finally {
            jdbc.sql("DROP TRIGGER "+trigger+" ON institutions.institution").update();
            jdbc.sql("DROP FUNCTION "+function+"()").update();
        }
        var result=institutions.create(admin,request,input);
        assertEquals(created.account().id(),login(email).account().id());
        assertTrue(institutions.scopes(created).stream().anyMatch(s->s.institutionId().equals(result.institutionId())&&s.main()));
        assertEquals(result,institutions.create(admin,request,input));
    }

    @Test void adminCanSignInOnboardAndDelegateThroughTheNormalHttpApi() throws Exception {
        String adminEmail=email(),mainEmail=email(),localEmail=email();
        identities.bootstrap(adminEmail,password,Account.Role.ADMIN);
        try(var client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build()){
            loginHttp(client,adminEmail);
            String requestKey=UUID.randomUUID().toString();
            var created=send(client,"POST","/api/institutions",Map.of("name","Úrad práce — HTTP","location","Košice","representativeEmail",mainEmail,"initialPassword",password),requestKey);
            assertEquals(200,created.statusCode());
            String institution=json.readTree(created.body()).get("institutionId").asString();
            var repeated=send(client,"POST","/api/institutions",Map.of("name","Úrad práce — HTTP","location","Košice","representativeEmail",mainEmail,"initialPassword",password),requestKey);
            assertEquals(created.body(),repeated.body());
            loginHttp(client,mainEmail);
            var branch=send(client,"POST","/api/institutions/"+institution+"/branches",Map.of("designation","Košice — centrum"),null);
            assertEquals(200,branch.statusCode());String branchId=json.readTree(branch.body()).get("id").asString();
            var delegated=send(client,"PUT","/api/institutions/"+institution+"/branch-assignments",Map.of("branches",List.of(Map.of("id",branchId,"version",0)),"representativeEmail",localEmail,"initialPassword",password),UUID.randomUUID().toString());
            assertEquals(200,delegated.statusCode());loginHttp(client,localEmail);
            var edited=send(client,"PUT","/api/institutions/"+institution+"/branches/"+branchId,Map.of("designation","Košice — upravená pobočka","version",1),null);
            assertEquals(200,edited.statusCode());
            var denied=send(client,"PUT","/api/institutions/"+institution,Map.of("name","Denied","version",0),null);
            assertEquals(403,denied.statusCode());assertTrue(denied.body().contains("MAIN_REPRESENTATIVE_REQUIRED"));
            assertEquals(204,send(client,"POST","/api/auth/logout",null,null).statusCode());
            assertEquals(401,send(client,"GET","/api/me/institution-scopes",null,null).statusCode());
            var publicBranch=send(client,"GET","/api/institutions/"+institution+"/branches/"+branchId,null,null);
            assertEquals(200,publicBranch.statusCode());assertFalse(publicBranch.body().contains(localEmail));
        }
    }

    private SessionIdentity login(String email){return identities.resolve(identities.signIn(email,password,null).credential()).orElseThrow();}
    private void loginHttp(HttpClient client,String email) throws Exception {
        assertEquals(200,send(client,"POST","/api/auth/login",Map.of("email",email,"password",password),null).statusCode());
    }
    private HttpResponse<String> send(HttpClient client,String method,String path,Object body,String key) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path));
        if(!"GET".equals(method)){
            var session=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/session")).GET().build(),HttpResponse.BodyHandlers.ofString());
            request.header("X-XSRF-TOKEN",json.readTree(session.body()).get("csrfToken").asString());
        }
        if(key!=null)request.header("Idempotency-Key",key);
        if(body!=null)request.header("Content-Type","application/json");
        request.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return client.send(request.build(),HttpResponse.BodyHandlers.ofString());
    }
    private String email(){return UUID.randomUUID()+"@example.test";}
}
