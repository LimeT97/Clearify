package tuke.sk.clearify.knowledge;

import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.net.http.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.server.ResponseStatusException;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.institutions.InstitutionService;
import tuke.sk.clearify.backend.knowledge.*;
import tuke.sk.clearify.backend.review.*;
import tuke.sk.clearify.backend.sources.*;
import tuke.sk.clearify.backend.feedback.FeedbackService;
import tuke.sk.clearify.backend.integration.IntegrationFailure;
import static tuke.sk.clearify.backend.knowledge.KnowledgeGenerator.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLEARIFY_DATABASE_TEST_URL",matches="jdbc:postgresql://.+/clearify_test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "clearify.database.enabled=true","clearify.database.url=${CLEARIFY_DATABASE_TEST_URL}",
    "clearify.database.username=${CLEARIFY_DATABASE_TEST_USER:clearify_test}","clearify.database.password=${CLEARIFY_DATABASE_TEST_PASSWORD}",
    "clearify.bootstrap.admin-email=","clearify.bootstrap.admin-password=","clearify.bootstrap.user-email=","clearify.bootstrap.user-password="
})
class KnowledgeFeedbackPostgresTests {
    @Autowired IdentityAccess identities;@Autowired InstitutionService institutions;@Autowired SourceService sources;
    @Autowired UploadPreparationService uploads;@Autowired UploadReviewService uploadReviews;@Autowired KnowledgeService knowledge;
    @Autowired KnowledgeReviewService reviews;@Autowired FeedbackService feedback;@Autowired FakeGenerator generator;@Autowired TestClock clock;@Autowired JdbcClient jdbc;
    @LocalServerPort int port;
    SessionIdentity admin,main,local,user,other,outsider;UUID institution,branch;SourceService.Upload material;
    static final String PASSWORD="isolated-test-password";
    static final String TEXT="Prijímanie žiadostí je v pondelok od 8:00 do 12:00. Prineste vyplnenú žiadosť. Kontakt: +421 55 123 4567.";
    @BeforeEach void setup(){
        clock.time.set(Instant.parse("2027-01-31T12:00:00Z"));generator.after=null;generator.unsupported=false;generator.empty=false;
        admin=account(Account.Role.ADMIN);user=account(Account.Role.USER);other=account(Account.Role.USER);outsider=account(Account.Role.REPRESENTATIVE);
        String representative=email();institution=institutions.create(admin,email(),new InstitutionService.Onboard("Testovaná inštitúcia","Košice",representative,PASSWORD)).institutionId();main=login(representative);
        branch=institutions.createBranch(main,institution,new InstitutionService.BranchDetails("Pobočka",null,null)).id();local=account(Account.Role.REPRESENTATIVE);
        institutions.assign(main,institution,email(),new InstitutionService.Assignment(List.of(new InstitutionService.SelectedBranch(branch,0L)),local.account().email(),null));
        material=admit(null,false);
    }
    @Test void kp01a01_unadmittedFileCannotPrepareReusableContent(){
        var emptyInstitution=institutions.create(admin,email(),new InstitutionService.Onboard("Bez podkladov","Košice",email(),PASSWORD)).institutionId();
        sources.stage(admin,emptyInstitution,null,"Čakajúci dokument","policy.txt",TEXT.getBytes(StandardCharsets.UTF_8),false,false);
        expect(409,()->knowledge.generate(admin,emptyInstitution,request(null,null)));assertTrue(knowledge.publishedList(emptyInstitution,null).isEmpty());
    }
    @Test void kp02a01_namedProcedureNeedsExactReviewBeforePublication(){
        var prepared=generate(null,"Vydanie potvrdenia");expect(404,()->knowledge.published(prepared.itemId()));
        var pending=reviews.view(main,prepared.reviewSessionId());assertNull(pending.decision());assertEquals("PENDING",pending.content().reviewState());
        var reviewed=decide(main,pending,"CONFIRMED");var published=knowledge.published(prepared.itemId());
        assertEquals(prepared.revisionId(),published.revisionId());assertEquals(main.account().id(),published.verifiedBy());assertEquals(LocalDate.of(2027,1,31),published.lastVerifiedOn());
        assertEquals(1,published.steps().size());assertEquals(1,published.checklist().size());assertFalse(published.checklist().getFirst().sources().isEmpty());assertEquals("ACKNOWLEDGED",reviewed.decision().delivery());
    }
    @Test void kp04a03_visibleContentDisappearsAfterRejectionAndCannotBeResurrectedByOldAcceptance(){
        var prepared=generate(null,"Vydanie potvrdenia");var first=decide(main,reviews.view(main,prepared.reviewSessionId()),"CONFIRMED");
        assertTrue(knowledge.publishedList(institution,null).stream().anyMatch(p->p.id().equals(prepared.itemId())));
        var next=reviews.open(main,prepared.revisionId(),"recheck");var rejection=decide(main,next,"REJECTED");
        assertEquals(first.content().verifiedOn(),rejection.content().verifiedOn());expect(404,()->knowledge.published(prepared.itemId()));assertTrue(knowledge.publishedList(institution,null).isEmpty());
        expect(409,()->decide(main,reviews.view(main,prepared.reviewSessionId()),"CONFIRMED"));expect(404,()->knowledge.published(prepared.itemId()));
    }
    @Test void ir02_decisionRetryHasOriginalIdentityAndDate(){
        var prepared=generate(null,"Vydanie potvrdenia");var view=reviews.view(main,prepared.reviewSessionId());var first=decide(main,view,"CONFIRMED");clock.time.set(clock.instant().plusSeconds(120));
        var second=decide(main,view,"CONFIRMED");assertEquals(first.decision().id(),second.decision().id());assertEquals(first.decision().decidedAt(),second.decision().decidedAt());assertEquals(first.content().reviewVersion(),second.content().reviewVersion());
        expect(409,()->decide(main,view,"REJECTED"));
    }
    @Test void kp04a07_replacementDraftKeepsAcceptedCurrentAndNeverCopiesApproval(){
        var original=accepted();var current=knowledge.published(original.itemId());
        var correction=knowledge.generate(main,institution,new KnowledgeService.Request(null,"Vydanie potvrdenia",original.itemId(),current.version(),"Spresni text pre návštevu.")).getFirst();
        assertNotEquals(original.revisionId(),correction.revisionId());assertEquals(original.revisionId(),knowledge.published(original.itemId()).revisionId());assertNull(reviews.view(main,correction.reviewSessionId()).content().verifiedOn());
        decide(main,reviews.view(main,correction.reviewSessionId()),"CONFIRMED");assertEquals(correction.revisionId(),knowledge.published(original.itemId()).revisionId());
    }
    @Test void kp04a05_lateOlderAcceptanceDoesNotReplaceNewerCurrent(){
        var original=accepted();var correction=knowledge.generate(main,institution,new KnowledgeService.Request(null,"Vydanie potvrdenia",original.itemId(),knowledge.published(original.itemId()).version(),"Spresnenie")).getFirst();
        decide(main,reviews.view(main,correction.reviewSessionId()),"CONFIRMED");decide(main,reviews.open(main,original.revisionId(),"later"),"CONFIRMED");assertEquals(correction.revisionId(),knowledge.published(original.itemId()).revisionId());
    }
    @Test void kp01a06_internalSourceDisclosesOnlyItsNameAndInternalLabel(){
        sources.remove(main,material.sourceId(),material.sourceVersion());var secret=admit(null,true);var prepared=accepted();
        var result=knowledge.published(prepared.itemId());assertEquals(List.of(Map.of("name","Pravidlá","label","internal file")),result.sources());
        assertEquals(Set.of("name","label"),result.steps().getFirst().sources().getFirst().keySet());assertFalse(result.toString().contains(secret.revisionId().toString()));
        var representativeView=reviews.view(main,prepared.reviewSessionId());assertEquals(TEXT,representativeView.evidence().getFirst().get("quote"));
        var adminView=reviews.view(admin,prepared.reviewSessionId());assertEquals(false,adminView.evidence().getFirst().get("originalAvailable"));assertFalse(adminView.evidence().getFirst().containsKey("quote"));assertFalse(adminView.evidence().getFirst().containsKey("revisionId"));
    }
    @Test void kp02a05_invalidSupportingQuoteLeavesNoPartialContent(){generator.unsupported=true;assertThrows(IntegrationFailure.class,()->generate(null,"Vydanie potvrdenia"));assertTrue(knowledge.managed(main,institution,null).isEmpty());}
    @Test void kp01r07_emptyGenerationReportsLimitation(){generator.empty=true;assertThrows(IntegrationFailure.class,()->generate(null,"Vydanie potvrdenia"));assertTrue(knowledge.managed(main,institution,null).isEmpty());}
    @Test void kp01a05_outsiderAndUserCannotGenerateOrReview(){
        expect(403,()->knowledge.generate(outsider,institution,request(null,"Vydanie potvrdenia")));expect(403,()->knowledge.generate(user,institution,request(null,"Vydanie potvrdenia")));
        var prepared=generate(null,"Vydanie potvrdenia");expect(403,()->reviews.view(outsider,prepared.reviewSessionId()));expect(403,()->reviews.view(user,prepared.reviewSessionId()));
    }
    @Test void kp04_sourceRemovedWhileModelRunsCannotPublishPreparation(){generator.after=()->sources.remove(main,material.sourceId(),material.sourceVersion());expect(409,()->generate(null,"Vydanie potvrdenia"));assertTrue(knowledge.managed(main,institution,null).isEmpty());}
    @Test void kp01_currentAuthorityIsRecheckedAfterModelReturns(){generator.after=()->institutions.assign(main,institution,email(),new InstitutionService.Assignment(List.of(new InstitutionService.SelectedBranch(branch,institutions.branch(institution,branch).version())),null,null));
        expect(403,()->knowledge.generate(local,institution,request(branch,"Vydanie potvrdenia")));assertTrue(knowledge.managed(main,institution,branch).isEmpty());
    }
    @Test void kp04a01_monthEndExpiryRetainsVisibilityAndOriginalVerificationDate(){
        var prepared=accepted();assertEquals(LocalDate.of(2027,2,28),knowledge.published(prepared.itemId()).dueOn());clock.time.set(Instant.parse("2027-02-28T00:00:00Z"));
        var expired=knowledge.published(prepared.itemId());assertFalse(expired.currentlyVerified());assertEquals(LocalDate.of(2027,1,31),expired.lastVerifiedOn());assertEquals(1,knowledge.publishedList(institution,null).size());
        main=login(main.account().email());decide(main,reviews.open(main,prepared.revisionId(),"monthly"),"CONFIRMED");assertTrue(knowledge.published(prepared.itemId()).currentlyVerified());assertEquals(LocalDate.of(2027,2,28),knowledge.published(prepared.itemId()).lastVerifiedOn());
    }
    @Test void kp04a08_onlyAdminCanChangeVersionedPolicy(){
        expect(403,()->knowledge.setPolicy(main,institution,0L,2));var first=knowledge.setPolicy(admin,institution,0L,2);assertEquals(1,first.version());expect(409,()->knowledge.setPolicy(admin,institution,0L,3));
        var prepared=accepted();assertEquals(LocalDate.of(2027,3,31),knowledge.published(prepared.itemId()).dueOn());
    }
    @Test void kp02a04_onlyApprovedLocalPolicyOverridesGeneralForItsBranch(){
        var general=accepted();var localDraft=generate(branch,"Vydanie potvrdenia");assertEquals(general.itemId(),knowledge.publishedList(institution,branch).getFirst().id());
        decide(local,reviews.view(local,localDraft.reviewSessionId()),"CONFIRMED");assertEquals(List.of(localDraft.itemId()),knowledge.publishedList(institution,branch).stream().map(KnowledgeService.Published::id).toList());assertEquals(general.itemId(),knowledge.publishedList(institution,null).getFirst().id());
    }
    @Test void fr01a01_ratingsStaySeparateAndUserMayReplaceTheirChoice(){
        var prepared=accepted();feedback.rate(user,"INSTITUTION",institution,1);feedback.rate(user,"PROCEDURE",prepared.itemId(),-1);
        assertEquals(1,feedback.summary(user,"INSTITUTION",institution).recommend());assertEquals(1,feedback.summary(user,"PROCEDURE",prepared.itemId()).doNotRecommend());
        feedback.rate(user,"PROCEDURE",prepared.itemId(),1);assertEquals(0,feedback.summary(user,"PROCEDURE",prepared.itemId()).doNotRecommend());assertEquals(1,feedback.summary(user,"PROCEDURE",prepared.itemId()).recommend());
    }
    @Test void fr01a02_writtenReviewIsExplicitImmutableAndRetainsExactRevision(){
        var prepared=accepted();feedback.rate(user,"PROCEDURE",prepared.itemId(),1);assertTrue(feedback.reviews(prepared.itemId()).isEmpty());UUID key=UUID.randomUUID();
        var written=feedback.submitReview(user,prepared.itemId(),prepared.revisionId(),key,"Návštevu som vybavil.");assertEquals(written.id(),feedback.submitReview(user,prepared.itemId(),prepared.revisionId(),key,"Návštevu som vybavil.").id());
        expect(409,()->feedback.submitReview(user,prepared.itemId(),prepared.revisionId(),key,"Prepísaná skúsenosť"));
        var replacement=knowledge.generate(main,institution,new KnowledgeService.Request(null,"Vydanie potvrdenia",prepared.itemId(),knowledge.published(prepared.itemId()).version(),"Spresni postup")).getFirst();decide(main,reviews.view(main,replacement.reviewSessionId()),"CONFIRMED");
        var old=feedback.reviews(prepared.itemId()).getFirst();assertTrue(old.earlierRevision());assertEquals(prepared.revisionId(),old.revisionId());assertEquals("Návštevu som vybavil.",old.body());
        expect(409,()->feedback.submitReview(other,prepared.itemId(),prepared.revisionId(),UUID.randomUUID(),"Stará verzia"));
    }
    @Test void fr02a01_voteRepeatIsIdempotentAndChangingDirectionReplacesIt(){
        var prepared=accepted();var written=feedback.submitReview(user,prepared.itemId(),prepared.revisionId(),UUID.randomUUID(),"Skúsenosť.");
        assertEquals(1,feedback.vote(other,written.id(),1).authorKarma());assertEquals(1,feedback.vote(other,written.id(),1).score());assertEquals(-1,feedback.vote(other,written.id(),-1).score());assertEquals(-1,feedback.vote(other,written.id(),-1).authorKarma());
        assertEquals("ACCEPTED",knowledge.published(prepared.itemId()).reviewState());
    }
    @Test void fr01a03_and_fr02_guestOrNonUserAndInvalidDirectionAreRejected(){
        var prepared=accepted();expect(401,()->feedback.rate(null,"INSTITUTION",institution,1));expect(403,()->feedback.rate(admin,"INSTITUTION",institution,1));expect(403,()->feedback.rate(main,"INSTITUTION",institution,1));
        for(Integer invalid:Arrays.asList(null,0,2,-2))expect(400,()->feedback.rate(user,"INSTITUTION",institution,invalid));expect(404,()->feedback.rate(user,"INSTITUTION",UUID.randomUUID(),1));
        var written=feedback.submitReview(user,prepared.itemId(),prepared.revisionId(),UUID.randomUUID(),"Skúsenosť");expect(400,()->feedback.vote(other,written.id(),0));
    }
    @Test void fr02a02_reportContainsExactContentAndIsVisibleOnlyInCurrentScope(){
        var prepared=generate(branch,"Vydanie potvrdenia");decide(local,reviews.view(local,prepared.reviewSessionId()),"CONFIRMED");
        var report=feedback.report(user,"KNOWLEDGE",prepared.itemId(),prepared.revisionId(),"Otváracie hodiny sa zmenili.");assertEquals(prepared.revisionId(),report.revisionId());
        assertEquals(report.id(),feedback.reports(local,institution,branch).getFirst().id());assertEquals(report.id(),feedback.reports(admin,institution,branch).getFirst().id());expect(403,()->feedback.reports(outsider,institution,branch));
        institutions.assign(main,institution,email(),new InstitutionService.Assignment(List.of(new InstitutionService.SelectedBranch(branch,institutions.branch(institution,branch).version())),null,null));expect(403,()->feedback.reports(local,institution,branch));
        assertEquals("ACCEPTED",knowledge.published(prepared.itemId()).reviewState());expect(400,()->feedback.report(user,"CONVERSATION",UUID.randomUUID(),null,"Súkromný obsah"));
    }
    @Test void protectedEndpointsRemainUnavailableToAnonymousRequests()throws Exception{
        var prepared=accepted();try(var client=HttpClient.newHttpClient()){
            for(String path:List.of("/api/knowledge/"+prepared.itemId(),"/api/institutions/"+institution+"/knowledge","/api/knowledge-reviews/"+prepared.reviewSessionId(),"/api/institutions/"+institution+"/reports")){
                var response=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).GET().build(),HttpResponse.BodyHandlers.ofString());assertEquals(401,response.statusCode(),path);assertFalse(response.body().contains(TEXT));
            }
        }
    }
    @Test void fr04_httpRejectsCoercedOrOutOfRangeBinaryValues()throws Exception{
        var cookies=new java.net.CookieManager(null,java.net.CookiePolicy.ACCEPT_ALL);var json=tools.jackson.databind.json.JsonMapper.builder().build();
        try(var client=HttpClient.newBuilder().cookieHandler(cookies).build()){
            var initial=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/session")).GET().build(),HttpResponse.BodyHandlers.ofString());
            String csrf=json.readTree(initial.body()).get("csrfToken").asString();
            var signed=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/login")).header("X-XSRF-TOKEN",csrf).header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of("email",user.account().email(),"password",PASSWORD)))).build(),HttpResponse.BodyHandlers.ofString());assertEquals(200,signed.statusCode());
            var session=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/session")).GET().build(),HttpResponse.BodyHandlers.ofString());csrf=json.readTree(session.body()).get("csrfToken").asString();
            for(String value:List.of("0","1.0","1.1","\"1\"","2147483648","true","null","{}")){
                csrf=json.readTree(client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/session")).GET().build(),HttpResponse.BodyHandlers.ofString()).body()).get("csrfToken").asString();
                var response=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/feedback/INSTITUTION/"+institution+"/rating")).header("X-XSRF-TOKEN",csrf).header("Content-Type","application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString("{\"direction\":"+value+"}")).build(),HttpResponse.BodyHandlers.ofString());assertEquals(400,response.statusCode(),value);
            }
            csrf=json.readTree(client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/session")).GET().build(),HttpResponse.BodyHandlers.ofString()).body()).get("csrfToken").asString();
            var valid=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/feedback/INSTITUTION/"+institution+"/rating")).header("X-XSRF-TOKEN",csrf).header("Content-Type","application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString("{\"direction\":1}")).build(),HttpResponse.BodyHandlers.ofString());assertEquals(200,valid.statusCode());assertEquals(1,feedback.summary(user,"INSTITUTION",institution).recommend());
        }
    }
    @Test void ir02_concurrentDecisionsUseOneOwnerOrderAndCannotBothApply()throws Exception{
        var prepared=generate(null,"Vydanie potvrdenia");var first=reviews.view(main,prepared.reviewSessionId());var second=reviews.open(main,prepared.revisionId(),"parallel");
        try(var workers=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var gate=new java.util.concurrent.CountDownLatch(1);
            var calls=List.of(workers.submit(()->{gate.await();try{decide(main,first,"CONFIRMED");return 200;}catch(ResponseStatusException error){return error.getStatusCode().value();}}),
                    workers.submit(()->{gate.await();try{decide(main,second,"REJECTED");return 200;}catch(ResponseStatusException error){return error.getStatusCode().value();}}));gate.countDown();
            var codes=new ArrayList<Integer>();for(var call:calls)codes.add(call.get(10,java.util.concurrent.TimeUnit.SECONDS));codes.sort(Integer::compareTo);assertEquals(List.of(200,409),codes);
        }
    }
    @Test void fr01_concurrentDuplicateSubmissionPublishesOneReview()throws Exception{
        var prepared=accepted();var key=UUID.randomUUID();try(var workers=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var first=workers.submit(()->feedback.submitReview(user,prepared.itemId(),prepared.revisionId(),key,"Moja skúsenosť"));
            var second=workers.submit(()->feedback.submitReview(user,prepared.itemId(),prepared.revisionId(),key,"Moja skúsenosť"));
            assertEquals(first.get(10,java.util.concurrent.TimeUnit.SECONDS).id(),second.get(10,java.util.concurrent.TimeUnit.SECONDS).id());assertEquals(1,feedback.reviews(prepared.itemId()).size());
        }
    }
    @Test void kpIr_httpPreparationConfirmationAndLaterRejectionChangeActualDelivery()throws Exception{
        var json=tools.jackson.databind.json.JsonMapper.builder().build();var cookies=new java.net.CookieManager(null,java.net.CookiePolicy.ACCEPT_ALL);
        try(var client=HttpClient.newBuilder().cookieHandler(cookies).build()){
            assertEquals(200,http(client,"POST","/api/auth/login",Map.of("email",main.account().email(),"password",PASSWORD)).statusCode());
            var generated=http(client,"POST","/api/institutions/"+institution+"/knowledge/generate",Map.of("procedureName","Vydanie potvrdenia"));assertEquals(200,generated.statusCode());
            var draft=json.readTree(generated.body()).get(0);String item=draft.get("itemId").asString(),revision=draft.get("revisionId").asString(),session=draft.get("reviewSessionId").asString();
            assertEquals(404,http(client,"GET","/api/knowledge/"+item,null).statusCode());
            var view=json.readTree(http(client,"GET","/api/knowledge-reviews/"+session,null).body());assertEquals(1,view.get("steps").size());assertEquals(1,view.get("checklist").size());
            assertEquals(400,http(client,"POST","/api/knowledge-reviews/"+session+"/decision",Map.of("revisionId",revision,"sessionVersion",view.get("sessionVersion").asLong(),"observedDecisionOrder",view.get("latestDecisionOrder").asLong())).statusCode());
            var confirmed=http(client,"POST","/api/knowledge-reviews/"+session+"/decision",Map.of("revisionId",revision,"sessionVersion",view.get("sessionVersion").asLong(),"observedDecisionOrder",view.get("latestDecisionOrder").asLong(),"outcome","CONFIRMED"));assertEquals(200,confirmed.statusCode());
            var delivered=http(client,"GET","/api/knowledge/"+item,null);assertEquals(200,delivered.statusCode());assertEquals("no-store",delivered.headers().firstValue("Cache-Control").orElseThrow());assertEquals(revision,json.readTree(delivered.body()).get("revisionId").asString());
            var next=json.readTree(http(client,"POST","/api/knowledge-revisions/"+revision+"/reviews",Map.of("requestKey","http-recheck")).body());
            var rejected=http(client,"POST","/api/knowledge-reviews/"+next.get("sessionId").asString()+"/decision",Map.of("revisionId",revision,"sessionVersion",next.get("sessionVersion").asLong(),"observedDecisionOrder",next.get("latestDecisionOrder").asLong(),"outcome","REJECTED"));assertEquals(200,rejected.statusCode());
            assertEquals(404,http(client,"GET","/api/knowledge/"+item,null).statusCode());
        }
    }
    @Test void kp01_admittedUnderstandingRemainsAvailableAsScopedContext(){
        var pending=sources.stage(main,institution,null,"Doplnený výklad","policy.txt",TEXT.getBytes(StandardCharsets.UTF_8),true,false);
        var initial=uploads.prepare(main,pending.sourceId(),pending.revisionId(),null);var v=initial.review();
        var corrected=uploads.prepare(main,pending.sourceId(),pending.revisionId(),new UploadPreparationService.Clarification(v.sessionId(),v.sessionVersion(),v.interpretationId(),"Ide o prijímaciu kanceláriu."));
        var current=corrected.review();uploadReviews.confirm(main,current.sessionId(),new UploadReviewService.Confirmation(current.interpretationId(),current.sessionVersion(),current.latestDecisionOrder()));
        var context=sources.ordinaryMaterials(main,institution,null).stream().filter(m->m.sourceId().equals(pending.sourceId())).findFirst().orElseThrow();
        assertTrue(context.admittedUnderstanding().contains("Ide o prijímaciu kanceláriu."));assertEquals(TEXT,context.text());
        expect(403,()->sources.ordinaryMaterials(outsider,institution,null));
    }
    @Test void kp04_simultaneousPolicyUpdatesRejectStaleExpectedVersion()throws Exception{
        try(var workers=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var first=workers.submit(()->{try{knowledge.setPolicy(admin,institution,0L,2);return 200;}catch(ResponseStatusException error){return error.getStatusCode().value();}});
            var second=workers.submit(()->{try{knowledge.setPolicy(admin,institution,0L,3);return 200;}catch(ResponseStatusException error){return error.getStatusCode().value();}});
            var codes=new ArrayList<>(List.of(first.get(10,java.util.concurrent.TimeUnit.SECONDS),second.get(10,java.util.concurrent.TimeUnit.SECONDS)));codes.sort(Integer::compareTo);assertEquals(List.of(200,409),codes);assertEquals(1,knowledge.policy(institution).version());
        }
    }
    private HttpResponse<String> http(HttpClient client,String method,String path,Object payload)throws Exception{
        var json=tools.jackson.databind.json.JsonMapper.builder().build();var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).timeout(Duration.ofSeconds(10));
        if(!"GET".equals(method)){
            var session=client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/session")).GET().build(),HttpResponse.BodyHandlers.ofString());
            request.header("X-XSRF-TOKEN",json.readTree(session.body()).get("csrfToken").asString());
        }
        if(payload!=null)request.header("Content-Type","application/json");request.method(method,payload==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload)));
        return client.send(request.build(),HttpResponse.BodyHandlers.ofString());
    }
    @Test void ir02_correctingPendingContentRetargetsItsExactSessionAndRejectsOldWindow(){
        var initial=generate(null,"Vydanie potvrdenia");var old=reviews.view(main,initial.reviewSessionId());
        var corrected=knowledge.generate(main,institution,new KnowledgeService.Request(null,"Vydanie potvrdenia",initial.itemId(),initial.itemVersion(),"Spresni prijímanie.",old.sessionId(),old.sessionVersion())).getFirst();
        assertEquals(initial.reviewSessionId(),corrected.reviewSessionId());assertNotEquals(initial.revisionId(),corrected.revisionId());
        expect(409,()->decide(main,old,"CONFIRMED"));var current=reviews.view(main,corrected.reviewSessionId());assertEquals(corrected.revisionId(),current.content().revisionId());assertEquals(old.sessionVersion()+1,current.sessionVersion());
        assertEquals(old.content().body(),knowledge.target(initial.revisionId(),false).body());assertNull(knowledge.target(initial.revisionId(),false).decisionId());
        decide(main,current,"CONFIRMED");assertEquals(corrected.revisionId(),knowledge.published(initial.itemId()).revisionId());
    }
    @Test void ir02_pendingCorrectionRequiresCurrentSessionAndCreatesNoPartialRevision(){
        var initial=generate(null,"Vydanie potvrdenia");expect(409,()->knowledge.generate(main,institution,new KnowledgeService.Request(null,"Vydanie potvrdenia",initial.itemId(),initial.itemVersion(),"Oprava")));
        assertEquals(1,knowledge.managed(main,institution,null).size());var view=reviews.view(main,initial.reviewSessionId());
        expect(409,()->knowledge.generate(main,institution,new KnowledgeService.Request(null,"Vydanie potvrdenia",initial.itemId(),initial.itemVersion(),"Oprava",view.sessionId(),view.sessionVersion()+1)));
        assertEquals(1,knowledge.managed(main,institution,null).size());assertNull(reviews.view(main,initial.reviewSessionId()).decision());
    }
    @Test void kp01a07_unchangedGraphKeepsIdentityAndActualApprovalEvenWithUnusedAdditionalSource(){
        var original=accepted();var before=knowledge.published(original.itemId());
        var extra=sources.stage(main,institution,null,"Záložný podklad","other.txt",TEXT.getBytes(StandardCharsets.UTF_8),false,false);var upload=uploads.prepare(main,extra.sourceId(),extra.revisionId(),null).review();
        uploadReviews.confirm(main,upload.sessionId(),new UploadReviewService.Confirmation(upload.interpretationId(),upload.sessionVersion(),upload.latestDecisionOrder()));
        var again=generate(null,"Vydanie potvrdenia");assertEquals(original.itemId(),again.itemId());assertEquals(original.revisionId(),again.revisionId());
        var after=knowledge.published(original.itemId());assertEquals(before.reviewVersion(),after.reviewVersion());assertEquals(before.lastVerifiedOn(),after.lastVerifiedOn());assertEquals(before.verifiedBy(),after.verifiedBy());assertEquals(1,knowledge.publishedList(institution,null).size());
    }
    private KnowledgeService.Prepared accepted(){var prepared=generate(null,"Vydanie potvrdenia");decide(main,reviews.view(main,prepared.reviewSessionId()),"CONFIRMED");return prepared;}
    private KnowledgeService.Prepared generate(UUID branch,String name){return knowledge.generate(main,institution,request(branch,name)).getFirst();}
    private KnowledgeService.Request request(UUID branch,String name){return new KnowledgeService.Request(branch,name,null,null,null);}
    private KnowledgeReviewService.View decide(SessionIdentity actor,KnowledgeReviewService.View view,String outcome){return reviews.decide(actor,view.sessionId(),new KnowledgeReviewService.DecisionInput(view.content().revisionId(),view.sessionVersion(),view.latestDecisionOrder(),outcome));}
    private SourceService.Upload admit(UUID branch,boolean internal){var staged=sources.stage(main,institution,branch,"Pravidlá","policy.txt",TEXT.getBytes(StandardCharsets.UTF_8),internal,false);var prepared=uploads.prepare(main,staged.sourceId(),staged.revisionId(),null);var v=prepared.review();return uploadReviews.confirm(main,v.sessionId(),new UploadReviewService.Confirmation(v.interpretationId(),v.sessionVersion(),v.latestDecisionOrder())).upload();}
    private SessionIdentity account(Account.Role role){String email=email();identities.bootstrap(email,PASSWORD,role);return login(email);}
    private SessionIdentity login(String email){return identities.resolve(identities.signIn(email,PASSWORD,null).credential()).orElseThrow();}
    private static String email(){return UUID.randomUUID()+"@example.test";}
    private static void expect(int code,Runnable action){assertEquals(code,assertThrows(ResponseStatusException.class,action::run).getStatusCode().value());}
    @TestConfiguration static class Fakes {
        @Bean @Primary TestClock clock(){return new TestClock();}
        @Bean @Primary DocumentExtractor extractor(){return (bytes,file)->new DocumentExtractor.Extraction(new String(bytes,StandardCharsets.UTF_8),"text/plain",null);}
        @Bean @Primary UploadInterpreter interpreter(){return (text,previous,clarification)->clarification==null?text:text+" Potvrdené spresnenie: "+clarification;}
        @Bean @Primary FakeGenerator generator(){return new FakeGenerator();}
    }
    static class TestClock extends Clock {final AtomicReference<Instant> time=new AtomicReference<>(Instant.parse("2027-01-31T12:00:00Z"));public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return this;}public Instant instant(){return time.get();}}
    static class FakeGenerator implements KnowledgeGenerator {
        Runnable after;boolean unsupported,empty;
        public List<Draft> generate(String name,List<SourceService.Material> material,String correction){if(after!=null)after.run();if(empty)return List.of();var evidence=List.of(new Support(0,unsupported?"Vymyslená citácia":TEXT));
            return List.of(new Draft(name==null?"INFORMATION":"PROCEDURE",name==null?"Informácie":name,new Passage(correction==null?"Prijímanie žiadostí v pondelok.":"Spresnené prijímanie žiadostí v pondelok.",evidence),name==null?List.of():List.of(new Passage("Príďte v pondelok od 8:00 do 12:00.",evidence)),name==null?List.of():List.of(new Passage("Vyplnená žiadosť",evidence))));
        }
    }
}
