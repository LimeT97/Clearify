package tuke.sk.clearify.backend.sources;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.institutions.InstitutionService;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

/** SRC-02: captured discovery is a source, never an invented organization or approval. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class SourceDiscoveryService {
    private final SourceStore store;private final IdentityAccess identities;private final InstitutionService institutions;
    private final WebRetriever web;private final TransactionTemplate tx;
    public record Search(UUID branchId,String query){}
    public record Result(UUID attemptId,String outcome,List<SourceService.Upload> captures,String limitation){}
    public SourceDiscoveryService(SourceStore store,IdentityAccess identities,InstitutionService institutions,WebRetriever web,TransactionTemplate tx){
        this.store=store;this.identities=identities;this.institutions=institutions;this.web=web;this.tx=tx;
    }
    public Result discover(SessionIdentity identity,UUID parent,Search input){
        if(input.query()==null || input.query().isBlank() || input.query().length()>2000)throw failure(HttpStatus.BAD_REQUEST,"INVALID_SEARCH_QUERY");
        UUID attempt=tx.execute(status->{var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,parent,input.branchId());return store.searchAttempt();});
        var retrieved=web.search(input.query());
        return tx.execute(status->{
            try{var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,parent,input.branchId());}
            catch(ResponseStatusException denied){store.attemptResult(attempt,"STALE",null,"SOURCE_AUTHORITY_CHANGED");return new Result(attempt,"STALE",List.of(),"SOURCE_AUTHORITY_CHANGED");}
            if(retrieved.outcome()!=WebRetriever.Outcome.CAPTURED || retrieved.pages().isEmpty()){
                store.attemptResult(attempt,retrieved.outcome().name(),null,retrieved.limitation());return new Result(attempt,retrieved.outcome().name(),List.of(),retrieved.limitation());
            }
            var captures=new ArrayList<SourceService.Upload>();var seen=new HashSet<String>();
            for(var page:retrieved.pages()){
                if(!seen.add(page.url()))continue;
                String url=SourceUrls.validate(page.url());
                if(page.text()==null || page.text().isBlank() || page.text().length()>DocumentFormats.MAX_TEXT)throw failure(HttpStatus.BAD_GATEWAY,"INVALID_DISCOVERY_CONTENT");
                var source=store.add(page.title(),"DISCOVERED_URL",parent,input.branchId(),url,"PUBLIC","ACTIVE");
                var revision=store.addRevision(source,page.text().getBytes(StandardCharsets.UTF_8),"text/plain",url,page.publishedOn(),"NOT_APPLICABLE");
                store.processing(revision.id(),new DocumentExtractor.Extraction(page.text(),"text/plain",null));store.change(source,revision.id(),"MATERIAL_CHANGED");
                UUID materialAttempt=captures.isEmpty()?attempt:store.attempt(source);
                if(captures.isEmpty())store.attachSearchAttempt(attempt,source);
                store.attemptResult(materialAttempt,"CAPTURED",revision.id(),null);
                captures.add(new SourceService.Upload(source.id(),revision.id(),source.version(),"CAPTURED_NOT_REVIEWED"));
            }
            return new Result(attempt,"CAPTURED",List.copyOf(captures),null);
        });
    }
}
