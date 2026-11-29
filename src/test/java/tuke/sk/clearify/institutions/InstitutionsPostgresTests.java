package tuke.sk.clearify.institutions;

import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.server.ResponseStatusException;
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
class InstitutionsPostgresTests {
    @Autowired InstitutionService service;
    @Autowired IdentityAccess identities;
    @Autowired JdbcClient jdbc;
    @LocalServerPort int port;
    private SessionIdentity admin,main,local,user;
    private UUID institution;
    private String mainEmail,localEmail;
    private final String password="local-test-only-password";
    private final JsonMapper json=JsonMapper.builder().build();

    @BeforeEach void setup() {
        admin=account(Account.Role.ADMIN);user=account(Account.Role.USER);
        mainEmail=email();localEmail=email();
        institution=service.create(admin,key(),new Onboard("Úrad práce Košice","Košice",mainEmail,password)).institutionId();
        main=login(mainEmail,password);
        identities.bootstrap(localEmail,password,Account.Role.REPRESENTATIVE);local=login(localEmail,password);
    }
    @Test void ib01a01_registrationIncludesExactlyOneMainRepresentativeAndMayHaveNoBranches() {
        assertEquals("Úrad práce Košice",service.institution(institution).name());
        assertTrue(service.branches(institution).isEmpty());
        assertTrue(service.scopes(main).stream().anyMatch(s->s.institutionId().equals(institution)&&s.main()));
    }
    @Test void approvedOnboardingPolicy_existingRepresentativeIsReusedWithoutResettingCredentials() {
        var second=service.create(admin,key(),new Onboard("Druhá inštitúcia",null,mainEmail,"ignored-new-password"));
        assertEquals(main.account().id(),login(mainEmail,password).account().id());
        assertTrue(service.scopes(main).stream().anyMatch(s->s.institutionId().equals(second.institutionId())&&s.main()));
        assertThrows(ResponseStatusException.class,()->identities.signIn(mainEmail,"ignored-new-password",null));
    }
    @Test void ia02a01_existingUserCannotBeSilentlyElevatedToRepresentative() {
        expect(HttpStatus.CONFLICT,()->service.create(admin,key(),new Onboard("Invalid",null,user.account().email(),password)));
        assertTrue(service.scopes(user).isEmpty());
    }
    @Test void ib01a02_nonAdminCannotRegisterAnInstitution() {
        int before=service.institutions().size();
        expect(HttpStatus.FORBIDDEN,()->service.create(main,key(),new Onboard("Invalid",null,email(),password)));
        assertEquals(before,service.institutions().size());
    }
    @Test void ib01a05_matchingRetryCreatesNeitherDuplicateInstitutionNorAccount() {
        String request=key();String email=email();var input=new Onboard("Nemocnica",null,email,password);
        var first=service.create(admin,request,input);var retry=service.create(admin,request,input);
        assertEquals(first,retry);
        expect(HttpStatus.CONFLICT,()->service.create(admin,request,new Onboard("Changed",null,email,password)));
    }
    @Test void ib02a04_staleInstitutionEditDoesNotOverwriteNewerDetails() {
        service.edit(main,institution,new Details("Nový názov","Košice",0L));
        expect(HttpStatus.CONFLICT,()->service.edit(main,institution,new Details("Stará zmena",null,0L)));
        assertEquals("Nový názov",service.institution(institution).name());
    }
    @Test void ib03a05_twoBranchesInTheSameCityKeepSeparateIdentities() {
        var first=branch();var second=branch();assertNotEquals(first.id(),second.id());
        assertEquals(2,service.branches(institution).size());
        expect(HttpStatus.FORBIDDEN,()->service.createBranch(local,institution,new BranchDetails("Cudzia",null,null)));
    }
    @Test void ib04a01_oneRepresentativeCanEditTwoAssignedBranchesButNotTheirParent() {
        var first=branch();var second=branch();
        service.assign(main,institution,key(),assignment(localEmail,first,second));
        service.editBranch(local,institution,first.id(),new BranchDetails("Prvá zmena",null,1L));
        service.editBranch(local,institution,second.id(),new BranchDetails("Druhá zmena",null,1L));
        expect(HttpStatus.FORBIDDEN,()->service.edit(local,institution,new Details("Nepovolené",null,0L)));
        expect(HttpStatus.FORBIDDEN,()->service.assign(local,institution,key(),assignment(null,service.branch(institution,first.id()))));
    }
    @Test void ib04a04_removingOneAssignmentPreservesTheAccountAndOtherAssignment() {
        var first=branch();var second=branch();service.assign(main,institution,key(),assignment(localEmail,first,second));
        service.assign(main,institution,key(),assignment(null,service.branch(institution,first.id())));
        expect(HttpStatus.FORBIDDEN,()->service.editBranch(local,institution,first.id(),new BranchDetails("Denied",null,2L)));
        assertEquals(local.account().id(),login(localEmail,password).account().id());
        service.editBranch(local,institution,second.id(),new BranchDetails("Allowed",null,1L));
        service.editBranch(main,institution,first.id(),new BranchDetails("Main still controls",null,2L));
    }
    @Test void ib04a07_assignmentBatchIsAllOrNoneWhenOneBranchIsStale() {
        var first=branch();var second=branch();
        service.editBranch(main,institution,second.id(),new BranchDetails("Changed",null,0L));
        expect(HttpStatus.CONFLICT,()->service.assign(main,institution,key(),assignment(localEmail,first,second)));
        assertTrue(service.scopes(local).isEmpty());assertEquals(0,service.branch(institution,first.id()).version());
    }
    @Test void completedRetryAfterLaterReassignmentDoesNotRestoreOldAssignments() {
        var first=branch();String request=key();var original=assignment(localEmail,first);
        var completed=service.assign(main,institution,request,original);
        var replacement=account(Account.Role.REPRESENTATIVE);
        service.assign(main,institution,key(),assignment(replacement.account().email(),service.branch(institution,first.id())));
        assertEquals(completed,service.assign(main,institution,request,original));
        assertTrue(service.scopes(local).isEmpty());
        assertTrue(service.scopes(replacement).stream().anyMatch(s->s.branchIds().contains(first.id())));
    }
    @Test void ib02a05_currentAccountRoleIsRecheckedAtWriteTime() {
        jdbc.sql("UPDATE identity_access.account SET role='USER' WHERE id=:id").param("id",main.account().id()).update();
        expect(HttpStatus.FORBIDDEN,()->service.edit(main,institution,new Details("Denied",null,0L)));
        assertEquals("Úrad práce Košice",service.institution(institution).name());
    }
    @Test void ib05a03_wrongParentIsNotAcceptedAsBranchMembership() {
        var first=branch();expect(HttpStatus.CONFLICT,()->service.branch(UUID.randomUUID(),first.id()));
        expect(HttpStatus.NOT_FOUND,()->service.branch(institution,UUID.randomUUID()));
    }
    @Test void competingEditsCannotSilentlyOverwriteEachOther() throws Exception {
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            var start=new CountDownLatch(1);
            Callable<Boolean> attempt=()->{start.await();try{service.edit(main,institution,new Details("Concurrent",null,0L));return true;}catch(ResponseStatusException error){assertEquals(409,error.getStatusCode().value());return false;}};
            var first=workers.submit(attempt);var second=workers.submit(attempt);start.countDown();
            assertNotEquals(first.get(5,TimeUnit.SECONDS),second.get(5,TimeUnit.SECONDS));
            assertEquals(1,service.institution(institution).version());
        }
    }
    @Test void ib05a01_guestReadsOmitRepresentativeAndInternalOperationFields() throws Exception {
        try(var client=HttpClient.newHttpClient()){
            var response=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/institutions/"+institution)).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,response.statusCode());
            assertFalse(response.body().contains(main.account().id().toString()));
            assertFalse(response.body().contains("representative"));assertFalse(response.body().contains("fingerprint"));
        }
    }
    private Branch branch(){return service.createBranch(main,institution,new BranchDetails("Košice", "Košice",null));}
    private Assignment assignment(String email,Branch... branches){return new Assignment(Arrays.stream(branches).map(b->new SelectedBranch(b.id(),b.version())).toList(),email,null);}
    private SessionIdentity account(Account.Role role){String email=email();identities.bootstrap(email,password,role);return login(email,password);}
    private SessionIdentity login(String email,String password){return identities.resolve(identities.signIn(email,password,null).credential()).orElseThrow();}
    private String email(){return UUID.randomUUID()+"@example.test";}
    private String key(){return UUID.randomUUID().toString();}
    private void expect(HttpStatus status,Runnable action){assertEquals(status.value(),assertThrows(ResponseStatusException.class,action::run).getStatusCode().value());}
}
