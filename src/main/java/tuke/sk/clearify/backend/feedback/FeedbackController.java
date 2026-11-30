package tuke.sk.clearify.backend.feedback;

import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tuke.sk.clearify.backend.identity.SessionIdentity;

@RestController
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class FeedbackController {
    private final FeedbackService feedback;
    public FeedbackController(FeedbackService feedback){this.feedback=feedback;}
    @ModelAttribute public void preventCaching(jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");}
    public record Direction(tools.jackson.databind.JsonNode direction){
        public Integer value(){
            if(direction==null || !direction.isIntegralNumber() || !direction.canConvertToInt())throw tuke.sk.clearify.backend.identity.IdentityAccess.failure(org.springframework.http.HttpStatus.BAD_REQUEST,"DIRECTION_MUST_BE_MINUS_ONE_OR_ONE");
            int value=direction.asInt();if(value!=1 && value!=-1)throw tuke.sk.clearify.backend.identity.IdentityAccess.failure(org.springframework.http.HttpStatus.BAD_REQUEST,"DIRECTION_MUST_BE_MINUS_ONE_OR_ONE");return value;
        }
    }
    public record Written(UUID revisionId,UUID requestKey,String body){}
    public record ReportInput(String targetKind,UUID targetId,UUID revisionId,String reason){}
    @PutMapping("/api/feedback/{kind}/{target}/rating") public FeedbackService.Summary rate(@AuthenticationPrincipal SessionIdentity actor,@PathVariable String kind,@PathVariable UUID target,@RequestBody Direction input){return feedback.rate(actor,kind,target,input.value());}
    @GetMapping("/api/feedback/{kind}/{target}/rating") public FeedbackService.Summary rating(@AuthenticationPrincipal SessionIdentity actor,@PathVariable String kind,@PathVariable UUID target){return feedback.summary(actor,kind,target);}
    @PostMapping("/api/procedures/{procedure}/reviews") public FeedbackService.Review submit(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID procedure,@RequestBody Written input){return feedback.submitReview(actor,procedure,input.revisionId(),input.requestKey(),input.body());}
    @GetMapping("/api/procedures/{procedure}/reviews") public List<FeedbackService.Review> reviews(@PathVariable UUID procedure){return feedback.reviews(procedure);}
    @PutMapping("/api/written-reviews/{review}/vote") public FeedbackService.Review vote(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID review,@RequestBody Direction input){return feedback.vote(actor,review,input.value());}
    @PostMapping("/api/content-reports") public FeedbackService.Report report(@AuthenticationPrincipal SessionIdentity actor,@RequestBody ReportInput input){return feedback.report(actor,input.targetKind(),input.targetId(),input.revisionId(),input.reason());}
    @GetMapping("/api/institutions/{institution}/reports") public List<FeedbackService.Report> reports(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID institution,@RequestParam(required=false) UUID branchId){return feedback.reports(actor,institution,branchId);}
}
