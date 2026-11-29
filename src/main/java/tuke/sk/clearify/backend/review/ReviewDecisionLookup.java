package tuke.sk.clearify.backend.review;

import java.time.Instant;
import java.util.UUID;

public interface ReviewDecisionLookup {
    record Decision(UUID id,UUID sessionId,String kind,UUID targetId,UUID subjectId,UUID institutionId,UUID branchId,
            UUID reviewerId,String outcome,Instant decidedAt,long order,String delivery,long submittedVersion,long previousOrder){}
    Decision decision(UUID id);
    boolean uploadReviewFinalized(UUID revision);
}
