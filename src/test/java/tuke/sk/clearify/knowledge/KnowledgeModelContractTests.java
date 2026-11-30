package tuke.sk.clearify.knowledge;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;
import tuke.sk.clearify.backend.knowledge.*;
import tuke.sk.clearify.backend.sources.SourceService.Material;
import tuke.sk.clearify.backend.integration.IntegrationFailure;
import tuke.sk.clearify.chat.*;
import static org.junit.jupiter.api.Assertions.*;

/** KP-R07/R11/R12 adapter contract; no live provider or application data. */
class KnowledgeModelContractTests {
    final AiSettings settings=new AiSettings("https://example.test/v1","isolated-dummy-key","isolated-model",2,700);
    final Material material=new Material(UUID.randomUUID(),UUID.randomUUID(),1,"Podklad","Podania prijímame osobne.","INTERNAL","SUPPLIED_FILE","text/plain","Potvrdený výklad zástupcu.");
    @Test void structuredSourceBackedDraftKeepsEvidenceAndAdmittedUnderstanding(){
        AtomicReference<List<Map<String,String>>> request=new AtomicReference<>();
        String result="{\"items\":[{\"kind\":\"INFORMATION\",\"title\":\"Podanie\",\"body\":{\"text\":\"Podajte žiadosť osobne.\",\"evidence\":[{\"source\":0,\"quote\":\"Podania prijímame osobne.\"}]},\"steps\":[],\"checklist\":[]}]}";
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            var generator=new ModelKnowledgeGenerator((messages,output)->{request.set(messages);output.text(result);return new ModelGateway.Timing(1,2);},settings,workers,new Semaphore(4));
            var drafts=generator.generate(null,List.of(material),null);assertEquals("Podajte žiadosť osobne.",drafts.getFirst().body().text());assertEquals("Podania prijímame osobne.",drafts.getFirst().body().evidence().getFirst().quote());
            assertTrue(request.get().getLast().get("content").contains("Potvrdený výklad zástupcu."));assertFalse(request.get().toString().contains("isolated-dummy-key"));
        }
    }
    @Test void malformedOrTruncatedProviderOutputCannotBecomeContent(){
        for(String invalid:List.of("Niečo odporúčam.","{\"items\":[", "{\"items\":[{\"kind\":\"INFORMATION\"}]}")){
            try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
                var generator=new ModelKnowledgeGenerator((messages,output)->{output.text(invalid);return new ModelGateway.Timing(1,2);},settings,workers,new Semaphore(4));
                assertThrows(IntegrationFailure.class,()->generator.generate(null,List.of(material),null));
            }
        }
    }
    @Test void providerFailureAndCapacityExhaustionRemainExplicitLimitations(){
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            var unavailable=new ModelKnowledgeGenerator((messages,output)->{throw new ModelGateway.Failure("UPSTREAM_UNAVAILABLE","isolated provider failure");},settings,workers,new Semaphore(4));
            assertThrows(IntegrationFailure.class,()->unavailable.generate(null,List.of(material),null));
            AtomicInteger calls=new AtomicInteger();var full=new ModelKnowledgeGenerator((messages,output)->{calls.incrementAndGet();return new ModelGateway.Timing(0,0);},settings,workers,new Semaphore(0));
            assertThrows(IntegrationFailure.class,()->full.generate(null,List.of(material),null));assertEquals(0,calls.get());
        }
    }
    @Test void oversizedContextIsNotSilentlyTruncated(){
        var large=new Material(UUID.randomUUID(),UUID.randomUUID(),1,"Podklad","x".repeat(60001),"PUBLIC","SUPPLIED_URL","text/plain",null);AtomicInteger calls=new AtomicInteger();
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            var generator=new ModelKnowledgeGenerator((messages,output)->{calls.incrementAndGet();return new ModelGateway.Timing(0,0);},settings,workers,new Semaphore(4));
            assertThrows(IntegrationFailure.class,()->generator.generate(null,List.of(large),null));assertEquals(0,calls.get());
        }
    }
}
