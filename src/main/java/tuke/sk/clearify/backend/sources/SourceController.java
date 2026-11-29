package tuke.sk.clearify.backend.sources;

import java.io.IOException;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tuke.sk.clearify.backend.identity.SessionIdentity;
import tuke.sk.clearify.backend.knowledge.UploadPreparationService;
import tuke.sk.clearify.backend.review.UploadReviewService;

@RestController
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class SourceController {
    private final SourceService sources;private final UploadPreparationService preparation;
    private final UploadReviewService reviews;private final ManualCaptureService manual;private final SourceDiscoveryService discovery;
    public SourceController(SourceService sources,UploadPreparationService preparation,UploadReviewService reviews,ManualCaptureService manual,SourceDiscoveryService discovery){this.sources=sources;this.preparation=preparation;this.reviews=reviews;this.manual=manual;this.discovery=discovery;}
    public record Link(String name,UUID branchId,String url){}
    public record Version(Long version){}
    @PostMapping(value="/api/institutions/{institution}/sources/files",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public UploadPreparationService.Prepared upload(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID institution,
            @RequestParam(required=false) UUID branchId,@RequestParam String name,@RequestParam(defaultValue="false") boolean internal,
            @RequestParam(defaultValue="false") boolean custom,@RequestParam MultipartFile file)throws IOException{
        var staged=sources.stage(actor,institution,branchId,name,file.getOriginalFilename(),file.getBytes(),internal,custom);
        return preparation.prepare(actor,staged.sourceId(),staged.revisionId(),null);
    }
    @PostMapping(value="/api/sources/{source}/replacements",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public UploadPreparationService.Prepared replace(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source,
            @RequestParam Long version,@RequestParam(defaultValue="false") boolean custom,@RequestParam MultipartFile file)throws IOException{
        var staged=sources.replace(actor,source,version,file.getOriginalFilename(),file.getBytes(),custom);
        return preparation.prepare(actor,source,staged.revisionId(),null);
    }
    @PostMapping("/api/sources/{source}/revisions/{revision}/prepare")
    public UploadPreparationService.Prepared prepare(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source,@PathVariable UUID revision){return preparation.prepare(actor,source,revision,null);}
    @PostMapping("/api/sources/{source}/revisions/{revision}/clarify")
    public UploadPreparationService.Prepared clarify(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source,@PathVariable UUID revision,@RequestBody UploadPreparationService.Clarification input){return preparation.prepare(actor,source,revision,input);}
    @GetMapping("/api/source-reviews/{session}") public UploadReviewService.View review(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID session){return reviews.view(actor,session);}
    @PostMapping("/api/source-reviews/{session}/confirm") public UploadReviewService.Confirmed confirm(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID session,@RequestBody UploadReviewService.Confirmation input){return reviews.confirm(actor,session,input);}
    @GetMapping("/api/source-reviews/{session}/original") public ResponseEntity<byte[]> preview(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID session){return originalResponse(reviews.previewOriginal(actor,session));}
    @PostMapping("/api/institutions/{institution}/sources/discover") public SourceDiscoveryService.Result discover(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID institution,@RequestBody SourceDiscoveryService.Search input){return discovery.discover(actor,institution,input);}
    @PostMapping("/api/institutions/{institution}/sources/links") public SourceStore.Source link(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID institution,@RequestBody Link input){return sources.addLink(actor,institution,input.branchId(),input.name(),input.url());}
    @GetMapping("/api/institutions/{institution}/sources") public List<SourceService.ManagedSource> list(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID institution,@RequestParam(required=false) UUID branchId){return sources.managedList(actor,institution,branchId);}
    @GetMapping("/api/sources/{source}") public SourceService.ManagedSource managed(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source){return sources.managed(actor,source);}
    @PostMapping("/api/sources/{source}/refresh") public SourceService.Refresh refresh(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source,@RequestBody Version input){return sources.refresh(actor,source,input.version());}
    @PostMapping("/api/sources/{source}/remove") public Map<String,Long> remove(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source,@RequestBody Version input){return Map.of("version",sources.remove(actor,source,input.version()));}
    @GetMapping("/api/sources/{source}/revisions/{revision}/attribution") public Map<String,Object> attribution(@PathVariable UUID source,@PathVariable UUID revision){return sources.attribution(source,revision);}
    @GetMapping("/api/sources/{source}/revisions/{revision}/original") public ResponseEntity<byte[]> original(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source,@PathVariable UUID revision){return originalResponse(sources.original(actor,source,revision));}
    @GetMapping("/api/public-sources/{source}/revisions/{revision}/original") public ResponseEntity<byte[]> publicOriginal(@PathVariable UUID source,@PathVariable UUID revision){return originalResponse(sources.publicOriginal(source,revision));}
    @PostMapping("/api/sources/{source}/manual-session") public ManualCaptureService.Handoff begin(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID source,@RequestBody Version input){return manual.begin(actor,source,input.version());}
    @PostMapping("/api/manual-source-sessions/{handle}/capture") public SourceService.Refresh capture(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID handle){return manual.capture(actor,handle);}
    @DeleteMapping("/api/manual-source-sessions/{handle}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID handle){manual.cancel(actor,handle);}
    private ResponseEntity<byte[]> originalResponse(SourceService.Original original){
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(original.mediaType())).cacheControl(CacheControl.noStore())
                .header("Content-Disposition","inline").header("X-Content-Type-Options","nosniff")
                .header("Content-Security-Policy","sandbox; default-src 'none'; frame-ancestors 'self'").body(original.bytes());
    }
}
