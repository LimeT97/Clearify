package tuke.sk.clearify.backend.knowledge;

import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tuke.sk.clearify.backend.identity.SessionIdentity;
import tuke.sk.clearify.backend.review.KnowledgeReviewService;

@RestController
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class KnowledgeController {
    private final KnowledgeService knowledge;private final KnowledgeReviewService reviews;
    public KnowledgeController(KnowledgeService knowledge,KnowledgeReviewService reviews){this.knowledge=knowledge;this.reviews=reviews;}
    @ModelAttribute public void preventCaching(jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");}
    public record ReviewRequest(String requestKey){}
    public record PolicyRequest(UUID institutionId,Long version,int months){}
    @PostMapping("/api/institutions/{institution}/knowledge/generate") public List<KnowledgeService.Prepared> generate(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID institution,@RequestBody KnowledgeService.Request input){return knowledge.generate(actor,institution,input);}
    @GetMapping("/api/institutions/{institution}/knowledge/managed") public List<KnowledgeService.Target> managed(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID institution,@RequestParam(required=false) UUID branchId){return knowledge.managed(actor,institution,branchId);}
    @GetMapping("/api/institutions/{institution}/knowledge") public List<KnowledgeService.Published> list(@PathVariable UUID institution,@RequestParam(required=false) UUID branchId){return knowledge.publishedList(institution,branchId);}
    @GetMapping("/api/knowledge/{item}") public KnowledgeService.Published published(@PathVariable UUID item){return knowledge.published(item);}
    @PostMapping("/api/knowledge-revisions/{revision}/reviews") public KnowledgeReviewService.View open(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID revision,@RequestBody ReviewRequest input){return reviews.open(actor,revision,input.requestKey());}
    @GetMapping("/api/knowledge-reviews/{session}") public KnowledgeReviewService.View review(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID session){return reviews.view(actor,session);}
    @PostMapping("/api/knowledge-reviews/{session}/decision") public KnowledgeReviewService.View decide(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID session,@RequestBody KnowledgeReviewService.DecisionInput input){return reviews.decide(actor,session,input);}
    @PutMapping("/api/knowledge/freshness-policy") public KnowledgeService.Policy policy(@AuthenticationPrincipal SessionIdentity actor,@RequestBody PolicyRequest input){return knowledge.setPolicy(actor,input.institutionId(),input.version(),input.months());}
}
