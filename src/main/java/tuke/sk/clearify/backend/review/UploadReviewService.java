package tuke.sk.clearify.backend.review;

import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.knowledge.*;
import tuke.sk.clearify.backend.sources.*;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class UploadReviewService {
    private final ReviewStore reviews;private final SourceService sources;private final SourceStore sourceStore;
    private final InterpretationLookup interpretations;private final UploadInterpretationStore projections;
    private final IdentityAccess identities;private final TransactionTemplate tx;
    public record View(UUID sessionId,long sessionVersion,UUID sourceId,UUID revisionId,UUID interpretationId,
            String interpretation,long latestDecisionOrder,boolean current,ReviewDecisionLookup.Decision decision){
        @Override public String toString(){return "ReviewView[private interpretation withheld]";}
    }
    public record Confirmation(UUID targetId,Long sessionVersion,Long observedDecisionOrder){}
    public record Confirmed(ReviewDecisionLookup.Decision decision,SourceService.Upload upload){}
    public UploadReviewService(ReviewStore reviews,SourceService sources,SourceStore sourceStore,InterpretationLookup interpretations,
            UploadInterpretationStore projections,IdentityAccess identities,TransactionTemplate tx){
        this.reviews=reviews;this.sources=sources;this.sourceStore=sourceStore;this.interpretations=interpretations;
        this.projections=projections;this.identities=identities;this.tx=tx;
    }
    public View open(SessionIdentity identity,UUID target){return tx.execute(status->{
        var interpretation=interpretations.interpretation(target);
        var source=sources.authorize(identity,interpretation.sourceId(),true,false);
        var revision=sourceStore.revision(source.id(),interpretation.revisionId(),true);
        if(!Objects.equals(revision.interpretation(),target) || !"AWAITING_REVIEW".equals(revision.admission()))throw failure(HttpStatus.CONFLICT,"REVIEW_TARGET_NOT_CURRENT");
        var session=reviews.open(target,revision.id(),source.institution(),source.branch());
        return view(identity,session.id());
    });}
    public View view(SessionIdentity identity,UUID id){return tx.execute(status->{
        var snapshot=reviews.session(id,false);var interpretation=interpretations.interpretation(snapshot.target());
        var source=sources.authorize(identity,interpretation.sourceId(),true,false);
        var revision=sourceStore.revision(source.id(),interpretation.revisionId(),true);var session=reviews.session(id,true);
        if(!session.target().equals(snapshot.target()))throw failure(HttpStatus.CONFLICT,"REVIEW_TARGET_CHANGED");
        boolean current="AWAITING_REVIEW".equals(revision.admission()) && !"REMOVED".equals(source.availability())
                && Objects.equals(revision.interpretation(),session.target()) && Objects.equals(revision.admissionVersion(),source.version());
        return new View(id,session.version(),source.id(),revision.id(),interpretation.id(),interpretation.text(),reviews.latestOrder(session.target()),current,reviews.sessionDecision(id).orElse(null));
    });}
    public void requirePending(SessionIdentity identity,UUID id,Long expectedVersion,UUID expectedTarget){
        var view=view(identity,id);
        if(expectedVersion==null || view.sessionVersion()!=expectedVersion || !Objects.equals(view.interpretationId(),expectedTarget)
                || view.decision()!=null || !view.current())throw failure(HttpStatus.CONFLICT,"REVIEW_TARGET_CHANGED");
    }
    public Confirmed confirm(SessionIdentity identity,UUID id,Confirmation input){
        if(input==null || input.targetId()==null || input.sessionVersion()==null || input.observedDecisionOrder()==null
                || input.sessionVersion()<0 || input.observedDecisionOrder()<0)throw failure(HttpStatus.BAD_REQUEST,"REVIEW_TARGET_REQUIRED");
        var decision=tx.execute(status->{
            var snapshot=reviews.session(id,false);var interpretation=interpretations.interpretation(snapshot.target());
            var source=sources.authorize(identity,interpretation.sourceId(),true,false);
            var revision=sourceStore.revision(source.id(),interpretation.revisionId(),true);var session=reviews.session(id,true);
            var actor=identities.requireCurrent(identity);var existing=reviews.sessionDecision(id);
            if(existing.isPresent()){
                var prior=existing.get();
                if(!prior.targetId().equals(input.targetId()) || !prior.reviewerId().equals(actor.id())
                        || prior.submittedVersion()!=input.sessionVersion() || prior.previousOrder()!=input.observedDecisionOrder())
                    throw failure(HttpStatus.CONFLICT,"REVIEW_ALREADY_FINALIZED");
                return prior;
            }
            if(!session.target().equals(input.targetId()) || session.version()!=input.sessionVersion()
                    || !Objects.equals(revision.interpretation(),input.targetId()) || !"AWAITING_REVIEW".equals(revision.admission())
                    || "REMOVED".equals(source.availability()) || !Objects.equals(revision.admissionVersion(),source.version()))
                throw failure(HttpStatus.CONFLICT,"REVIEW_TARGET_CHANGED");
            return reviews.confirm(session,actor.id(),input.observedDecisionOrder());
        });
        // The immutable decision survives failure of the separate source admission transaction.
        try{
            var admitted=sources.admit(identity,decision.id());
            tx.executeWithoutResult(status->{reviews.delivered(decision.id(),"ACKNOWLEDGED");
                projections.reviewed(decision.targetId(),new UploadInterpretationStore.ReviewProjection(decision.id(),decision.order()));
                projections.event("INBOUND","InformationReview",decision.id().toString(),"REVIEW_UPDATE",decision.targetId(),"APPLIED");});
            return new Confirmed(reviews.decision(decision.id()),admitted);
        }catch(ResponseStatusException conflict){
            tx.executeWithoutResult(status->reviews.delivered(decision.id(),"CONFLICT"));throw conflict;
        }
    }
    public SourceService.Original previewOriginal(SessionIdentity identity,UUID id){return tx.execute(status->{
        var snapshot=reviews.session(id,false);var interpretation=interpretations.interpretation(snapshot.target());
        var source=sources.authorize(identity,interpretation.sourceId(),true,false);
        if("INTERNAL".equals(source.visibility()))sources.authorize(identity,source.id(),false,true);
        var revision=sourceStore.revision(source.id(),interpretation.revisionId(),true);
        if(!Objects.equals(revision.interpretation(),interpretation.id()))throw failure(HttpStatus.CONFLICT,"REVIEW_TARGET_CHANGED");
        return new SourceService.Original(revision.material(),revision.mediaType());
    });}
}
