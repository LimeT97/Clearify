package tuke.sk.clearify.backend.sources;

import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tuke.sk.clearify.backend.identity.*;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

/** Short-lived, actor/session-bound browser handles. Login secrets never enter source storage. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class ManualCaptureService {
    private final SourceService sources;private final SourceStore store;private final IdentityAccess identities;
    private final WebRetriever web;private final TransactionTemplate tx;private final Clock clock;
    private final ConcurrentHashMap<UUID,Context> handles=new ConcurrentHashMap<>();
    private final Set<UUID> busy=ConcurrentHashMap.newKeySet();
    private record Context(UUID actor,UUID session,SourceStore.Source source,UUID attempt,WebRetriever.Browser browser,Instant expires){}
    private record Starting(SourceStore.Source source,UUID attempt){}
    public record Handoff(UUID handle,String interactiveUrl,Instant expiresAt){@Override public String toString(){return "Handoff[private URL withheld]";}}
    public ManualCaptureService(SourceService sources,SourceStore store,IdentityAccess identities,WebRetriever web,TransactionTemplate tx,Clock clock){
        this.sources=sources;this.store=store;this.identities=identities;this.web=web;this.tx=tx;this.clock=clock;
    }
    public Handoff begin(SessionIdentity identity,UUID sourceId,Long version){
        if(identity==null)throw failure(HttpStatus.UNAUTHORIZED,"SIGN_IN_REQUIRED");
        cleanup();
        if(handles.size()>=16 || handles.values().stream().filter(c->c.actor().equals(identity.account().id())).count()>=4)
            throw failure(HttpStatus.TOO_MANY_REQUESTS,"MANUAL_BROWSER_CAPACITY");
        var starting=tx.execute(status->{
            var actor=identities.requireCurrent(identity);if(actor.role()!=Account.Role.REPRESENTATIVE)throw failure(HttpStatus.FORBIDDEN,"REPRESENTATIVE_REQUIRED");
            var source=sources.authorize(identity,sourceId,true,true);SourceStore.version(source.version(),version);SourceStore.active(source);
            if(!"INTERNAL".equals(source.visibility()) || source.url()==null)throw failure(HttpStatus.CONFLICT,"INTERNAL_WEB_SOURCE_REQUIRED");
            var attempt=store.attempt(source);store.attemptResult(attempt,"AUTH_REQUIRED",null,"MANUAL_SIGN_IN_PENDING");return new Starting(source,attempt);
        });
        var browser=web.openManualBrowser(starting.source().url());
        try{
            tx.executeWithoutResult(status->{var source=sources.authorize(identity,sourceId,true,true);SourceStore.version(source.version(),starting.source().version());SourceStore.active(source);});
            UUID handle=UUID.randomUUID();Instant expires=browser.expiresAt().isBefore(clock.instant().plusSeconds(300))?browser.expiresAt():clock.instant().plusSeconds(300);
            handles.put(handle,new Context(identity.account().id(),identity.sessionId(),starting.source(),starting.attempt(),browser,expires));
            return new Handoff(handle,browser.interactiveUrl(),expires);
        }catch(RuntimeException error){close(browser);throw error;}
    }
    public SourceService.Refresh capture(SessionIdentity identity,UUID handle){
        Context context=owned(identity,handle);
        tx.executeWithoutResult(status->{var source=sources.authorize(identity,context.source().id(),true,true);SourceStore.active(source);SourceStore.version(source.version(),context.source().version());});
        if(!busy.add(handle))throw failure(HttpStatus.CONFLICT,"MANUAL_CAPTURE_IN_PROGRESS");
        try{
            var result=web.captureManualBrowser(context.browser(),SourceUrls.origin(context.source().url()));
            var refreshed=sources.finishCapture(identity,context.source(),context.attempt(),result,true);
            if(result.outcome()!=WebRetriever.Outcome.AUTH_REQUIRED || "STALE".equals(refreshed.outcome())){
                handles.remove(handle);close(context.browser());
            }
            return refreshed;
        }finally{busy.remove(handle);}
    }
    public void cancel(SessionIdentity identity,UUID handle){var context=owned(identity,handle);if(busy.contains(handle))throw failure(HttpStatus.CONFLICT,"MANUAL_CAPTURE_IN_PROGRESS");handles.remove(handle);close(context.browser());}
    private Context owned(SessionIdentity identity,UUID handle){
        var context=handles.get(handle);if(context==null)throw failure(HttpStatus.NOT_FOUND,"MANUAL_BROWSER_MISSING");
        if(identity==null || !context.actor().equals(identity.account().id()) || !context.session().equals(identity.sessionId()))throw failure(HttpStatus.FORBIDDEN,"MANUAL_BROWSER_OWNER_REQUIRED");
        tx.executeWithoutResult(status->sources.authorize(identity,context.source().id(),true,true));
        if(!context.expires().isAfter(clock.instant())){handles.remove(handle);close(context.browser());throw failure(HttpStatus.GONE,"MANUAL_BROWSER_EXPIRED");}
        return context;
    }
    private void cleanup(){for(var item:handles.entrySet())if(!item.getValue().expires().isAfter(clock.instant()) && !busy.contains(item.getKey()) && handles.remove(item.getKey(),item.getValue()))close(item.getValue().browser());}
    private void close(WebRetriever.Browser browser){try{web.closeManualBrowser(browser);}catch(RuntimeException unavailable){/* Remote TTL still bounds the isolated session; no credential-bearing diagnostics. */}}
}
