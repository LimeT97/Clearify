package tuke.sk.clearify.backend.feedback;

import java.time.*;
import java.util.*;
import java.sql.Types;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.institutions.InstitutionService;
import tuke.sk.clearify.backend.knowledge.KnowledgeService;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

/** FR-01/02: explicit experience submissions do not alter authoritative verification. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class FeedbackService {
    private final JdbcClient jdbc;private final TransactionTemplate tx;private final IdentityAccess identities;private final InstitutionService institutions;private final KnowledgeService knowledge;private final Clock clock;
    public FeedbackService(JdbcClient jdbc,TransactionTemplate tx,IdentityAccess identities,InstitutionService institutions,KnowledgeService knowledge,Clock clock){this.jdbc=jdbc;this.tx=tx;this.identities=identities;this.institutions=institutions;this.knowledge=knowledge;this.clock=clock;}
    public record Summary(long recommend,long doNotRecommend,Integer mine){}
    public record Review(UUID id,UUID authorId,UUID procedureId,UUID revisionId,String body,Instant submittedAt,boolean earlierRevision,long score,long authorKarma){}
    public record Report(UUID id,String targetKind,UUID targetId,UUID revisionId,UUID institutionId,UUID branchId,String reason,Instant submittedAt){}
    public Summary rate(SessionIdentity identity,String kind,UUID target,Integer direction){choice(direction);return tx.execute(status->{
        var actor=user(identity);validateTarget(kind,target);
        jdbc.sql("INSERT INTO feedback.rating(id,account_ref,target_kind,target_ref,recommendation,submitted_at) VALUES(:id,:actor,:kind,:target,:value,:now) ON CONFLICT(account_ref,target_kind,target_ref) DO UPDATE SET recommendation=EXCLUDED.recommendation,submitted_at=EXCLUDED.submitted_at WHERE feedback.rating.recommendation<>EXCLUDED.recommendation")
                .param("id",UUID.randomUUID()).param("actor",actor.id()).param("kind",kind).param("target",target).param("value",direction).param("now",now()).update();return summary(identity,kind,target);
    });}
    public Summary summary(SessionIdentity identity,String kind,UUID target){return tx.execute(status->{validateTarget(kind,target);
        UUID actor=identity==null?null:identities.requireCurrent(identity).id();
        long up=count("SELECT COUNT(*) FROM feedback.rating WHERE target_kind=:kind AND target_ref=:target AND recommendation=1",kind,target);
        long down=count("SELECT COUNT(*) FROM feedback.rating WHERE target_kind=:kind AND target_ref=:target AND recommendation=-1",kind,target);
        Integer mine=actor==null?null:jdbc.sql("SELECT recommendation FROM feedback.rating WHERE account_ref=:actor AND target_kind=:kind AND target_ref=:target").param("actor",actor).param("kind",kind).param("target",target).query(Integer.class).optional().orElse(null);
        return new Summary(up,down,mine);
    });}
    public Review submitReview(SessionIdentity identity,UUID procedure,UUID revision,UUID requestKey,String body){required(body,"INVALID_REVIEW_BODY");if(requestKey==null || revision==null)throw failure(HttpStatus.BAD_REQUEST,"EXACT_REVIEW_TARGET_REQUIRED");return tx.execute(status->{
        var actor=user(identity);
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key,0))").param("key","written-review:"+actor.id()+":"+requestKey).query(rs->{rs.next();return true;});
        var existing=jdbc.sql("SELECT id,procedure_ref,procedure_revision_ref,body FROM feedback.procedure_review WHERE author_account_ref=:actor AND request_key=:key").param("actor",actor.id()).param("key",requestKey)
                .query((rs,n)->new Object[]{rs.getObject("id",UUID.class),rs.getObject("procedure_ref",UUID.class),rs.getObject("procedure_revision_ref",UUID.class),rs.getString("body")}).optional();
        if(existing.isPresent()){var old=existing.get();if(!procedure.equals(old[1]) || !revision.equals(old[2]) || !body.strip().equals(old[3]))throw failure(HttpStatus.CONFLICT,"REVIEW_REQUEST_KEY_CONFLICT");return review((UUID)old[0]);}
        var target=knowledge.published(procedure);if(!"PROCEDURE".equals(target.kind()) || !revision.equals(target.revisionId()))throw failure(HttpStatus.CONFLICT,"PROCEDURE_REVISION_CHANGED");
        UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO feedback.procedure_review VALUES(:id,:actor,:procedure,:revision,:body,:now,:key)")
                .param("id",id).param("actor",actor.id()).param("procedure",procedure).param("revision",revision).param("body",body.strip()).param("now",now()).param("key",requestKey).update();return review(id);
    });}
    public List<Review> reviews(UUID procedure){return tx.execute(status->{var target=knowledge.published(procedure);if(!"PROCEDURE".equals(target.kind()))throw failure(HttpStatus.BAD_REQUEST,"PROCEDURE_REQUIRED");
        return jdbc.sql("SELECT id FROM feedback.procedure_review WHERE procedure_ref=:procedure ORDER BY submitted_at DESC,id").param("procedure",procedure).query(UUID.class).list().stream().map(this::review).toList();
    });}
    public Review vote(SessionIdentity identity,UUID review,Integer direction){choice(direction);return tx.execute(status->{
        var actor=user(identity);review(review);
        jdbc.sql("INSERT INTO feedback.review_vote VALUES(:review,:actor,:direction,:now) ON CONFLICT(review_id,voter_account_ref) DO UPDATE SET direction=EXCLUDED.direction,updated_at=EXCLUDED.updated_at WHERE feedback.review_vote.direction<>EXCLUDED.direction")
                .param("review",review).param("actor",actor.id()).param("direction",direction).param("now",now()).update();return review(review);
    });}
    public Report report(SessionIdentity identity,String kind,UUID target,UUID revision,String reason){required(reason,"INVALID_REPORT_REASON");return tx.execute(status->{
        var actor=user(identity);UUID institution,branch=null;
        if("INSTITUTION".equals(kind)){if(revision!=null)throw failure(HttpStatus.BAD_REQUEST,"INSTITUTION_HAS_NO_CONTENT_REVISION");institution=institutions.institution(target).id();}
        else if("KNOWLEDGE".equals(kind)){var published=knowledge.published(target);if(!published.revisionId().equals(revision))throw failure(HttpStatus.CONFLICT,"REPORT_REVISION_CHANGED");institution=published.institutionId();branch=published.branchId();}
        else throw failure(HttpStatus.BAD_REQUEST,"UNSUPPORTED_REPORT_TARGET");
        UUID id=UUID.randomUUID();jdbc.sql("INSERT INTO feedback.content_report VALUES(:id,:actor,:kind,:target,:revision,:institution,:branch,:reason,:now)")
                .param("id",id).param("actor",actor.id()).param("kind",kind).param("target",target).param("revision",revision,Types.OTHER).param("institution",institution).param("branch",branch,Types.OTHER).param("reason",reason.strip()).param("now",now()).update();
        return new Report(id,kind,target,revision,institution,branch,reason.strip(),clock.instant());
    });}
    public List<Report> reports(SessionIdentity identity,UUID institution,UUID branch){return tx.execute(status->{
        var actor=identities.requireCurrent(identity);institutions.requireContentManager(actor,institution,branch);
        return jdbc.sql("SELECT * FROM feedback.content_report WHERE institution_ref=:parent AND branch_ref IS NOT DISTINCT FROM :branch ORDER BY submitted_at,id")
                .param("parent",institution).param("branch",branch,Types.OTHER).query((rs,n)->new Report(rs.getObject("id",UUID.class),rs.getString("target_kind"),rs.getObject("target_ref",UUID.class),rs.getObject("revision_ref",UUID.class),rs.getObject("institution_ref",UUID.class),rs.getObject("branch_ref",UUID.class),rs.getString("reason"),rs.getTimestamp("submitted_at").toInstant())).list();
    });}
    private Review review(UUID id){return jdbc.sql("SELECT r.*,i.current_revision_id,COALESCE((SELECT SUM(v.direction) FROM feedback.review_vote v WHERE v.review_id=r.id),0) AS score,COALESCE((SELECT SUM(v.direction) FROM feedback.review_vote v JOIN feedback.procedure_review a ON a.id=v.review_id WHERE a.author_account_ref=r.author_account_ref),0) AS karma FROM feedback.procedure_review r JOIN knowledge.knowledge_item i ON i.id=r.procedure_ref WHERE r.id=:id")
            .param("id",id).query((rs,n)->new Review(rs.getObject("id",UUID.class),rs.getObject("author_account_ref",UUID.class),rs.getObject("procedure_ref",UUID.class),rs.getObject("procedure_revision_ref",UUID.class),rs.getString("body"),rs.getTimestamp("submitted_at").toInstant(),!Objects.equals(rs.getObject("procedure_revision_ref"),rs.getObject("current_revision_id")),rs.getLong("score"),rs.getLong("karma")))
            .optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"WRITTEN_REVIEW_MISSING"));}
    private void validateTarget(String kind,UUID target){if(target==null)throw failure(HttpStatus.BAD_REQUEST,"FEEDBACK_TARGET_REQUIRED");if("INSTITUTION".equals(kind))institutions.institution(target);else if("PROCEDURE".equals(kind)){if(!"PROCEDURE".equals(knowledge.published(target).kind()))throw failure(HttpStatus.BAD_REQUEST,"PROCEDURE_REQUIRED");}else throw failure(HttpStatus.BAD_REQUEST,"UNSUPPORTED_FEEDBACK_TARGET");}
    private Account user(SessionIdentity identity){var actor=identities.requireCurrent(identity);if(actor.role()!=Account.Role.USER)throw failure(HttpStatus.FORBIDDEN,"USER_ROLE_REQUIRED");return actor;}
    private long count(String query,String kind,UUID target){return jdbc.sql(query).param("kind",kind).param("target",target).query(Long.class).single();}
    private OffsetDateTime now(){return clock.instant().atOffset(ZoneOffset.UTC);}
    private static void choice(Integer direction){if(direction==null || direction!=1 && direction!=-1)throw failure(HttpStatus.BAD_REQUEST,"DIRECTION_MUST_BE_MINUS_ONE_OR_ONE");}
    private static void required(String value,String code){if(value==null || value.isBlank() || value.length()>4000)throw failure(HttpStatus.BAD_REQUEST,code);}
}
