package tuke.sk.clearify.sources;

import java.io.*;
import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import tuke.sk.clearify.chat.*;
import tuke.sk.clearify.backend.knowledge.ModelUploadInterpreter;
import tuke.sk.clearify.backend.integration.IntegrationFailure;
import static org.junit.jupiter.api.Assertions.*;

class ModelInterpretationContractTests {
    private final AiSettings settings=new AiSettings("http://127.0.0.1","test-only","model",2,700);
    @Test void preparationUsesUntrustedSourceContentAndDoesNotCreateAnApproval() {
        ModelGateway model=(messages,output)->{
            assertEquals("system",messages.getFirst().get("role"));
            assertEquals("user",messages.get(1).get("role"));assertTrue(messages.get(1).get("content").contains("Dokument"));
            output.text("Pripravená interpretácia na potvrdenie.");return new ModelGateway.Timing(1,1);
        };
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            var interpreter=new ModelUploadInterpreter(model,workers,2,settings,new Semaphore(4));
            assertEquals("Pripravená interpretácia na potvrdenie.",interpreter.interpret("Dokument",null,null));
        }
    }
    @Test void interpretationSharesTheExistingModelCapacityLimit(){
        ModelGateway model=(m,o)->{fail("No model request may start without capacity");return null;};
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            var error=assertThrows(IntegrationFailure.class,()->new ModelUploadInterpreter(model,workers,2,settings,new Semaphore(0)).interpret("Dokument",null,null));
            assertEquals("MODEL_CAPACITY_UNAVAILABLE",error.code());
        }
    }
    @Test void stalledInterpretationClosesItsUpstreamAndReleasesCapacity(){
        var closed=new AtomicBoolean();var capacity=new Semaphore(1);
        ModelGateway model=(messages,output)->{
            output.attach(new ByteArrayInputStream(new byte[0]){@Override public void close(){closed.set(true);}});
            Thread.sleep(10000);return new ModelGateway.Timing(0,0);
        };
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            assertTimeoutPreemptively(Duration.ofSeconds(4),()->assertThrows(IntegrationFailure.class,()->new ModelUploadInterpreter(model,workers,2,settings,capacity).interpret("Dokument",null,null)));
            assertTrue(closed.get());assertEquals(1,capacity.availablePermits());
        }
    }
}
