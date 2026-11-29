package tuke.sk.clearify.sources;

import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.institutions.InstitutionService;
import tuke.sk.clearify.backend.integration.IntegrationFailure;
import tuke.sk.clearify.backend.knowledge.*;
import tuke.sk.clearify.backend.review.*;
import tuke.sk.clearify.backend.sources.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLEARIFY_DATABASE_TEST_URL",matches="jdbc:postgresql://.+/clearify_test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "clearify.database.enabled=true","clearify.database.url=${CLEARIFY_DATABASE_TEST_URL}",
    "clearify.database.username=${CLEARIFY_DATABASE_TEST_USER:clearify_test}","clearify.database.password=${CLEARIFY_DATABASE_TEST_PASSWORD}",
    "clearify.bootstrap.admin-email=","clearify.bootstrap.admin-password=","clearify.bootstrap.user-email=","clearify.bootstrap.user-password="
})
class SourceWorkflowPostgresTests {
    @Autowired SourceService sources;@Autowired UploadPreparationService prepare;@Autowired UploadReviewService reviews;
    @Autowired IdentityAccess identities;@Autowired InstitutionService institutions;@Autowired InterpretationLookup interpretations;
    @Autowired ManualCaptureService manual;@Autowired FakeExtractor extractor;@Autowired FakeInterpreter interpreter;@Autowired FakeWeb web;@Autowired TestClock clock;
    @LocalServerPort int port;
    private SessionIdentity admin,main,local,user,outsider;private UUID institution,branch;
    private final String password="local-test-password";
    private static final String URL="https://93.184.216.34/policy";

    @BeforeEach void setup(){
        clock.time.set(Instant.parse("2026-12-01T10:00:00Z"));extractor.reset();interpreter.failure=null;web.reset();
        admin=account(Account.Role.ADMIN);user=account(Account.Role.USER);outsider=account(Account.Role.REPRESENTATIVE);
        String email=email();institution=institutions.create(admin,email(),new InstitutionService.Onboard("Testovaná inštitúcia","Košice",email,password)).institutionId();main=login(email);
        branch=institutions.createBranch(main,institution,new InstitutionService.BranchDetails("Košice",null,null)).id();
        local=account(Account.Role.REPRESENTATIVE);
        institutions.assign(main,institution,email(),new InstitutionService.Assignment(List.of(new InstitutionService.SelectedBranch(branch,0L)),local.account().email(),null));
    }
    @Test void src01a08_stagedOrInterpretedFileIsNotOrdinaryMaterial(){
        var upload=stage(main,null,false);expect(403,()->sources.publicOriginal(upload.sourceId(),upload.revisionId()));
        var prepared=prepare.prepare(main,upload.sourceId(),upload.revisionId(),null);
        assertEquals("AWAITING_REVIEW",prepared.upload().state());assertNull(prepared.review().decision());
        expect(403,()->sources.publicOriginal(upload.sourceId(),upload.revisionId()));
        expect(403,()->sources.attribution(upload.sourceId(),upload.revisionId()));
        assertArrayEquals(bytes("Pravidlá inštitúcie."),reviews.previewOriginal(main,prepared.review().sessionId()).bytes());
    }
    @Test void src01a01_matchingGrillMeConfirmationCompletesOnlyThatFileUpload(){
        var prepared=prepared(main,null,false);var confirmed=confirm(main,prepared.review());
        assertEquals("ACCEPTED",confirmed.upload().state());assertEquals(main.account().id(),confirmed.decision().reviewerId());
        assertEquals(clock.instant(),confirmed.decision().decidedAt());
        assertArrayEquals(bytes("Pravidlá inštitúcie."),sources.publicOriginal(confirmed.upload().sourceId(),confirmed.upload().revisionId()).bytes());
        var revision=sources.managed(main,confirmed.upload().sourceId()).revisions().getFirst();
        assertNull(revision.publishedOn());assertEquals(confirmed.decision().id(),revision.decisionId());
    }
    @Test void ir01a05_repeatedConfirmationRetainsDecisionIdentityDateAndCompletion(){
        var prepared=prepared(main,null,false);var first=confirm(main,prepared.review());clock.time.set(clock.instant().plusSeconds(60));
        var retry=confirm(main,prepared.review());assertEquals(first.decision().id(),retry.decision().id());
        assertEquals(first.decision().decidedAt(),retry.decision().decidedAt());assertEquals(first.upload().sourceVersion(),retry.upload().sourceVersion());
    }
    @Test void src01a10_correctedInterpretationHasNewIdentityAndOldAcceptanceCannotReleaseIt(){
        var original=prepared(main,null,false);var old=original.review();
        var corrected=prepare.prepare(main,old.sourceId(),old.revisionId(),new UploadPreparationService.Clarification(old.sessionId(),old.sessionVersion(),old.interpretationId(),"Platí iba pre túto pobočku."));
        assertNotEquals(old.interpretationId(),corrected.review().interpretationId());
        assertEquals(old.interpretation(),interpretations.interpretation(old.interpretationId()).text());
        expect(409,()->confirm(main,old));expect(403,()->sources.publicOriginal(old.sourceId(),old.revisionId()));
        assertEquals(corrected.review().interpretationId(),confirm(main,corrected.review()).decision().targetId());
    }
    @Test void src04a08_pendingReplacementPreservesEarlierAcceptedRevision(){
        var first=confirm(main,prepared(main,null,false).review());
        var replacement=sources.replace(main,first.upload().sourceId(),first.upload().sourceVersion(),"replacement.txt",bytes("Nové pravidlá."),false);
        assertArrayEquals(bytes("Pravidlá inštitúcie."),sources.publicOriginal(first.upload().sourceId(),first.upload().revisionId()).bytes());
        expect(403,()->sources.publicOriginal(replacement.sourceId(),replacement.revisionId()));
        var ready=prepare.prepare(main,replacement.sourceId(),replacement.revisionId(),null);confirm(main,ready.review());
        assertArrayEquals(bytes("Nové pravidlá."),sources.publicOriginal(replacement.sourceId(),replacement.revisionId()).bytes());
        assertArrayEquals(bytes("Pravidlá inštitúcie."),sources.publicOriginal(first.upload().sourceId(),first.upload().revisionId()).bytes());
    }
    @Test void src03a05_publicInternalAttributionContainsOnlyNameAndInternalLabel(){
        var admitted=confirm(main,prepared(main,null,true).review());var upload=admitted.upload();
        assertEquals(Map.of("name","Pravidlá","label","internal file"),sources.attribution(upload.sourceId(),upload.revisionId()));
        expect(403,()->sources.publicOriginal(upload.sourceId(),upload.revisionId()));
        expect(401,()->sources.original(null,upload.sourceId(),upload.revisionId()));
        expect(403,()->sources.original(user,upload.sourceId(),upload.revisionId()));
        expect(403,()->sources.original(outsider,upload.sourceId(),upload.revisionId()));
        expect(403,()->sources.original(admin,upload.sourceId(),upload.revisionId()));
        assertArrayEquals(bytes("Pravidlá inštitúcie."),sources.original(local,upload.sourceId(),upload.revisionId()).bytes());
    }
    @Test void src01a04_localRepresentativeCannotManageInheritedInstitutionSource(){
        var admitted=confirm(main,prepared(main,null,false).review());
        expect(403,()->sources.remove(local,admitted.upload().sourceId(),admitted.upload().sourceVersion()));
        expect(403,()->stage(local,null,false));
        assertDoesNotThrow(()->sources.managed(local,admitted.upload().sourceId()));
    }
    @Test void src01a03_unrelatedRepresentativeCannotReviewOrReadPrivatePreparation(){
        var pending=prepared(local,branch,true);
        expect(403,()->reviews.view(outsider,pending.review().sessionId()));
        expect(403,()->confirm(outsider,pending.review()));
        expect(403,()->reviews.previewOriginal(outsider,pending.review().sessionId()));
    }
    @Test void ir01a04_assignmentLossBeforeConfirmationPreventsAdmission(){
        var pending=prepared(local,branch,false);removeLocal();
        expect(403,()->confirm(local,pending.review()));
        expect(403,()->sources.publicOriginal(pending.upload().sourceId(),pending.upload().revisionId()));
    }
    @Test void src04a09_removalBeforeConfirmationCannotReactivateSource(){
        var pending=prepared(main,null,false);sources.remove(main,pending.upload().sourceId(),0L);
        expect(409,()->confirm(main,pending.review()));
        assertEquals("REMOVED",sources.managed(main,pending.upload().sourceId()).source().availability());
        expect(403,()->sources.publicOriginal(pending.upload().sourceId(),pending.upload().revisionId()));
    }
    @Test void src03a07_unreadableExtractionIsAnExplicitLimitationWithoutCompletedUpload(){
        extractor.limitation="NO_TEXT_LAYER_OR_UNREADABLE_DOCUMENT";var file=stage(main,null,false);
        var result=prepare.prepare(main,file.sourceId(),file.revisionId(),null);
        assertEquals(extractor.limitation,result.limitation());assertNull(result.review());
        assertNull(sources.managed(main,file.sourceId()).revisions().getFirst().completedAt());
        expect(403,()->sources.publicOriginal(file.sourceId(),file.revisionId()));
    }
    @Test void kp01a03_unavailableModelLeavesFilePendingAndRetryReusesRealExtraction(){
        interpreter.failure="AI_NOT_CONFIGURED";var file=stage(main,null,false);
        assertEquals("AI_NOT_CONFIGURED",prepare.prepare(main,file.sourceId(),file.revisionId(),null).limitation());
        assertEquals(1,extractor.calls.get());interpreter.failure=null;
        assertNotNull(prepare.prepare(main,file.sourceId(),file.revisionId(),null).review());assertEquals(1,extractor.calls.get());
    }
    @Test void src01a03_authorityLossWhileParsingBlocksTheLateResult()throws Exception{
        var file=stage(local,branch,false);extractor.block=true;
        try(var worker=Executors.newVirtualThreadPerTaskExecutor()){
            var result=worker.submit(()->prepare.prepare(local,file.sourceId(),file.revisionId(),null));
            assertTrue(extractor.entered.await(3,TimeUnit.SECONDS));removeLocal();extractor.release.countDown();
            var failure=assertThrows(ExecutionException.class,()->result.get(3,TimeUnit.SECONDS));
            assertInstanceOf(ResponseStatusException.class,failure.getCause());
            expect(403,()->sources.publicOriginal(file.sourceId(),file.revisionId()));
        }
    }
    @Test void src04a04_failedRefreshPreservesEarlierMaterialAndUnknownPublicationDate(){
        var link=sources.addLink(main,institution,null,"Web",URL);var first=sources.refresh(main,link.id(),0L);
        assertEquals("CAPTURED",first.outcome());assertNull(sources.managed(main,link.id()).revisions().getFirst().publishedOn());
        web.outcome=WebRetriever.Outcome.FAILED;var failed=sources.refresh(main,link.id(),first.sourceVersion());
        assertEquals("FAILED",failed.outcome());assertEquals(first.sourceVersion(),failed.sourceVersion());
        assertArrayEquals(bytes("Zachytené pravidlá."),sources.publicOriginal(link.id(),first.revisionId()).bytes());
    }
    @Test void src04a02_unchangedRefreshDoesNotCreateRevisionOrReview(){
        var link=sources.addLink(main,institution,null,"Web",URL);var first=sources.refresh(main,link.id(),0L);var second=sources.refresh(main,link.id(),first.sourceVersion());
        assertEquals("UNCHANGED",second.outcome());assertEquals(first.revisionId(),second.revisionId());assertEquals(first.sourceVersion(),second.sourceVersion());
        assertNull(sources.managed(main,link.id()).revisions().getFirst().decisionId());
    }
    @Test void src04a05_removedSourceRejectsLateCapture()throws Exception{
        var link=sources.addLink(main,institution,null,"Web",URL);web.block=true;
        try(var worker=Executors.newVirtualThreadPerTaskExecutor()){
            var result=worker.submit(()->sources.refresh(main,link.id(),0L));assertTrue(web.entered.await(3,TimeUnit.SECONDS));
            sources.remove(main,link.id(),0L);web.release.countDown();assertEquals("STALE",result.get(3,TimeUnit.SECONDS).outcome());
            assertTrue(sources.managed(main,link.id()).revisions().isEmpty());assertEquals("REMOVED",sources.managed(main,link.id()).source().availability());
        }
    }
    @Test void src02a03_manualBrowserIsPrivateToTheRepresentativeAndCurrentSession(){
        web.outcome=WebRetriever.Outcome.AUTH_REQUIRED;var link=sources.addLink(main,institution,null,"Interný web",URL);
        var required=sources.refresh(main,link.id(),0L);assertEquals("AUTH_REQUIRED",required.outcome());
        var handoff=manual.begin(main,link.id(),required.sourceVersion());
        expect(403,()->manual.capture(outsider,handoff.handle()));
        web.outcome=WebRetriever.Outcome.CAPTURED;var captured=manual.capture(main,handoff.handle());assertEquals("CAPTURED",captured.outcome());
        assertEquals(Map.of("name","Interný web","label","internal file"),sources.attribution(link.id(),captured.revisionId()));
        expect(403,()->sources.publicOriginal(link.id(),captured.revisionId()));assertEquals(1,web.closed.get());
    }
    @Test void publicHttpOriginalBoundaryNeverDeliversUnacceptedOrInternalMaterial()throws Exception{
        var pending=prepared(main,null,false);
        try(var client=HttpClient.newHttpClient()){
            assertEquals(403,get(client,publicPath(pending.upload())).statusCode());
            var accepted=confirm(main,pending.review());assertEquals(200,get(client,publicPath(accepted.upload())).statusCode());
            var internal=confirm(main,prepared(main,null,true).review());
            var denied=get(client,publicPath(internal.upload()));assertEquals(403,denied.statusCode());assertFalse(denied.body().contains("Pravidlá inštitúcie."));
            assertEquals(401,get(client,"/api/sources/"+internal.upload().sourceId()+"/revisions/"+internal.upload().revisionId()+"/original").statusCode());
        }
    }

    private String publicPath(SourceService.Upload file){return "/api/public-sources/"+file.sourceId()+"/revisions/"+file.revisionId()+"/original";}
    private HttpResponse<String> get(HttpClient client,String path)throws Exception{return client.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).GET().build(),HttpResponse.BodyHandlers.ofString());}
    private SourceService.Upload stage(SessionIdentity actor,UUID branch,boolean internal){return sources.stage(actor,institution,branch,"Pravidlá","policy.txt",bytes("Pravidlá inštitúcie."),internal,false);}
    private UploadPreparationService.Prepared prepared(SessionIdentity actor,UUID branch,boolean internal){var staged=stage(actor,branch,internal);return prepare.prepare(actor,staged.sourceId(),staged.revisionId(),null);}
    private UploadReviewService.Confirmed confirm(SessionIdentity actor,UploadReviewService.View view){return reviews.confirm(actor,view.sessionId(),new UploadReviewService.Confirmation(view.interpretationId(),view.sessionVersion(),view.latestDecisionOrder()));}
    private void removeLocal(){var current=institutions.branch(institution,branch);institutions.assign(main,institution,email(),new InstitutionService.Assignment(List.of(new InstitutionService.SelectedBranch(branch,current.version())),null,null));}
    private SessionIdentity account(Account.Role role){String email=email();identities.bootstrap(email,password,role);return login(email);}
    private SessionIdentity login(String email){return identities.resolve(identities.signIn(email,password,null).credential()).orElseThrow();}
    private String email(){return UUID.randomUUID()+"@example.test";}
    private static byte[] bytes(String text){return text.getBytes(StandardCharsets.UTF_8);}
    private void expect(int code,Runnable action){assertEquals(code,assertThrows(ResponseStatusException.class,action::run).getStatusCode().value());}

    @TestConfiguration static class Fakes {
        @Bean @Primary FakeExtractor extractor(){return new FakeExtractor();}
        @Bean @Primary FakeInterpreter interpreter(){return new FakeInterpreter();}
        @Bean @Primary TestClock clock(){return new TestClock();}
        @Bean @Primary FakeWeb web(TestClock clock){return new FakeWeb(clock);}
    }
    static class TestClock extends Clock {
        final AtomicReference<Instant> time=new AtomicReference<>(Instant.parse("2026-12-01T10:00:00Z"));
        public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return this;}public Instant instant(){return time.get();}
    }
    static class FakeExtractor implements DocumentExtractor {
        String limitation;boolean block;AtomicInteger calls=new AtomicInteger();CountDownLatch entered,release;
        void reset(){limitation=null;block=false;calls.set(0);entered=new CountDownLatch(1);release=new CountDownLatch(1);}
        public Extraction extract(byte[] bytes,String file){calls.incrementAndGet();entered.countDown();if(block)try{if(!release.await(5,TimeUnit.SECONDS))throw new IllegalStateException();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}
            return limitation==null?new Extraction(new String(bytes,StandardCharsets.UTF_8),"text/plain",null):Extraction.limited(limitation);}
    }
    static class FakeInterpreter implements UploadInterpreter {String failure;public String interpret(String text,String previous,String clarification){if(failure!=null)throw new IntegrationFailure(failure);return clarification==null?"Interpretácia: "+text:"Opravená interpretácia: "+text+" "+clarification;}}
    static class FakeWeb implements WebRetriever {
        private final Clock clock;Outcome outcome;boolean block;AtomicInteger closed=new AtomicInteger();CountDownLatch entered,release;
        FakeWeb(Clock clock){this.clock=clock;}void reset(){outcome=Outcome.CAPTURED;block=false;closed.set(0);entered=new CountDownLatch(1);release=new CountDownLatch(1);}
        public Retrieval scrape(String url){entered.countDown();if(block)try{if(!release.await(5,TimeUnit.SECONDS))throw new IllegalStateException();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}return result();}
        private Retrieval result(){return outcome==Outcome.CAPTURED?new Retrieval(outcome,List.of(new Page(URL,"Web","Zachytené pravidlá.",null)),null):Retrieval.limited(outcome,"TEST_LIMITATION");}
        public Retrieval search(String query){return result();}
        public Browser openManualBrowser(String url){return new Browser(UUID.randomUUID().toString(),"https://hangar.firecrawl.dev/live#private",clock.instant().plusSeconds(300));}
        public Retrieval captureManualBrowser(Browser browser,String origin){return result();}public void closeManualBrowser(Browser browser){closed.incrementAndGet();}
    }
}
