package tuke.sk.clearify.backend.institutions;

import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tuke.sk.clearify.backend.identity.SessionIdentity;

@RestController
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class InstitutionController {
    private final InstitutionService service;
    public InstitutionController(InstitutionService service){this.service=service;}
    @GetMapping("/api/institutions") public List<InstitutionService.Institution> list(){return service.institutions();}
    @GetMapping("/api/institutions/{id}") public InstitutionService.Institution get(@PathVariable UUID id){return service.institution(id);}
    @GetMapping("/api/institutions/{id}/branches") public List<InstitutionService.Branch> branches(@PathVariable UUID id){return service.branches(id);}
    @GetMapping("/api/institutions/{id}/branches/{branch}") public InstitutionService.Branch branch(@PathVariable UUID id,@PathVariable UUID branch){return service.branch(id,branch);}
    @GetMapping("/api/me/institution-scopes") public List<InstitutionService.Scope> scopes(@AuthenticationPrincipal SessionIdentity actor){return service.scopes(actor);}
    @PostMapping("/api/institutions") public InstitutionService.Completion create(@AuthenticationPrincipal SessionIdentity actor,@RequestHeader("Idempotency-Key") String key,@RequestBody InstitutionService.Onboard input){return service.create(actor,key,input);}
    @PutMapping("/api/institutions/{id}") public InstitutionService.Institution edit(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID id,@RequestBody InstitutionService.Details input){return service.edit(actor,id,input);}
    @PostMapping("/api/institutions/{id}/branches") public InstitutionService.Branch addBranch(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID id,@RequestBody InstitutionService.BranchDetails input){return service.createBranch(actor,id,input);}
    @PutMapping("/api/institutions/{id}/branches/{branch}") public InstitutionService.Branch editBranch(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID id,@PathVariable UUID branch,@RequestBody InstitutionService.BranchDetails input){return service.editBranch(actor,id,branch,input);}
    @PutMapping("/api/institutions/{id}/branch-assignments") public InstitutionService.Completion assign(@AuthenticationPrincipal SessionIdentity actor,@PathVariable UUID id,@RequestHeader("Idempotency-Key") String key,@RequestBody InstitutionService.Assignment input){return service.assign(actor,id,key,input);}
}
