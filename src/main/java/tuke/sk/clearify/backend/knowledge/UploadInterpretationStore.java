package tuke.sk.clearify.backend.knowledge;

import java.sql.*;
import java.time.Clock;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tuke.sk.clearify.backend.identity.IdentityAccess;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

@Repository
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class UploadInterpretationStore implements InterpretationLookup {
    private final JdbcClient jdbc;private final Clock clock;
    public UploadInterpretationStore(JdbcClient jdbc,Clock clock){this.jdbc=jdbc;this.clock=clock;}
    @Override public Interpretation interpretation(UUID id){return jdbc.sql("SELECT * FROM knowledge.upload_interpretation WHERE id=:id").param("id",id)
            .query((rs,n)->new Interpretation(rs.getObject("id",UUID.class),rs.getObject("source_ref",UUID.class),rs.getObject("source_revision_ref",UUID.class),rs.getLong("source_version_at_preparation"),rs.getString("interpreted_content"),rs.getObject("prepared_by_account_ref",UUID.class),rs.getObject("supersedes_interpretation_id",UUID.class)))
            .optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"INTERPRETATION_MISSING"));}
    public Interpretation create(UUID source,UUID revision,long version,UUID actor,String text,UUID supersedes){
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key,0))").param("key","interpretation:"+revision).query(rs->{rs.next();return true;});
        if(supersedes!=null && !interpretation(supersedes).revisionId().equals(revision))throw failure(HttpStatus.CONFLICT,"INTERPRETATION_SUBJECT_MISMATCH");
        long number=jdbc.sql("SELECT COALESCE(MAX(interpretation_number),0)+1 FROM knowledge.upload_interpretation WHERE source_revision_ref=:revision").param("revision",revision).query(Long.class).single();
        UUID id=UUID.randomUUID();
        jdbc.sql("INSERT INTO knowledge.upload_interpretation(id,source_ref,source_revision_ref,source_version_at_preparation,interpretation_number,interpreted_content,content_fingerprint,prepared_by_account_ref,prepared_at,supersedes_interpretation_id) VALUES(:id,:source,:revision,:version,:number,:text,:fingerprint,:actor,:now,:supersedes)")
                .param("id",id).param("source",source).param("revision",revision).param("version",version).param("number",number)
                .param("text",text).param("fingerprint",IdentityAccess.digest(text)).param("actor",actor).param("now",Timestamp.from(clock.instant()))
                .param("supersedes",supersedes,Types.OTHER).update();
        event("OUTBOUND","Sources",id+":register","INTERPRETATION_REGISTER",id,"PENDING");return interpretation(id);
    }
    public void event(String direction,String owner,String key,String kind,UUID interpretation,String state){
        jdbc.sql("INSERT INTO knowledge.integration_event(id,direction,owner,operation_key,kind,state,upload_interpretation_id,created_at,updated_at) VALUES(:id,:direction,:owner,:key,:kind,:state,:interpretation,:now,:now) ON CONFLICT(direction,owner,operation_key) DO NOTHING")
                .param("id",UUID.randomUUID()).param("direction",direction).param("owner",owner).param("key",key).param("kind",kind).param("state",state)
                .param("interpretation",interpretation,Types.OTHER).param("now",Timestamp.from(clock.instant())).update();
    }
    public void delivered(String owner,String key){jdbc.sql("UPDATE knowledge.integration_event SET state='SENT',updated_at=:now,attempt_count=attempt_count+1 WHERE direction='OUTBOUND' AND owner=:owner AND operation_key=:key")
            .param("now",Timestamp.from(clock.instant())).param("owner",owner).param("key",key).update();}
    public void appliedSourceChange(UUID change){jdbc.sql("UPDATE knowledge.integration_event SET state='APPLIED',updated_at=:now WHERE direction='INBOUND' AND owner='Sources' AND operation_key=:key")
            .param("now",Timestamp.from(clock.instant())).param("key",change.toString()).update();}
    public void reviewed(UUID id,ReviewProjection result){
        jdbc.sql("UPDATE knowledge.upload_interpretation SET review_decision_ref=:decision,review_version=review_version+1,owner_review_order_ref=:order WHERE id=:id AND (owner_review_order_ref IS NULL OR owner_review_order_ref<:order)")
                .param("decision",result.decisionId()).param("order",result.order()).param("id",id).update();
    }
    public record ReviewProjection(UUID decisionId,long order){}
}
