package tuke.sk.clearify.backend.sources;

import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tuke.sk.clearify.backend.identity.IdentityAccess;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

/** Private storage projections. Never return these records from an unrestricted controller. */
@Repository
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class SourceStore {
    private final JdbcClient jdbc;private final Clock clock;
    public SourceStore(JdbcClient jdbc,Clock clock){this.jdbc=jdbc;this.clock=clock;}
    public record Source(UUID id,String name,String kind,UUID institution,UUID branch,String url,String visibility,String availability,long version){}
    public record Revision(UUID id,UUID sourceId,long number,byte[] material,String mediaType,String url,LocalDate publishedOn,
            String admission,UUID interpretation,UUID decision,Long admissionVersion,Instant completedAt){
        @Override public String toString(){return "Revision[private material withheld]";}
    }
    public Source source(UUID id,boolean lock){
        return jdbc.sql("SELECT * FROM sources.source WHERE id=:id"+(lock?" FOR UPDATE":"")).param("id",id)
                .query((rs,n)->source(rs)).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"SOURCE_MISSING"));
    }
    public Revision revision(UUID source,UUID id,boolean lock){
        return jdbc.sql("SELECT * FROM sources.source_revision WHERE id=:id AND source_id=:source"+(lock?" FOR UPDATE":""))
                .param("id",id).param("source",source).query((rs,n)->revision(rs)).optional()
                .orElseThrow(()->failure(HttpStatus.NOT_FOUND,"SOURCE_REVISION_MISSING"));
    }
    public List<Revision> revisions(UUID source){return jdbc.sql("SELECT * FROM sources.source_revision WHERE source_id=:source ORDER BY revision_number DESC")
            .param("source",source).query((rs,n)->revision(rs)).list();}
    public List<Source> institutional(UUID institution,UUID branch){
        return jdbc.sql("SELECT * FROM sources.source WHERE institution_ref=:institution AND (branch_ref IS NULL OR branch_ref=:branch) ORDER BY display_name,id")
                .param("institution",institution).param("branch",branch,Types.OTHER).query((rs,n)->source(rs)).list();
    }
    public Source add(String name,String kind,UUID parent,UUID branch,String url,String visibility,String availability){
        UUID id=UUID.randomUUID();
        jdbc.sql("INSERT INTO sources.source(id,display_name,kind,institution_ref,branch_ref,original_url,visibility,availability) VALUES(:id,:name,:kind,:parent,:branch,:url,:visibility,:availability)")
                .param("id",id).param("name",name).param("kind",kind).param("parent",parent,Types.OTHER).param("branch",branch,Types.OTHER)
                .param("url",url,Types.VARCHAR).param("visibility",visibility).param("availability",availability).update();
        return source(id,false);
    }
    public Revision addRevision(Source source,byte[] bytes,String mediaType,String url,LocalDate published,String admission){
        UUID id=UUID.randomUUID();long number=jdbc.sql("SELECT COALESCE(MAX(revision_number),0)+1 FROM sources.source_revision WHERE source_id=:source").param("source",source.id()).query(Long.class).single();
        String fingerprint=materialFingerprint(bytes,url,published,mediaType);
        jdbc.sql("INSERT INTO sources.source_revision(id,source_id,revision_number,content_fingerprint,original_material,media_type,origin_url,captured_at,published_at,admission_state,admission_source_version) VALUES(:id,:source,:number,:fingerprint,:bytes,:media,:url,:now,:published,:admission,:version)")
                .param("id",id).param("source",source.id()).param("number",number).param("fingerprint",fingerprint).param("bytes",bytes)
                .param("media",mediaType).param("url",url,Types.VARCHAR).param("now",now()).param("published",published,Types.DATE)
                .param("admission",admission).param("version","NOT_APPLICABLE".equals(admission)?null:source.version(),Types.BIGINT).update();
        return revision(source.id(),id,false);
    }
    public Optional<Revision> unchanged(Source source,byte[] bytes,String url,LocalDate published,String media){
        return jdbc.sql("SELECT * FROM sources.source_revision WHERE source_id=:source AND content_fingerprint=:fingerprint AND admission_state='NOT_APPLICABLE' ORDER BY revision_number DESC LIMIT 1")
                .param("source",source.id()).param("fingerprint",materialFingerprint(bytes,url,published,media)).query((rs,n)->revision(rs)).optional();
    }
    public UUID change(Source source,UUID revision,String kind){
        UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO sources.source_change(id,source_id,revision_id,change_kind,source_version,created_at) VALUES(:id,:source,:revision,:kind,:version,:now)")
                .param("id",id).param("source",source.id()).param("revision",revision,Types.OTHER).param("kind",kind).param("version",source.version()).param("now",now()).update();return id;
    }
    public void processing(UUID revision,DocumentExtractor.Extraction result){
        jdbc.sql("INSERT INTO sources.processing_result(id,revision_id,outcome,extracted_text,processed_at,safe_failure_code) VALUES(:id,:revision,:outcome,:text,:now,:code)")
                .param("id",UUID.randomUUID()).param("revision",revision).param("outcome",result.usable()?"SUCCEEDED":"LIMITATION")
                .param("text",result.usable()?result.text():null,Types.VARCHAR).param("now",now()).param("code",result.usable()?null:result.limitation(),Types.VARCHAR).update();
    }
    public Optional<String> extracted(UUID revision){return jdbc.sql("SELECT extracted_text FROM sources.processing_result WHERE revision_id=:revision AND outcome='SUCCEEDED' ORDER BY processed_at DESC,id DESC LIMIT 1")
            .param("revision",revision).query(String.class).optional();}
    public UUID reviewChange(UUID source,UUID revision){return jdbc.sql("SELECT id FROM sources.source_change WHERE source_id=:source AND revision_id=:revision AND change_kind='UPLOAD_REVIEW_REQUIRED'").param("source",source).param("revision",revision).query(UUID.class).single();}
    public void acknowledgeChange(UUID id){jdbc.sql("UPDATE sources.source_change SET handoff_status='ACKNOWLEDGED' WHERE id=:id").param("id",id).update();}
    public UUID searchAttempt(){UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO sources.retrieval_attempt(id,outcome,started_at) VALUES(:id,'IN_PROGRESS',:now)").param("id",id).param("now",now()).update();return id;}
    public void attachSearchAttempt(UUID id,Source source){jdbc.sql("UPDATE sources.retrieval_attempt SET source_id=:source,source_version_at_start=:version WHERE id=:id AND source_id IS NULL").param("id",id).param("source",source.id()).param("version",source.version()).update();}
    public UUID attempt(Source source){
        UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO sources.retrieval_attempt(id,source_id,source_version_at_start,outcome,started_at) VALUES(:id,:source,:version,'IN_PROGRESS',:now)")
                .param("id",id).param("source",source.id()).param("version",source.version()).param("now",now()).update();return id;
    }
    public void attemptResult(UUID attempt,String outcome,UUID revision,String code){
        jdbc.sql("UPDATE sources.retrieval_attempt SET outcome=:outcome,revision_id=:revision,completed_at=:completed,retrieved_at=:retrieved,safe_failure_code=:code WHERE id=:id")
                .param("id",attempt).param("outcome",outcome).param("revision",revision,Types.OTHER)
                .param("completed",List.of("IN_PROGRESS","AUTH_REQUIRED").contains(outcome)?null:now(),Types.TIMESTAMP_WITH_TIMEZONE)
                .param("retrieved","CAPTURED".equals(outcome)?now():null,Types.TIMESTAMP_WITH_TIMEZONE).param("code",code,Types.VARCHAR).update();
    }
    public Source mutate(Source source,String visibility,String availability){
        jdbc.sql("UPDATE sources.source SET visibility=:visibility,availability=:availability,removed_at=:removed,version=version+1 WHERE id=:id")
                .param("id",source.id()).param("visibility",visibility).param("availability",availability)
                .param("removed","REMOVED".equals(availability)?now():null,Types.TIMESTAMP_WITH_TIMEZONE).update();return source(source.id(),false);
    }
    public void attemptVersion(UUID id,long version){jdbc.sql("UPDATE sources.retrieval_attempt SET source_version_at_start=:version WHERE id=:id").param("version",version).param("id",id).update();}
    public void registerInterpretation(UUID revision,UUID target){jdbc.sql("UPDATE sources.source_revision SET interpretation_ref=:target,admission_state='AWAITING_REVIEW' WHERE id=:revision").param("target",target).param("revision",revision).update();}
    public void accept(UUID revision,UUID decision){jdbc.sql("UPDATE sources.source_revision SET admission_state='ACCEPTED',review_decision_ref=:decision,upload_completed_at=:now WHERE id=:revision").param("decision",decision).param("now",now()).param("revision",revision).update();}
    public static void version(long current,Long expected){if(expected==null || expected<0)throw failure(HttpStatus.BAD_REQUEST,"EXPECTED_VERSION_REQUIRED");if(current!=expected)throw failure(HttpStatus.CONFLICT,"STALE_SOURCE_REVISION");}
    public static void active(Source source){if(!"ACTIVE".equals(source.availability()))throw failure(HttpStatus.CONFLICT,"SOURCE_NOT_ACTIVE");}
    public OffsetDateTime now(){return OffsetDateTime.ofInstant(clock.instant(),ZoneOffset.UTC);}
    private static String materialFingerprint(byte[] bytes,String url,LocalDate date,String media){
        try{var digest=java.security.MessageDigest.getInstance("SHA-256");digest.update(bytes);digest.update(("\u0000"+url+"\u0000"+date+"\u0000"+media).getBytes(java.nio.charset.StandardCharsets.UTF_8));return java.util.HexFormat.of().formatHex(digest.digest());}
        catch(java.security.NoSuchAlgorithmException error){throw new IllegalStateException(error);}
    }
    private static Source source(ResultSet rs)throws SQLException{return new Source(rs.getObject("id",UUID.class),rs.getString("display_name"),rs.getString("kind"),rs.getObject("institution_ref",UUID.class),rs.getObject("branch_ref",UUID.class),rs.getString("original_url"),rs.getString("visibility"),rs.getString("availability"),rs.getLong("version"));}
    private static Revision revision(ResultSet rs)throws SQLException{return new Revision(rs.getObject("id",UUID.class),rs.getObject("source_id",UUID.class),rs.getLong("revision_number"),rs.getBytes("original_material"),rs.getString("media_type"),rs.getString("origin_url"),rs.getObject("published_at",LocalDate.class),rs.getString("admission_state"),rs.getObject("interpretation_ref",UUID.class),rs.getObject("review_decision_ref",UUID.class),rs.getObject("admission_source_version",Long.class),rs.getTimestamp("upload_completed_at")==null?null:rs.getTimestamp("upload_completed_at").toInstant());}
}
