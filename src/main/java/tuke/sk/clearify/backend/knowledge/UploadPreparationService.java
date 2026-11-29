package tuke.sk.clearify.backend.knowledge;

import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tuke.sk.clearify.backend.identity.*;
import tuke.sk.clearify.backend.integration.IntegrationFailure;
import tuke.sk.clearify.backend.sources.*;
import tuke.sk.clearify.backend.review.UploadReviewService;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class UploadPreparationService {
    private final SourceService sources;private final DocumentExtractor extractor;private final UploadInterpreter interpreter;
    private final UploadInterpretationStore interpretations;private final UploadReviewService reviews;
    private final IdentityAccess identities;private final TransactionTemplate tx;
    public record Prepared(SourceService.Upload upload,UploadReviewService.View review,String limitation){}
    public record Clarification(UUID sessionId,Long sessionVersion,UUID interpretationId,String text){}
    public UploadPreparationService(SourceService sources,DocumentExtractor extractor,UploadInterpreter interpreter,
            UploadInterpretationStore interpretations,UploadReviewService reviews,IdentityAccess identities,TransactionTemplate tx){
        this.sources=sources;this.extractor=extractor;this.interpreter=interpreter;this.interpretations=interpretations;
        this.reviews=reviews;this.identities=identities;this.tx=tx;
    }
    public Prepared prepare(SessionIdentity identity,UUID source,UUID revision,Clarification correction){
        var snapshot=sources.preparation(identity,source,revision);
        UUID change=sources.preparationChange(identity,source,revision);
        if(correction!=null){
            if(correction.text()==null || correction.text().isBlank() || correction.text().length()>4000)
                throw failure(HttpStatus.BAD_REQUEST,"INVALID_CLARIFICATION");
            reviews.requirePending(identity,correction.sessionId(),correction.sessionVersion(),correction.interpretationId());
            if(!Objects.equals(snapshot.revision().interpretation(),correction.interpretationId()))throw failure(HttpStatus.CONFLICT,"CURRENT_INTERPRETATION_CHANGED");
        }
        if(snapshot.revision().interpretation()!=null && correction==null){
            UUID current=snapshot.revision().interpretation();
            tx.executeWithoutResult(status->{interpretations.delivered("Sources",current+":register");interpretations.event("OUTBOUND","InformationReview",current+":review","REVIEW_REQUEST",current,"PENDING");});
            var review=reviews.open(identity,current);
            tx.executeWithoutResult(status->{interpretations.delivered("InformationReview",current+":review");interpretations.appliedSourceChange(change);});
            return result(snapshot,review,null);
        }
        tx.executeWithoutResult(status->{
            sources.preparation(identity,source,revision);
            interpretations.event("INBOUND","Sources",change.toString(),"SOURCE_CHANGE",null,"PENDING");
            sources.acknowledgePreparationReceipt(identity,source,revision);
        });
        String extracted=snapshot.extracted();
        if(extracted==null){
            var result=extractor.extract(snapshot.revision().material(),filename(snapshot.revision().mediaType()));
            sources.processed(identity,snapshot,result);
            if(!result.usable())return result(snapshot,null,result.limitation());
            extracted=result.text();
        }
        String text;
        try{text=interpreter.interpret(extracted,correction==null?null:interpretations.interpretation(correction.interpretationId()).text(),correction==null?null:correction.text());}
        catch(IntegrationFailure failed){return result(snapshot,null,failed.code());}
        if(text==null || text.isBlank() || text.length()>32000)return result(snapshot,null,"INVALID_INTERPRETATION");
        final String complete=text;
        var target=tx.execute(status->{
            var current=sources.preparation(identity,source,revision);
            if(current.source().version()!=snapshot.source().version() || !Objects.equals(current.revision().interpretation(),snapshot.revision().interpretation()))throw failure(HttpStatus.CONFLICT,"CURRENT_INTERPRETATION_CHANGED");
            if(correction!=null)reviews.requirePending(identity,correction.sessionId(),correction.sessionVersion(),correction.interpretationId());
            return interpretations.create(source,revision,snapshot.source().version(),identities.requireCurrent(identity).id(),complete,snapshot.revision().interpretation());
        });
        sources.registerInterpretation(identity,source,revision,snapshot.source().version(),snapshot.revision().interpretation(),target.id());
        tx.executeWithoutResult(status->{interpretations.delivered("Sources",target.id()+":register");interpretations.event("OUTBOUND","InformationReview",target.id()+":review","REVIEW_REQUEST",target.id(),"PENDING");});
        var review=reviews.open(identity,target.id());
        tx.executeWithoutResult(status->{interpretations.delivered("InformationReview",target.id()+":review");
            interpretations.appliedSourceChange(change);});
        return result(snapshot,review,null);
    }
    private Prepared result(SourceService.Preparation snapshot,UploadReviewService.View review,String limitation){
        return new Prepared(new SourceService.Upload(snapshot.source().id(),snapshot.revision().id(),snapshot.source().version(),limitation==null?"AWAITING_REVIEW":"REVIEW_PREPARATION_FAILED"),review,limitation);
    }
    private String filename(String media){return switch(media){case "application/pdf"->"document.pdf";case "application/vnd.openxmlformats-officedocument.wordprocessingml.document"->"document.docx";default->"document.txt";};}
}
