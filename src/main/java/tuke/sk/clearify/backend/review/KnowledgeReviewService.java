package tuke.sk.clearify.backend.review;

import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.knowledge.KnowledgeService;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

/** IR-02: current scope, exact target, immutable decisions, atomic owner delivery. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class KnowledgeReviewService {
    private final KnowledgeService knowledge;private final ReviewStore reviews;private final TransactionTemplate tx;
    public KnowledgeReviewService(KnowledgeService knowledge,ReviewStore reviews,TransactionTemplate tx){this.knowledge=knowledge;this.reviews=reviews;this.tx=tx;}
    public record View(UUID sessionId,long sessionVersion,long latestDecisionOrder,KnowledgeService.Target content,List<Map<String,Object>> sources,List<KnowledgeService.Element> steps,List<KnowledgeService.Element> checklist,List<Map<String,Object>> evidence,ReviewDecisionLookup.Decision decision){}
    public record DecisionInput(UUID revisionId,long sessionVersion,long observedDecisionOrder,String outcome){}
    public View open(SessionIdentity identity,UUID revision,String requestKey){
        if(requestKey==null || !requestKey.matches("[A-Za-z0-9_-]{1,70}"))throw failure(HttpStatus.BAD_REQUEST,"INVALID_REVIEW_REQUEST_KEY");
        return tx.execute(status->{var target=knowledge.target(revision,false);knowledge.authorize(identity,target.institutionId(),target.branchId());knowledge.validateEvidence(revision);target=knowledge.target(revision,true);
            var session=reviews.openKnowledge(revision,target.itemId(),target.institutionId(),target.branchId(),requestKey);return view(identity,session.id());});
    }
    public View view(SessionIdentity identity,UUID sessionId){return tx.execute(status->{
        var snapshot=reviews.session(sessionId,false);var target=knowledge.target(snapshot.target(),false);knowledge.authorize(identity,target.institutionId(),target.branchId());knowledge.validateEvidence(target.revisionId());
        target=knowledge.target(target.revisionId(),true);var session=reviews.session(sessionId,true);checkScope(target,session);
        return new View(session.id(),session.version(),reviews.knowledgeOrder(session.target()),target,knowledge.publicEvidence(target.revisionId()),knowledge.elements(target.revisionId(),false),knowledge.elements(target.revisionId(),true),knowledge.reviewEvidence(identity,target.revisionId()),reviews.sessionDecision(session.id()).orElse(null));
    });}
    public View decide(SessionIdentity identity,UUID sessionId,DecisionInput input){if(input==null)throw failure(HttpStatus.BAD_REQUEST,"INVALID_REVIEW_REQUEST");return tx.execute(status->{
        var snapshot=reviews.session(sessionId,false);var target=knowledge.target(snapshot.target(),false);var actor=knowledge.authorize(identity,target.institutionId(),target.branchId());knowledge.validateEvidence(target.revisionId());
        target=knowledge.target(target.revisionId(),true);var session=reviews.session(sessionId,true);checkScope(target,session);
        if(!session.target().equals(input.revisionId()))throw failure(HttpStatus.CONFLICT,"REVIEW_TARGET_CHANGED");
        var previous=reviews.sessionDecision(sessionId);
        if(previous.isPresent()){
            var decision=previous.get();if(!decision.reviewerId().equals(actor.id()) || !decision.outcome().equals(input.outcome()) || decision.submittedVersion()!=input.sessionVersion() || decision.previousOrder()!=input.observedDecisionOrder())throw failure(HttpStatus.CONFLICT,"REVIEW_ALREADY_FINALIZED");
            knowledge.apply(decision);reviews.delivered(decision.id(),"ACKNOWLEDGED");return view(identity,sessionId);
        }
        if(session.version()!=input.sessionVersion())throw failure(HttpStatus.CONFLICT,"REVIEW_SESSION_CHANGED");
        var decision=reviews.decideKnowledge(session,actor.id(),input.observedDecisionOrder(),input.outcome());
        knowledge.apply(decision);reviews.delivered(decision.id(),"ACKNOWLEDGED");return view(identity,sessionId);
    });}
    private static void checkScope(KnowledgeService.Target target,ReviewStore.Session session){if(!target.itemId().equals(session.subject()) || !Objects.equals(target.institutionId(),session.parent()) || !Objects.equals(target.branchId(),session.branch()))throw failure(HttpStatus.CONFLICT,"REVIEW_SCOPE_MISMATCH");}
}
