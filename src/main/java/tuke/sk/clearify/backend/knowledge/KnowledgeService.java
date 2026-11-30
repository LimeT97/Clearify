package tuke.sk.clearify.backend.knowledge;

import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.institutions.InstitutionService;
import tuke.sk.clearify.backend.sources.SourceService;
import tuke.sk.clearify.backend.sources.SourceService.Material;
import tuke.sk.clearify.backend.review.*;
import tuke.sk.clearify.backend.integration.IntegrationFailure;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;
import static tuke.sk.clearify.backend.knowledge.KnowledgeGenerator.*;

/** KP-01/02/04: immutable source-backed content; actual decisions remain owned by IR. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class KnowledgeService {
    private final JdbcClient jdbc;private final TransactionTemplate tx;private final IdentityAccess identities;
    private final InstitutionService institutions;private final SourceService sources;private final KnowledgeGenerator generator;private final ReviewStore reviews;private final Clock clock;
    public KnowledgeService(JdbcClient jdbc,TransactionTemplate tx,IdentityAccess identities,InstitutionService institutions,SourceService sources,KnowledgeGenerator generator,ReviewStore reviews,Clock clock){this.jdbc=jdbc;this.tx=tx;this.identities=identities;this.institutions=institutions;this.sources=sources;this.generator=generator;this.reviews=reviews;this.clock=clock;}
    public record Request(UUID branchId,String procedureName,UUID itemId,Long itemVersion,String correction,UUID reviewSessionId,Long reviewSessionVersion){
        public Request(UUID branchId,String procedureName,UUID itemId,Long itemVersion,String correction){this(branchId,procedureName,itemId,itemVersion,correction,null,null);}
    }
    public record Prepared(UUID itemId,UUID revisionId,long itemVersion,UUID reviewSessionId){}
    public record Target(UUID itemId,UUID revisionId,UUID institutionId,UUID branchId,String kind,String title,String body,String reviewState,long itemVersion,long number,long reviewVersion,Long ownerOrder,UUID decisionId,LocalDate verifiedOn,UUID verifiedBy){}
    public record Policy(UUID id,UUID institutionId,long version,int months){}
    public record Element(UUID id,int position,String text,List<Map<String,Object>> sources){}
    public record Published(UUID id,UUID revisionId,UUID institutionId,UUID branchId,String kind,String title,String body,long version,long reviewVersion,String reviewState,boolean currentlyVerified,LocalDate lastVerifiedOn,LocalDate dueOn,UUID verifiedBy,long policyVersion,List<Map<String,Object>> sources,List<Element> steps,List<Element> checklist){}
    private record Pending(Request request,List<Material> material,long version){}

    public List<Prepared> generate(SessionIdentity identity,UUID institution,Request input){
        if(input==null)throw failure(HttpStatus.BAD_REQUEST,"INVALID_PREPARATION_REQUEST");
        if(input.procedureName()!=null)text(input.procedureName(),250,"INVALID_PROCEDURE_NAME");
        if(input.correction()!=null)text(input.correction(),4000,"INVALID_CORRECTION");
        if(input.itemId()==null && input.correction()!=null)throw failure(HttpStatus.BAD_REQUEST,"CORRECTION_REQUIRES_REVISION");
        var pending=tx.execute(status->{
            authorize(identity,institution,input.branchId());long version=0;
            if(input.itemId()!=null){var existing=latest(input.itemId(),true);sameScope(existing,institution,input.branchId());version=existing.itemVersion();expected(version,input.itemVersion());
                if("PENDING".equals(existing.reviewState())){
                    if(input.reviewSessionId()==null || input.reviewSessionVersion()==null)throw failure(HttpStatus.CONFLICT,"REVIEW_CORRECTION_CONTEXT_REQUIRED");
                    var session=reviews.session(input.reviewSessionId(),false);
                    if(!session.target().equals(existing.revisionId()) || !session.subject().equals(existing.itemId()) || session.version()!=input.reviewSessionVersion() || reviews.sessionDecision(session.id()).isPresent())throw failure(HttpStatus.CONFLICT,"REVIEW_CORRECTION_TARGET_CHANGED");
                }
            }
            var material=sources.ordinaryMaterials(identity,institution,input.branchId());if(material.isEmpty())throw failure(HttpStatus.CONFLICT,"NO_ELIGIBLE_SOURCE_MATERIAL");
            return new Pending(input,material,version);
        });
        var drafts=generator.generate(input.procedureName(),pending.material(),input.correction());
        if(drafts==null || drafts.isEmpty())throw new IntegrationFailure("INSUFFICIENT_SOURCE_EVIDENCE");
        if(drafts.size()>6 || input.itemId()!=null && drafts.size()!=1)throw new IntegrationFailure("INVALID_KNOWLEDGE_OUTPUT");
        for(var draft:drafts)validate(draft,pending.material(),input.procedureName());
        return tx.execute(status->{
            var actor=authorize(identity,institution,input.branchId());
            for(var material:pending.material())sources.recheckMaterial(identity,institution,input.branchId(),material);
            if(input.itemId()!=null){var latest=latest(input.itemId(),true);sameScope(latest,institution,input.branchId());expected(latest.itemVersion(),pending.version());if(!latest.kind().equals(drafts.getFirst().kind()))throw failure(HttpStatus.CONFLICT,"KNOWLEDGE_KIND_CHANGED");}
            var result=new ArrayList<Prepared>();for(var draft:drafts)result.add(persist(actor,institution,input.branchId(),input.itemId(),draft,pending.material(),input));return List.copyOf(result);
        });
    }
    private Prepared persist(Account actor,UUID institution,UUID branch,UUID existing,Draft draft,List<Material> materials,Request request){
        String fingerprint=fingerprint(draft,materials);
        if(existing==null)existing=jdbc.sql("SELECT i.id FROM knowledge.knowledge_item i JOIN knowledge.knowledge_revision r ON r.knowledge_item_id=i.id WHERE i.institution_ref=:parent AND i.branch_ref IS NOT DISTINCT FROM :branch AND i.kind=:kind AND r.content_fingerprint=:fingerprint ORDER BY r.prepared_at,i.id LIMIT 1")
                .param("parent",institution).param("branch",branch,Types.OTHER).param("kind",draft.kind()).param("fingerprint",fingerprint).query(UUID.class).optional().orElse(null);
        var prior=existing==null?null:latest(existing,false);
        UUID item=existing==null?UUID.randomUUID():existing;
        if(existing==null)jdbc.sql("INSERT INTO knowledge.knowledge_item(id,kind,origin,institution_ref,branch_ref,created_by_account_ref,created_at) VALUES(:id,:kind,'REPRESENTATIVE',:parent,:branch,:actor,:now)")
                .param("id",item).param("kind",draft.kind()).param("parent",institution).param("branch",branch,Types.OTHER).param("actor",actor.id()).param("now",now()).update();
        // Same immutable graph retains its matching decision rather than copying approval to new text.
        var unchanged=jdbc.sql("SELECT id FROM knowledge.knowledge_revision WHERE knowledge_item_id=:item AND content_fingerprint=:fingerprint ORDER BY revision_number DESC LIMIT 1")
                .param("item",item).param("fingerprint",fingerprint).query(UUID.class).optional();
        if(unchanged.isPresent()){
            var target=target(unchanged.get(),false);var session=reviews.initialKnowledge(target.revisionId(),item,institution,branch);return new Prepared(item,target.revisionId(),target.itemVersion(),session.id());
        }
        UUID revision=UUID.randomUUID();long number=jdbc.sql("SELECT COALESCE(MAX(revision_number),0)+1 FROM knowledge.knowledge_revision WHERE knowledge_item_id=:item").param("item",item).query(Long.class).single();
        jdbc.sql("INSERT INTO knowledge.knowledge_revision(id,knowledge_item_id,revision_number,title,body,content_fingerprint,prepared_at,prepared_by_account_ref,review_state) VALUES(:id,:item,:number,:title,:body,:fingerprint,:now,:actor,'PENDING')")
                .param("id",revision).param("item",item).param("number",number).param("title",draft.title()).param("body",draft.body().text()).param("fingerprint",fingerprint).param("now",now()).param("actor",actor.id()).update();
        bind(revision,null,null,draft.body(),materials);
        int position=0;for(var step:draft.steps()){UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO knowledge.procedure_step VALUES(:id,:revision,:position,:text)").param("id",id).param("revision",revision).param("position",++position).param("text",step.text()).update();bind(revision,id,null,step,materials);}
        position=0;for(var entry:draft.checklist()){UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO knowledge.checklist_item VALUES(:id,:revision,:position,:text)").param("id",id).param("revision",revision).param("position",++position).param("text",entry.text()).update();bind(revision,null,id,entry,materials);}
        jdbc.sql("UPDATE knowledge.knowledge_item SET version=version+1 WHERE id=:id").param("id",item).update();
        event("OUTBOUND","InformationReview",revision+":review","REVIEW_REQUEST",item,revision,"PENDING");
        var session=prior!=null && "PENDING".equals(prior.reviewState())
                ?reviews.retargetKnowledge(request.reviewSessionId(),prior.revisionId(),revision,item,institution,branch,request.reviewSessionVersion())
                :reviews.openKnowledge(revision,item,institution,branch,"initial");
        jdbc.sql("UPDATE knowledge.integration_event SET state='SENT',updated_at=:now WHERE owner='InformationReview' AND operation_key=:key").param("now",now()).param("key",revision+":review").update();
        return new Prepared(item,revision,target(revision,false).itemVersion(),session.id());
    }
    private void bind(UUID revision,UUID step,UUID checklist,Passage passage,List<Material> materials){
        for(var support:new LinkedHashSet<>(passage.evidence())){
            var source=materials.get(support.source());UUID id=UUID.randomUUID();
            jdbc.sql("INSERT INTO knowledge.evidence_reference(id,kind,source_ref,source_revision_ref,protected_locator,recorded_at) VALUES(:id,'SOURCE',:source,:material,:quote,:now)")
                    .param("id",id).param("source",source.sourceId()).param("material",source.revisionId()).param("quote",support.quote()).param("now",now()).update();
            jdbc.sql("INSERT INTO knowledge.evidence_binding VALUES(:id,:evidence,:revision,:step,:checklist)")
                    .param("id",UUID.randomUUID()).param("evidence",id).param("revision",revision).param("step",step,Types.OTHER).param("checklist",checklist,Types.OTHER).update();
        }
    }
    public Account authorize(SessionIdentity identity,UUID institution,UUID branch){var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,institution,branch);return actor;}
    public Target target(UUID revision,boolean lock){return jdbc.sql("SELECT i.id AS item_id,i.institution_ref,i.branch_ref,i.kind,i.version,r.* FROM knowledge.knowledge_revision r JOIN knowledge.knowledge_item i ON i.id=r.knowledge_item_id WHERE r.id=:id"+(lock?" FOR UPDATE OF i,r":""))
            .param("id",revision).query((rs,n)->map(rs)).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"KNOWLEDGE_REVISION_MISSING"));}
    public Target latest(UUID item,boolean lock){UUID revision=jdbc.sql("SELECT id FROM knowledge.knowledge_revision WHERE knowledge_item_id=:id ORDER BY revision_number DESC LIMIT 1").param("id",item).query(UUID.class).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"KNOWLEDGE_ITEM_MISSING"));return target(revision,lock);}
    public List<Target> managed(SessionIdentity identity,UUID institution,UUID branch){return tx.execute(status->{authorize(identity,institution,branch);return jdbc.sql("SELECT r.id FROM knowledge.knowledge_revision r JOIN knowledge.knowledge_item i ON i.id=r.knowledge_item_id WHERE i.institution_ref=:parent AND i.branch_ref IS NOT DISTINCT FROM :branch ORDER BY i.created_at,r.revision_number")
            .param("parent",institution).param("branch",branch,Types.OTHER).query(UUID.class).list().stream().map(id->target(id,false)).toList();});}
    /** Application of owner decisions and their receipts is atomic inside the review transaction. */
    public void apply(ReviewDecisionLookup.Decision decision){
        var target=target(decision.targetId(),true);
        if(!"KNOWLEDGE_REVISION".equals(decision.kind()) || !target.itemId().equals(decision.subjectId()) || !Objects.equals(target.institutionId(),decision.institutionId()) || !Objects.equals(target.branchId(),decision.branchId()))throw failure(HttpStatus.CONFLICT,"KNOWLEDGE_DECISION_MISMATCH");
        if(Objects.equals(target.decisionId(),decision.id()))return;
        if(target.ownerOrder()!=null && target.ownerOrder()>=decision.order())throw failure(HttpStatus.CONFLICT,"STALE_KNOWLEDGE_DECISION");
        if((target.ownerOrder()==null?0:target.ownerOrder())!=decision.previousOrder())throw failure(HttpStatus.CONFLICT,"KNOWLEDGE_REVIEW_ORDER_GAP");
        boolean accepted="CONFIRMED".equals(decision.outcome());
        jdbc.sql("UPDATE knowledge.knowledge_revision SET review_state=:state,review_decision_ref=:decision,review_version=review_version+1,owner_review_order_ref=:order,last_verified_on=CASE WHEN :accepted THEN :date ELSE last_verified_on END,verified_by_account_ref=CASE WHEN :accepted THEN :actor ELSE verified_by_account_ref END WHERE id=:id")
                .param("state",accepted?"ACCEPTED":"REJECTED").param("decision",decision.id()).param("order",decision.order()).param("accepted",accepted).param("date",decision.decidedAt().atOffset(ZoneOffset.UTC).toLocalDate())
                .param("actor",decision.reviewerId()).param("id",target.revisionId()).update();
        if(accepted){
            // A late decision on older text never displaces a newer accepted revision.
            jdbc.sql("UPDATE knowledge.knowledge_item i SET current_revision_id=:revision,version=version+1 WHERE i.id=:item AND (i.current_revision_id IS NULL OR (SELECT revision_number FROM knowledge.knowledge_revision WHERE id=i.current_revision_id)<=:number)")
                    .param("revision",target.revisionId()).param("item",target.itemId()).param("number",target.number()).update();
        }else jdbc.sql("UPDATE knowledge.knowledge_item SET version=version+1 WHERE id=:id").param("id",target.itemId()).update();
        event("INBOUND","InformationReview",decision.id().toString(),"REVIEW_UPDATE",target.itemId(),target.revisionId(),"APPLIED");
        event("OUTBOUND","SituationGuidance",decision.id().toString(),"KNOWLEDGE_CHANGED",target.itemId(),target.revisionId(),"PENDING");
    }
    public void validateEvidence(UUID revision){for(var ref:references(revision,null,null,true))sources.attribution((UUID)ref.get("source_ref"),(UUID)ref.get("source_revision_ref"));}
    public List<Map<String,Object>> reviewEvidence(SessionIdentity identity,UUID revision){
        var target=target(revision,false);authorize(identity,target.institutionId(),target.branchId());
        return jdbc.sql("SELECT e.source_ref,e.source_revision_ref,e.protected_locator FROM knowledge.evidence_reference e JOIN knowledge.evidence_binding b ON b.evidence_reference_id=e.id WHERE b.knowledge_revision_id=:id ORDER BY e.id")
                .param("id",revision).query((rs,n)->sources.reviewCitation(identity,rs.getObject("source_ref",UUID.class),rs.getObject("source_revision_ref",UUID.class),rs.getString("protected_locator"))).list();
    }
    public List<Map<String,Object>> publicEvidence(UUID revision){return references(revision,null,null,true).stream().map(ref->sources.attribution((UUID)ref.get("source_ref"),(UUID)ref.get("source_revision_ref"))).distinct().toList();}
    public Published published(UUID item){return tx.execute(status->{
        var scope=latest(item,false);institutions.lockContentRead(scope.institutionId(),scope.branchId());
        var id=jdbc.sql("SELECT current_revision_id FROM knowledge.knowledge_item WHERE id=:id").param("id",item).query(UUID.class).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"KNOWLEDGE_UNAVAILABLE"));
        // Source locks precede item/revision locks, matching preparation/review lock order.
        var evidence=publicEvidence(id);
        var target=target(id,true);if(!"ACCEPTED".equals(target.reviewState()))throw failure(HttpStatus.NOT_FOUND,"KNOWLEDGE_UNAVAILABLE");
        UUID currentRevision=jdbc.sql("SELECT current_revision_id FROM knowledge.knowledge_item WHERE id=:id").param("id",item).query(UUID.class).single();
        if(!id.equals(currentRevision))throw failure(HttpStatus.CONFLICT,"KNOWLEDGE_CHANGED_DURING_READ");if(evidence.isEmpty())throw failure(HttpStatus.CONFLICT,"KNOWLEDGE_EVIDENCE_UNAVAILABLE");
        var policy=policy(target.institutionId());LocalDate due=target.verifiedOn()==null?null:target.verifiedOn().plusMonths(policy.months());
        boolean current=due!=null && LocalDate.ofInstant(clock.instant(),ZoneOffset.UTC).isBefore(due) && target.verifiedBy()!=null;
        return new Published(item,id,target.institutionId(),target.branchId(),target.kind(),target.title(),target.body(),target.itemVersion(),target.reviewVersion(),target.reviewState(),current,target.verifiedOn(),due,target.verifiedBy(),policy.version(),evidence,elements(id,false),elements(id,true));
    });}
    public List<Published> publishedList(UUID institution,UUID branch){return tx.execute(status->{institutions.lockContentRead(institution,branch);
        var result=new ArrayList<Published>();for(var id:jdbc.sql("SELECT i.id FROM knowledge.knowledge_item i JOIN knowledge.knowledge_revision r ON r.id=i.current_revision_id WHERE i.institution_ref=:parent AND (i.branch_ref IS NULL OR i.branch_ref=:branch) AND r.review_state='ACCEPTED' ORDER BY i.kind,r.title,i.id")
                .param("parent",institution).param("branch",branch,Types.OTHER).query(UUID.class).list()){
            try{result.add(published(id));}catch(org.springframework.web.server.ResponseStatusException unavailable){if(unavailable.getStatusCode().value()!=403 && unavailable.getStatusCode().value()!=404 && unavailable.getStatusCode().value()!=409)throw unavailable;}
        }
        // An accepted local version of the same kind/title overrides its institution-wide baseline only here.
        if(branch!=null){var local=result.stream().filter(p->branch.equals(p.branchId())).map(p->p.kind()+":"+p.title()).collect(java.util.stream.Collectors.toSet());result.removeIf(p->p.branchId()==null && local.contains(p.kind()+":"+p.title()));}
        return List.copyOf(result);
    });}
    public Policy policy(UUID institution){return jdbc.sql("SELECT * FROM knowledge.freshness_policy WHERE (institution_ref=:parent OR institution_ref IS NULL) AND effective_from<=:now ORDER BY institution_ref NULLS LAST,policy_version DESC LIMIT 1")
            .param("parent",institution,Types.OTHER).param("now",now()).query((rs,n)->new Policy(rs.getObject("id",UUID.class),rs.getObject("institution_ref",UUID.class),rs.getLong("policy_version"),rs.getInt("interval_months"))).optional().orElseThrow(()->failure(HttpStatus.SERVICE_UNAVAILABLE,"FRESHNESS_POLICY_UNAVAILABLE"));}
    public Policy setPolicy(SessionIdentity identity,UUID institution,Long version,int months){if(months<1)throw failure(HttpStatus.BAD_REQUEST,"INVALID_FRESHNESS_INTERVAL");return tx.execute(status->{
        var actor=identities.requireCurrent(identity);if(actor.role()!=Account.Role.ADMIN)throw failure(HttpStatus.FORBIDDEN,"ADMIN_REQUIRED");if(institution!=null)institutions.institution(institution);
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key,0))").param("key","freshness:"+institution).query(rs->{rs.next();return true;});
        long latest=jdbc.sql("SELECT COALESCE(MAX(policy_version),0) FROM knowledge.freshness_policy WHERE institution_ref IS NOT DISTINCT FROM :parent").param("parent",institution,Types.OTHER).query(Long.class).single();expected(latest,version);
        UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO knowledge.freshness_policy VALUES(:id,:parent,:version,:months,:now,:actor)")
                .param("id",id).param("parent",institution,Types.OTHER).param("version",latest+1).param("months",months).param("now",now()).param("actor",actor.id()).update();return new Policy(id,institution,latest+1,months);
    });}
    public List<Element> elements(UUID revision,boolean checklist){String table=checklist?"checklist_item":"procedure_step",column=checklist?"description":"instruction";
        return jdbc.sql("SELECT id,position,"+column+" AS text FROM knowledge."+table+" WHERE knowledge_revision_id=:id ORDER BY position").param("id",revision).query((rs,n)->new Element(rs.getObject("id",UUID.class),rs.getInt("position"),rs.getString("text"),List.of())).list().stream()
                .map(e->new Element(e.id(),e.position(),e.text(),references(revision,checklist?null:e.id(),checklist?e.id():null,false).stream().map(r->sources.attribution((UUID)r.get("source_ref"),(UUID)r.get("source_revision_ref"))).distinct().toList())).toList();
    }
    private List<Map<String,Object>> references(UUID revision,UUID step,UUID checklist,boolean all){return jdbc.sql("SELECT e.source_ref,e.source_revision_ref FROM knowledge.evidence_reference e JOIN knowledge.evidence_binding b ON b.evidence_reference_id=e.id WHERE b.knowledge_revision_id=:revision AND (:all OR (b.procedure_step_id IS NOT DISTINCT FROM :step AND b.checklist_item_id IS NOT DISTINCT FROM :checklist)) ORDER BY e.id")
            .param("revision",revision).param("all",all).param("step",step,Types.OTHER).param("checklist",checklist,Types.OTHER).query((rs,n)->Map.<String,Object>of("source_ref",rs.getObject("source_ref",UUID.class),"source_revision_ref",rs.getObject("source_revision_ref",UUID.class))).list();}
    private void event(String direction,String owner,String key,String kind,UUID item,UUID revision,String state){jdbc.sql("INSERT INTO knowledge.integration_event(id,direction,owner,operation_key,kind,state,knowledge_item_id,knowledge_revision_id,created_at,updated_at) VALUES(:id,:direction,:owner,:key,:kind,:state,:item,:revision,:now,:now) ON CONFLICT(direction,owner,operation_key) DO NOTHING")
            .param("id",UUID.randomUUID()).param("direction",direction).param("owner",owner).param("key",key).param("kind",kind).param("state",state).param("item",item).param("revision",revision).param("now",now()).update();}
    private OffsetDateTime now(){return clock.instant().atOffset(ZoneOffset.UTC);}
    private static String fingerprint(Draft draft,List<Material> material){
        return IdentityAccess.digest(JsonMapper.builder().build().writeValueAsString(List.of(draft.kind(),draft.title(),canonical(draft.body(),material),draft.steps().stream().map(p->canonical(p,material)).toList(),draft.checklist().stream().map(p->canonical(p,material)).toList())));
    }
    private static List<Object> canonical(Passage passage,List<Material> materials){
        var json=JsonMapper.builder().build();var refs=passage.evidence().stream().map(ref->List.of(materials.get(ref.source()).sourceId().toString(),materials.get(ref.source()).revisionId().toString(),ref.quote())).distinct()
                .sorted(Comparator.comparing(json::writeValueAsString)).toList();
        return List.of(passage.text(),refs);
    }
    private static void validate(Draft draft,List<Material> materials,String name){
        if(draft==null || draft.kind()==null || !List.of("INFORMATION","HOURS","CONTACT","FAQ","PROCEDURE").contains(draft.kind()))throw new IntegrationFailure("INVALID_KNOWLEDGE_KIND");
        text(draft.title(),250,"INVALID_KNOWLEDGE_TITLE");boolean procedure="PROCEDURE".equals(draft.kind());
        if(name!=null && (!procedure || !name.equals(draft.title())))throw new IntegrationFailure("PROCEDURE_TARGET_MISMATCH");
        if(draft.steps()==null || draft.checklist()==null || draft.steps().size()>30 || draft.checklist().size()>30 || procedure && draft.steps().isEmpty() || !procedure && (!draft.steps().isEmpty() || !draft.checklist().isEmpty()))throw new IntegrationFailure("INVALID_PROCEDURE_ELEMENTS");
        validate(draft.body(),materials);draft.steps().forEach(p->validate(p,materials));draft.checklist().forEach(p->validate(p,materials));
    }
    private static void validate(Passage passage,List<Material> materials){if(passage==null)throw new IntegrationFailure("KNOWLEDGE_EVIDENCE_REQUIRED");text(passage.text(),8000,"INVALID_KNOWLEDGE_TEXT");
        if(passage.evidence()==null || passage.evidence().isEmpty() || passage.evidence().size()>20)throw new IntegrationFailure("KNOWLEDGE_EVIDENCE_REQUIRED");
        for(var ref:passage.evidence())if(ref==null || ref.source()<0 || ref.source()>=materials.size() || ref.quote()==null || ref.quote().isBlank() || ref.quote().length()>4000 || !materials.get(ref.source()).text().contains(ref.quote()))throw new IntegrationFailure("UNSUPPORTED_KNOWLEDGE_EVIDENCE");
    }
    private static void text(String text,int max,String code){if(text==null || text.isBlank() || text.length()>max)throw failure(HttpStatus.BAD_REQUEST,code);}
    private static void expected(long actual,Long expected){if(expected==null || actual!=expected)throw failure(HttpStatus.CONFLICT,"KNOWLEDGE_VERSION_CHANGED");}
    private static void sameScope(Target target,UUID institution,UUID branch){if(!Objects.equals(target.institutionId(),institution) || !Objects.equals(target.branchId(),branch))throw failure(HttpStatus.CONFLICT,"KNOWLEDGE_SCOPE_CHANGED");}
    private static Target map(ResultSet rs)throws SQLException{return new Target(rs.getObject("item_id",UUID.class),rs.getObject("id",UUID.class),rs.getObject("institution_ref",UUID.class),rs.getObject("branch_ref",UUID.class),rs.getString("kind"),rs.getString("title"),rs.getString("body"),rs.getString("review_state"),rs.getLong("version"),rs.getLong("revision_number"),rs.getLong("review_version"),(Long)rs.getObject("owner_review_order_ref"),rs.getObject("review_decision_ref",UUID.class),rs.getObject("last_verified_on",LocalDate.class),rs.getObject("verified_by_account_ref",UUID.class));}
}
