package tuke.sk.clearify.backend.sources;

import java.nio.charset.StandardCharsets;
import java.sql.Types;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.institutions.InstitutionService;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;
import static tuke.sk.clearify.backend.sources.SourceStore.*;

@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class SourceService {
    public record Upload(UUID sourceId,UUID revisionId,long sourceVersion,String state){}
    public record RevisionView(UUID id,long number,String admission,UUID interpretationId,UUID decisionId,LocalDate publishedOn,Instant completedAt){}
    public record ManagedSource(Source source,List<RevisionView> revisions){}
    public record Refresh(UUID attemptId,UUID revisionId,long sourceVersion,String outcome,String limitation){}
    public record Original(byte[] bytes,String mediaType){@Override public String toString(){return "Original[private bytes withheld]";}}
    private record Pending(Source source,UUID attempt){}
    final SourceStore store;final TransactionTemplate tx;final IdentityAccess identities;final InstitutionService institutions;
    private final WebRetriever web;
    private final tuke.sk.clearify.backend.knowledge.InterpretationLookup interpretations;
    private final tuke.sk.clearify.backend.review.ReviewDecisionLookup decisions;
    public SourceService(SourceStore store,TransactionTemplate tx,IdentityAccess identities,InstitutionService institutions,WebRetriever web,
            tuke.sk.clearify.backend.knowledge.InterpretationLookup interpretations,
            tuke.sk.clearify.backend.review.ReviewDecisionLookup decisions){
        this.store=store;this.tx=tx;this.identities=identities;this.institutions=institutions;this.web=web;this.interpretations=interpretations;this.decisions=decisions;
    }
    public Upload stage(SessionIdentity identity,UUID parent,UUID branch,String name,String filename,byte[] original,boolean internal,boolean custom){
        String media=DocumentFormats.mediaType(filename,custom);validateBytes(original);name=requiredName(name);
        final String display=name;byte[] bytes=original.clone();
        return tx.execute(status->{
            var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,parent,branch);
            var source=store.add(display,"SUPPLIED_FILE",parent,branch,null,internal?"INTERNAL":"PUBLIC","PENDING_UPLOAD");
            var revision=store.addRevision(source,bytes,media,null,null,"STAGED");store.change(source,revision.id(),"UPLOAD_REVIEW_REQUIRED");
            return new Upload(source.id(),revision.id(),source.version(),"REVIEW_PREPARATION_REQUIRED");
        });
    }
    public Upload replace(SessionIdentity identity,UUID id,Long version,String filename,byte[] original,boolean custom){
        String media=DocumentFormats.mediaType(filename,custom);validateBytes(original);byte[] bytes=original.clone();
        return tx.execute(status->{
            var source=authorize(identity,id,true,false);SourceStore.version(source.version(),version);active(source);
            if(!"SUPPLIED_FILE".equals(source.kind()))throw failure(HttpStatus.CONFLICT,"FILE_SOURCE_REQUIRED");
            source=store.mutate(source,source.visibility(),source.availability());
            var revision=store.addRevision(source,bytes,media,null,null,"STAGED");store.change(source,revision.id(),"UPLOAD_REVIEW_REQUIRED");
            return new Upload(id,revision.id(),source.version(),"REVIEW_PREPARATION_REQUIRED");
        });
    }
    public ManagedSource managed(SessionIdentity identity,UUID id){return tx.execute(status->{var source=authorize(identity,id,false,false);
        var visible=source;
        if("INTERNAL".equals(source.visibility()) && identities.requireCurrent(identity).role()!=Account.Role.REPRESENTATIVE)
            visible=new Source(source.id(),source.name(),source.kind(),source.institution(),source.branch(),null,source.visibility(),source.availability(),source.version());
        return new ManagedSource(visible,store.revisions(id).stream().map(r->new RevisionView(r.id(),r.number(),r.admission(),r.interpretation(),r.decision(),r.publishedOn(),r.completedAt())).toList());});}
    public List<ManagedSource> managedList(SessionIdentity identity,UUID parent,UUID branch){return tx.execute(status->{
        var actor=identities.requireCurrent(identity);institutions.requireContentReader(actor,parent,branch,false);
        return store.institutional(parent,branch).stream().map(s->managed(identity,s.id())).toList();
    });}
    public Source addLink(SessionIdentity identity,UUID parent,UUID branch,String name,String url){
        String valid=SourceUrls.validate(url),display=requiredName(name);
        return tx.execute(status->{var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,parent,branch);
            return store.add(display,"SUPPLIED_URL",parent,branch,valid,"UNCLASSIFIED","ACTIVE");});
    }
    public Refresh refresh(SessionIdentity identity,UUID id,Long version){
        var pending=tx.execute(status->{var source=authorize(identity,id,true,false);SourceStore.version(source.version(),version);active(source);
            if("SUPPLIED_FILE".equals(source.kind()))throw failure(HttpStatus.CONFLICT,"REPLACEMENT_UPLOAD_REQUIRED");return new Pending(source,store.attempt(source));});
        var result=web.scrape(pending.source().url());
        return finishCapture(identity,pending.source(),pending.attempt(),result,false);
    }
    Refresh finishCapture(SessionIdentity identity,Source starting,UUID attempt,WebRetriever.Retrieval result,boolean internal){
        return tx.execute(status->{
            Source source;
            try{source=authorize(identity,starting.id(),true,false);}
            catch(org.springframework.web.server.ResponseStatusException denied){store.attemptResult(attempt,"STALE",null,"SOURCE_AUTHORITY_CHANGED");return new Refresh(attempt,null,starting.version(),"STALE","SOURCE_AUTHORITY_CHANGED");}
            if(!"ACTIVE".equals(source.availability()) || source.version()!=starting.version()){
                store.attemptResult(attempt,"STALE",null,"SOURCE_CHANGED_DURING_RETRIEVAL");return new Refresh(attempt,null,source.version(),"STALE","SOURCE_CHANGED_DURING_RETRIEVAL");}
            if(result.outcome()==WebRetriever.Outcome.AUTH_REQUIRED){
                if(!"INTERNAL".equals(source.visibility())){source=store.mutate(source,"INTERNAL",source.availability());store.change(source,null,"VISIBILITY_CHANGED");}
                store.attemptVersion(attempt,source.version());
                store.attemptResult(attempt,"AUTH_REQUIRED",null,result.limitation());return new Refresh(attempt,null,source.version(),"AUTH_REQUIRED",result.limitation());
            }
            if(result.outcome()!=WebRetriever.Outcome.CAPTURED || result.pages().isEmpty()){
                String outcome=result.outcome().name();store.attemptResult(attempt,outcome,null,result.limitation());return new Refresh(attempt,null,source.version(),outcome,result.limitation());}
            if(!internal && "INTERNAL".equals(source.visibility())){store.attemptResult(attempt,"AUTH_REQUIRED",null,"MANUAL_CAPTURE_REQUIRED");return new Refresh(attempt,null,source.version(),"AUTH_REQUIRED","MANUAL_CAPTURE_REQUIRED");}
            var page=result.pages().getFirst();byte[] bytes=page.text().getBytes(StandardCharsets.UTF_8);
            var old=store.unchanged(source,bytes,page.url(),page.publishedOn(),"text/plain");
            Revision revision;
            if(old.isPresent())revision=old.get();
            else{
                revision=store.addRevision(source,bytes,"text/plain",page.url(),page.publishedOn(),"NOT_APPLICABLE");
                source=store.mutate(source,internal?"INTERNAL":"PUBLIC",source.availability());store.change(source,revision.id(),"MATERIAL_CHANGED");
                store.processing(revision.id(),new DocumentExtractor.Extraction(page.text(),"text/plain",null));
            }
            if("UNCLASSIFIED".equals(starting.visibility()) && "PUBLIC".equals(source.visibility()))store.change(source,null,"VISIBILITY_CHANGED");
            store.attemptResult(attempt,"CAPTURED",revision.id(),null);return new Refresh(attempt,revision.id(),source.version(),old.isPresent()?"UNCHANGED":"CAPTURED",null);
        });
    }
    public long remove(SessionIdentity identity,UUID id,Long version){return tx.execute(status->{
        var source=authorize(identity,id,true,false);SourceStore.version(source.version(),version);
        if("REMOVED".equals(source.availability()))throw failure(HttpStatus.CONFLICT,"SOURCE_ALREADY_REMOVED");
        source=store.mutate(source,source.visibility(),"REMOVED");store.change(source,null,"REMOVED");return source.version();
    });}
    public Map<String,Object> attribution(UUID id,UUID revision){return tx.execute(status->{
        var source=store.source(id,true);var material=store.revision(id,revision,false);ordinary(material);
        if("UNCLASSIFIED".equals(source.visibility()))throw failure(HttpStatus.FORBIDDEN,"SOURCE_NOT_PUBLICLY_CLASSIFIED");
        if("INTERNAL".equals(source.visibility()))return Map.of("name",source.name(),"label","internal file");
        var view=new LinkedHashMap<String,Object>();view.put("name",source.name());view.put("url",material.url());view.put("publishedOn",material.publishedOn());return view;
    });}
    /** Protected reviewer projection; ADMIN never receives precise INTERNAL evidence. */
    public Map<String,Object> reviewCitation(SessionIdentity identity,UUID id,UUID revision,String locator){return tx.execute(status->{
        var source=authorize(identity,id,false,false);var material=store.revision(id,revision,false);ordinary(material);
        var actor=identities.requireCurrent(identity);var view=new LinkedHashMap<String,Object>();view.put("attribution",attribution(id,revision));view.put("availability",source.availability());
        boolean precise=!"INTERNAL".equals(source.visibility()) || actor.role()==Account.Role.REPRESENTATIVE;
        view.put("originalAvailable",precise);
        if(precise){view.put("sourceId",id);view.put("revisionId",revision);view.put("quote",locator);}
        return view;
    });}
    /** Anonymous delivery is a separate explicit PUBLIC-only boundary. */
    public Original publicOriginal(UUID id,UUID revision){return tx.execute(status->{
        var source=store.source(id,true);
        if(!"PUBLIC".equals(source.visibility()))throw failure(HttpStatus.FORBIDDEN,"PUBLIC_ORIGINAL_UNAVAILABLE");
        var material=store.revision(id,revision,false);ordinary(material);
        return new Original(material.material(),material.mediaType());
    });}
    public Original original(SessionIdentity identity,UUID id,UUID revision){return tx.execute(status->{
        var snapshot=store.source(id,false);
        Source source="INTERNAL".equals(snapshot.visibility())?authorize(identity,id,false,true):store.source(id,true);
        var material=store.revision(id,revision,false);ordinary(material);
        if("UNCLASSIFIED".equals(source.visibility()) || "INTERNAL".equals(source.visibility()) && !"INTERNAL".equals(snapshot.visibility()))
            throw failure(HttpStatus.FORBIDDEN,"SOURCE_ACCESS_DENIED");
        return new Original(material.material(),material.mediaType());
    });}
    /** Owner/assignment locks precede source locks for every protected source operation. */
    public Source authorize(SessionIdentity identity,UUID id,boolean write,boolean representativeOnly){
        var snapshot=store.source(id,false);var actor=identities.requireCurrent(identity);
        if(snapshot.institution()==null)throw failure(HttpStatus.CONFLICT,"INSTITUTION_SCOPE_REQUIRED");
        if(write)institutions.requireContentManager(actor,snapshot.institution(),snapshot.branch());
        else institutions.requireContentReader(actor,snapshot.institution(),snapshot.branch(),representativeOnly);
        if(representativeOnly && actor.role()!=Account.Role.REPRESENTATIVE)throw failure(HttpStatus.FORBIDDEN,"REPRESENTATIVE_REQUIRED");
        return store.source(id,true);
    }
    /** Only this protected preparation path may consume unadmitted bytes. */
    public record Preparation(Source source,Revision revision,String extracted){}
    public Preparation preparation(SessionIdentity identity,UUID id,UUID revision){return tx.execute(status->{
        var source=authorize(identity,id,true,false);var material=store.revision(id,revision,true);
        if(!"SUPPLIED_FILE".equals(source.kind()) || "REMOVED".equals(source.availability()))throw failure(HttpStatus.CONFLICT,"UPLOAD_PREPARATION_UNAVAILABLE");
        if(material.admissionVersion()==null || material.admissionVersion()!=source.version() || "ACCEPTED".equals(material.admission()))throw failure(HttpStatus.CONFLICT,"UPLOAD_PREPARATION_STALE");
        return new Preparation(source,material,store.extracted(revision).orElse(null));
    });}
    public UUID preparationChange(SessionIdentity identity,UUID source,UUID revision){return tx.execute(status->{preparation(identity,source,revision);return store.reviewChange(source,revision);});}
    public void acknowledgePreparationReceipt(SessionIdentity identity,UUID source,UUID revision){tx.executeWithoutResult(status->{preparation(identity,source,revision);store.acknowledgeChange(store.reviewChange(source,revision));});}
    public void processed(SessionIdentity identity,Preparation prepared,DocumentExtractor.Extraction result){tx.executeWithoutResult(status->{
        var current=preparation(identity,prepared.source().id(),prepared.revision().id());
        SourceStore.version(current.source().version(),prepared.source().version());store.processing(prepared.revision().id(),result);
    });}
    public void registerInterpretation(SessionIdentity identity,UUID id,UUID revision,long version,UUID prior,UUID target){tx.executeWithoutResult(status->{
        var prepared=preparation(identity,id,revision);SourceStore.version(prepared.source().version(),version);
        if(!Objects.equals(prepared.revision().interpretation(),prior)){
            if(Objects.equals(prepared.revision().interpretation(),target))return;
            throw failure(HttpStatus.CONFLICT,"CURRENT_INTERPRETATION_CHANGED");
        }
        if(decisions.uploadReviewFinalized(revision))throw failure(HttpStatus.CONFLICT,"REVIEW_ALREADY_FINALIZED");
        var interpretation=interpretations.interpretation(target);
        if(!interpretation.sourceId().equals(id)||!interpretation.revisionId().equals(revision)||interpretation.sourceVersion()!=version)
            throw failure(HttpStatus.CONFLICT,"INTERPRETATION_TARGET_MISMATCH");
        store.registerInterpretation(revision,target);
    });}
    public Upload admit(SessionIdentity identity,UUID decisionId){return tx.execute(status->{
        var decision=decisions.decision(decisionId);var interpretation=interpretations.interpretation(decision.targetId());
        var source=authorize(identity,interpretation.sourceId(),true,false);var revision=store.revision(source.id(),interpretation.revisionId(),true);
        if(!decision.kind().equals("UPLOAD_INTERPRETATION") || !decision.outcome().equals("CONFIRMED")
                || !decision.subjectId().equals(revision.id()) || !decision.institutionId().equals(source.institution()) || !Objects.equals(decision.branchId(),source.branch())
                || !decision.reviewerId().equals(identities.requireCurrent(identity).id()))throw failure(HttpStatus.CONFLICT,"ADMISSION_DECISION_MISMATCH");
        if("ACCEPTED".equals(revision.admission()) && decisionId.equals(revision.decision()))return new Upload(source.id(),revision.id(),source.version(),"ACCEPTED");
        if("REMOVED".equals(source.availability()) || !"AWAITING_REVIEW".equals(revision.admission())
                || !decision.targetId().equals(revision.interpretation()) || revision.admissionVersion()!=source.version())throw failure(HttpStatus.CONFLICT,"ADMISSION_TARGET_STALE");
        store.accept(revision.id(),decisionId);
        source=store.mutate(source,source.visibility(),"ACTIVE");store.change(source,revision.id(),"MATERIAL_CHANGED");
        return new Upload(source.id(),revision.id(),source.version(),"ACCEPTED");
    });}
    public record Material(UUID sourceId,UUID revisionId,long sourceVersion,String name,String text,String visibility,String kind,String mediaType,String admittedUnderstanding) {
        @Override public String toString(){return "Material[protected source content]";}
    }
    public List<Material> ordinaryMaterials(SessionIdentity identity,UUID institution,UUID branch){return tx.execute(status->{
        var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,institution,branch);
        var result=new ArrayList<Material>();
        for(var candidate:store.institutional(institution,branch)){
            var source=store.source(candidate.id(),true);
            if(!"ACTIVE".equals(source.availability()) || "UNCLASSIFIED".equals(source.visibility()))continue;
            for(var revision:store.revisions(source.id())){
                if(!List.of("ACCEPTED","NOT_APPLICABLE").contains(revision.admission()))continue;
                var text=store.extracted(revision.id());if(text.isEmpty())continue;
                result.add(new Material(source.id(),revision.id(),source.version(),source.name(),text.get(),source.visibility(),source.kind(),revision.mediaType(),"ACCEPTED".equals(revision.admission())?interpretations.interpretation(revision.interpretation()).text():null));break;
            }
        }
        return List.copyOf(result);
    });}
    public void recheckMaterial(SessionIdentity identity,UUID institution,UUID branch,Material expected){tx.executeWithoutResult(status->{
        var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,institution,branch);
        var source=store.source(expected.sourceId(),true);var revision=store.revision(source.id(),expected.revisionId(),false);
        if(!institution.equals(source.institution()) || source.branch()!=null && !source.branch().equals(branch)
                || !"ACTIVE".equals(source.availability()) || source.version()!=expected.sourceVersion())throw failure(HttpStatus.CONFLICT,"SOURCE_CHANGED_DURING_PREPARATION");
        ordinary(revision);
        if(!Objects.equals(store.extracted(revision.id()).orElse(null),expected.text()))throw failure(HttpStatus.CONFLICT,"SOURCE_PROCESSING_CHANGED");
    });}
    public void ordinary(Revision revision){if(!List.of("ACCEPTED","NOT_APPLICABLE").contains(revision.admission()))throw failure(HttpStatus.FORBIDDEN,"UPLOAD_REVIEW_PENDING");}
    private static String requiredName(String value){if(value==null || value.isBlank() || value.length()>250)throw failure(HttpStatus.BAD_REQUEST,"INVALID_SOURCE_NAME");return value.strip();}
    private static void validateBytes(byte[] bytes){if(bytes==null || bytes.length==0 || bytes.length>DocumentFormats.MAX_BYTES)throw failure(HttpStatus.BAD_REQUEST,"INVALID_DOCUMENT_SIZE");}
}
