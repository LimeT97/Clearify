package tuke.sk.clearify.backend.review;

import java.sql.*;
import java.time.Clock;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

@Repository
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class ReviewStore implements ReviewDecisionLookup {
    private final JdbcClient jdbc;private final Clock clock;
    public record Session(UUID id,UUID target,UUID subject,UUID parent,UUID branch,long version){}
    public ReviewStore(JdbcClient jdbc,Clock clock){this.jdbc=jdbc;this.clock=clock;}
    public Session session(UUID id,boolean lock){return jdbc.sql("SELECT * FROM information_review.review_session WHERE id=:id"+(lock?" FOR UPDATE":"")).param("id",id)
            .query((rs,n)->session(rs)).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"REVIEW_SESSION_MISSING"));}
    public Optional<Decision> sessionDecision(UUID session){return jdbc.sql("SELECT id FROM information_review.review_decision WHERE session_id=:session").param("session",session).query(UUID.class).optional().map(this::decision);}
    public long latestOrder(UUID target){return jdbc.sql("SELECT COALESCE(MAX(target_decision_order),0) FROM information_review.review_decision WHERE target_kind='UPLOAD_INTERPRETATION' AND decided_target_ref=:target").param("target",target).query(Long.class).single();}
    public Session open(UUID target,UUID subject,UUID parent,UUID branch){
        String key="upload:"+subject;
        var existing=jdbc.sql("SELECT * FROM information_review.review_session WHERE intake_key=:key FOR UPDATE").param("key",key).query((rs,n)->session(rs)).optional();
        if(existing.isPresent()){
            var session=existing.get();
            if(!session.subject().equals(subject) || !session.parent().equals(parent) || !Objects.equals(session.branch(),branch))throw failure(HttpStatus.CONFLICT,"REVIEW_INTAKE_CONFLICT");
            if(session.target().equals(target))return session;
            if(sessionDecision(session.id()).isPresent())throw failure(HttpStatus.CONFLICT,"REVIEW_ALREADY_FINALIZED");
            jdbc.sql("UPDATE information_review.review_session SET current_target_ref=:target,version=version+1 WHERE id=:id").param("target",target).param("id",session.id()).update();
            return session(session.id(),false);
        }
        UUID setup=jdbc.sql("SELECT id FROM information_review.grillme_setup WHERE (institution_ref=:parent OR institution_ref IS NULL) AND effective_at<=:now ORDER BY institution_ref NULLS LAST,version DESC LIMIT 1")
                .param("parent",parent).param("now",Timestamp.from(clock.instant())).query(UUID.class).optional().orElseThrow(()->failure(HttpStatus.SERVICE_UNAVAILABLE,"GRILLME_SETUP_UNAVAILABLE"));
        UUID id=UUID.randomUUID();
        jdbc.sql("INSERT INTO information_review.review_session(id,setup_id,intake_key,target_kind,current_target_ref,subject_ref,institution_ref,branch_ref,created_at,version) VALUES(:id,:setup,:key,'UPLOAD_INTERPRETATION',:target,:subject,:parent,:branch,:now,0)")
                .param("id",id).param("setup",setup).param("key",key).param("target",target).param("subject",subject).param("parent",parent).param("branch",branch,Types.OTHER).param("now",Timestamp.from(clock.instant())).update();
        return session(id,false);
    }
    @Override public boolean uploadReviewFinalized(UUID revision){return jdbc.sql("SELECT EXISTS(SELECT 1 FROM information_review.review_session s JOIN information_review.review_decision d ON d.session_id=s.id WHERE s.subject_ref=:revision AND s.target_kind='UPLOAD_INTERPRETATION')").param("revision",revision).query(Boolean.class).single();}
    @Override public Decision decision(UUID id){return jdbc.sql("SELECT d.*,s.subject_ref,s.institution_ref,s.branch_ref FROM information_review.review_decision d JOIN information_review.review_session s ON s.id=d.session_id WHERE d.id=:id")
            .param("id",id).query((rs,n)->new Decision(rs.getObject("id",UUID.class),rs.getObject("session_id",UUID.class),rs.getString("target_kind"),rs.getObject("decided_target_ref",UUID.class),rs.getObject("subject_ref",UUID.class),rs.getObject("institution_ref",UUID.class),rs.getObject("branch_ref",UUID.class),rs.getObject("reviewer_account_ref",UUID.class),rs.getString("outcome"),rs.getTimestamp("decided_at").toInstant(),rs.getLong("target_decision_order"),rs.getString("delivery_state"),rs.getLong("submitted_session_version"),rs.getLong("previous_decision_order")))
            .optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"REVIEW_DECISION_MISSING"));}
    public Decision confirm(Session session,UUID reviewer,long observedOrder){
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:target,0))").param("target","review:UPLOAD_INTERPRETATION:"+session.target()).query(rs->{rs.next();return true;});
        if(latestOrder(session.target())!=observedOrder)throw failure(HttpStatus.CONFLICT,"REVIEW_ORDER_CHANGED");
        UUID id=UUID.randomUUID();
        jdbc.sql("INSERT INTO information_review.review_decision(id,session_id,target_kind,decided_target_ref,reviewer_account_ref,outcome,decided_at,target_decision_order,delivery_state,submitted_session_version,previous_decision_order) VALUES(:id,:session,'UPLOAD_INTERPRETATION',:target,:reviewer,'CONFIRMED',:now,:order,'PENDING',:version,:previous)")
                .param("id",id).param("session",session.id()).param("target",session.target()).param("reviewer",reviewer).param("now",Timestamp.from(clock.instant()))
                .param("order",observedOrder+1).param("version",session.version()).param("previous",observedOrder).update();
        jdbc.sql("UPDATE information_review.review_session SET version=version+1 WHERE id=:id").param("id",session.id()).update();return decision(id);
    }
    public long knowledgeOrder(UUID target){return jdbc.sql("SELECT COALESCE(MAX(target_decision_order),0) FROM information_review.review_decision WHERE target_kind='KNOWLEDGE_REVISION' AND decided_target_ref=:target").param("target",target).query(Long.class).single();}
    public Session openKnowledge(UUID target,UUID subject,UUID parent,UUID branch,String requestKey){
        String key="knowledge:"+target+":"+requestKey;
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key,0))").param("key",key).query(rs->{rs.next();return true;});
        var existing=jdbc.sql("SELECT * FROM information_review.review_session WHERE intake_key=:key").param("key",key).query((rs,n)->session(rs)).optional();
        if(existing.isPresent()){
            var found=existing.get();if(!found.target().equals(target) || !found.subject().equals(subject) || !found.parent().equals(parent) || !Objects.equals(found.branch(),branch))throw failure(HttpStatus.CONFLICT,"REVIEW_INTAKE_CONFLICT");return found;
        }
        UUID setup=jdbc.sql("SELECT id FROM information_review.grillme_setup WHERE (institution_ref=:parent OR institution_ref IS NULL) AND effective_at<=:now ORDER BY institution_ref NULLS LAST,version DESC LIMIT 1")
                .param("parent",parent).param("now",Timestamp.from(clock.instant())).query(UUID.class).optional().orElseThrow(()->failure(HttpStatus.SERVICE_UNAVAILABLE,"GRILLME_SETUP_UNAVAILABLE"));
        UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO information_review.review_session(id,setup_id,intake_key,target_kind,current_target_ref,subject_ref,institution_ref,branch_ref,created_at,version) VALUES(:id,:setup,:key,'KNOWLEDGE_REVISION',:target,:subject,:parent,:branch,:now,0)")
                .param("id",id).param("setup",setup).param("key",key).param("target",target).param("subject",subject).param("parent",parent).param("branch",branch,Types.OTHER).param("now",Timestamp.from(clock.instant())).update();return session(id,false);
    }
    public Session initialKnowledge(UUID target,UUID subject,UUID parent,UUID branch){
        var existing=jdbc.sql("SELECT s.* FROM information_review.review_session s WHERE s.target_kind='KNOWLEDGE_REVISION' AND s.current_target_ref=:target AND s.subject_ref=:subject ORDER BY s.created_at,s.id LIMIT 1")
                .param("target",target).param("subject",subject).query((rs,n)->session(rs)).optional();
        return existing.orElseGet(()->openKnowledge(target,subject,parent,branch,"initial"));
    }
    public Session retargetKnowledge(UUID sessionId,UUID prior,UUID target,UUID subject,UUID parent,UUID branch,long expectedVersion){
        var current=session(sessionId,true);
        boolean correct=jdbc.sql("SELECT target_kind='KNOWLEDGE_REVISION' FROM information_review.review_session WHERE id=:id").param("id",sessionId).query(Boolean.class).single();
        if(!correct || !current.subject().equals(subject) || !current.parent().equals(parent) || !Objects.equals(current.branch(),branch) || !current.target().equals(prior) || current.version()!=expectedVersion || sessionDecision(sessionId).isPresent())throw failure(HttpStatus.CONFLICT,"REVIEW_CORRECTION_TARGET_CHANGED");
        jdbc.sql("UPDATE information_review.review_session SET current_target_ref=:target,version=version+1 WHERE id=:id").param("id",sessionId).param("target",target).update();return session(sessionId,false);
    }
    public Decision decideKnowledge(Session session,UUID reviewer,long observedOrder,String outcome){
        if(outcome==null || !List.of("CONFIRMED","REJECTED").contains(outcome))throw failure(HttpStatus.BAD_REQUEST,"INVALID_REVIEW_OUTCOME");
        boolean correct=jdbc.sql("SELECT target_kind='KNOWLEDGE_REVISION' FROM information_review.review_session WHERE id=:id").param("id",session.id()).query(Boolean.class).single();
        if(!correct)throw failure(HttpStatus.CONFLICT,"REVIEW_TARGET_KIND_MISMATCH");
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key,0))").param("key","review:KNOWLEDGE_REVISION:"+session.target()).query(rs->{rs.next();return true;});
        if(knowledgeOrder(session.target())!=observedOrder)throw failure(HttpStatus.CONFLICT,"REVIEW_ORDER_CHANGED");
        UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO information_review.review_decision(id,session_id,target_kind,decided_target_ref,reviewer_account_ref,outcome,decided_at,target_decision_order,delivery_state,submitted_session_version,previous_decision_order) VALUES(:id,:session,'KNOWLEDGE_REVISION',:target,:reviewer,:outcome,:now,:order,'PENDING',:version,:previous)")
                .param("id",id).param("session",session.id()).param("target",session.target()).param("reviewer",reviewer).param("outcome",outcome).param("now",Timestamp.from(clock.instant()))
                .param("order",observedOrder+1).param("version",session.version()).param("previous",observedOrder).update();
        jdbc.sql("UPDATE information_review.review_session SET version=version+1 WHERE id=:id").param("id",session.id()).update();return decision(id);
    }
    public void delivered(UUID decision,String state){jdbc.sql("UPDATE information_review.review_decision SET delivery_state=:state WHERE id=:id").param("state",state).param("id",decision).update();}
    private static Session session(ResultSet rs)throws SQLException{return new Session(rs.getObject("id",UUID.class),rs.getObject("current_target_ref",UUID.class),rs.getObject("subject_ref",UUID.class),rs.getObject("institution_ref",UUID.class),rs.getObject("branch_ref",UUID.class),rs.getLong("version"));}
}
