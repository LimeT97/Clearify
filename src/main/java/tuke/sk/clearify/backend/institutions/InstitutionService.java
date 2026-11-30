package tuke.sk.clearify.backend.institutions;

import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tuke.sk.clearify.backend.identity.*;
import tools.jackson.databind.json.JsonMapper;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

/** IB-01 through IB-05. Organizational records never carry sourced contacts or approvals. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class InstitutionService {
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final IdentityAccess identities;
    private final RepresentativeProvisioning provisioning;
    private final Clock clock;
    private final JsonMapper json=JsonMapper.builder().build();
    public InstitutionService(JdbcClient jdbc,TransactionTemplate tx,IdentityAccess identities,
            RepresentativeProvisioning provisioning,Clock clock) {
        this.jdbc=jdbc;this.tx=tx;this.identities=identities;this.provisioning=provisioning;this.clock=clock;
    }
    public record Institution(UUID id,String name,String location,long version) {}
    public record Branch(UUID id,UUID institutionId,String designation,String location,long version) {}
    public record Scope(UUID institutionId,boolean main,List<UUID> branchIds) {}
    public record Onboard(String name,String location,String representativeEmail,String initialPassword) {
        @Override public String toString(){return "Onboard[credentials redacted]";}
    }
    public record Details(String name,String location,Long version) {}
    public record BranchDetails(String designation,String location,Long version) {}
    public record SelectedBranch(UUID id,Long version) {}
    public record Assignment(List<SelectedBranch> branches,String representativeEmail,String initialPassword) {
        @Override public String toString(){return "Assignment[credentials redacted]";}
    }
    public record Completion(UUID operationId,UUID institutionId) {}
    private record Managed(Institution view,UUID main) {}
    private record Operation(UUID id,String kind,String fingerprint,String state,UUID correlation,UUID account,
            UUID institution,UUID claim,Instant lease) {}

    public List<Institution> institutions() {
        return jdbc.sql("SELECT id,name,location_text,version FROM institutions.institution ORDER BY name,id")
                .query((rs,n)->institution(rs)).list();
    }
    public Institution institution(UUID id) { return managed(id,false).view(); }
    public List<Branch> branches(UUID institution) {
        institution(institution);
        return jdbc.sql("SELECT * FROM institutions.branch WHERE institution_id=:parent ORDER BY designation,id")
                .param("parent",institution).query((rs,n)->branch(rs)).list();
    }
    public Branch branch(UUID institution,UUID id) {
        var found=jdbc.sql("SELECT * FROM institutions.branch WHERE id=:id").param("id",id)
                .query((rs,n)->branch(rs)).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"BRANCH_MISSING"));
        if (!found.institutionId().equals(institution)) throw failure(HttpStatus.CONFLICT,"BRANCH_PARENT_MISMATCH");
        return found;
    }
    public List<Scope> scopes(SessionIdentity identity) {
        return tx.execute(status->{
            var actor=identities.requireCurrent(identity);
            if (actor.role()==Account.Role.ADMIN)
                return institutions().stream().map(i->new Scope(i.id(),false,branches(i.id()).stream().map(Branch::id).toList())).toList();
            if (actor.role()!=Account.Role.REPRESENTATIVE) return List.of();
            return jdbc.sql("SELECT i.id,i.main_representative_account_ref=:actor AS is_main FROM institutions.institution i WHERE i.main_representative_account_ref=:actor OR EXISTS (SELECT 1 FROM institutions.branch b JOIN institutions.branch_representative_assignment a ON a.branch_id=b.id WHERE b.institution_id=i.id AND a.account_ref=:actor) ORDER BY i.id")
                    .param("actor",actor.id()).query((rs,n)->{
                        UUID id=rs.getObject("id",UUID.class);boolean main=rs.getBoolean("is_main");
                        var ids=jdbc.sql("SELECT b.id FROM institutions.branch b LEFT JOIN institutions.branch_representative_assignment a ON a.branch_id=b.id WHERE b.institution_id=:parent AND (:main OR a.account_ref=:actor) ORDER BY b.id")
                                .param("parent",id).param("main",main).param("actor",actor.id()).query(UUID.class).list();
                        return new Scope(id,main,ids);
                    }).list();
        });
    }

    public Completion create(SessionIdentity identity,String key,Onboard input) {
        String name=required(input.name(),200),location=location(input.location());
        String email=IdentityAccess.emailKey(input.representativeEmail());
        String fingerprint=fingerprint(List.of("CREATE_INSTITUTION",name,location==null?"":location,email));
        Operation operation=claim(identity,key,"CREATE_INSTITUTION",fingerprint,null,true);
        if ("SUCCEEDED".equals(operation.state())) return new Completion(operation.id(),operation.institution());
        try {
            UUID account=provisioning.resolve(identity,operation.id(),operation.claim(),operation.correlation(),fingerprint,email,input.initialPassword());
            ready(operation,account);
            return tx.execute(status->{
                var actor=identities.requireCurrent(identity);requireAdmin(actor);
                var current=lockedOperation(operation.id());checkClaim(current,operation);
                provisioning.requireEligible(account);
                UUID id=UUID.randomUUID();
                jdbc.sql("INSERT INTO institutions.institution(id,name,location_text,main_representative_account_ref) VALUES(:id,:name,:location,:account)")
                        .param("id",id).param("name",name).param("location",location,Types.VARCHAR).param("account",account).update();
                completed(current,id);
                return new Completion(current.id(),id);
            });
        } catch (RuntimeException error) { recover(operation);throw error; }
    }

    public Institution edit(SessionIdentity identity,UUID id,Details input) {
        String name=required(input.name(),200),location=location(input.location());expected(input.version());
        return tx.execute(status->{
            var actor=identities.requireCurrent(identity);var record=managed(id,true);
            if (!InstitutionAuthority.maintainsInstitution(actor,record.main())) throw failure(HttpStatus.FORBIDDEN,"MAIN_REPRESENTATIVE_REQUIRED");
            version(record.view().version(),input.version());
            jdbc.sql("UPDATE institutions.institution SET name=:name,location_text=:location,version=version+1 WHERE id=:id")
                    .param("id",id).param("name",name).param("location",location,Types.VARCHAR).update();
            return institution(id);
        });
    }
    public Branch createBranch(SessionIdentity identity,UUID parent,BranchDetails input) {
        String name=required(input.designation(),200),location=location(input.location());
        return tx.execute(status->{
            var actor=identities.requireCurrent(identity);requireMain(actor,managed(parent,true));
            UUID id=UUID.randomUUID();
            jdbc.sql("INSERT INTO institutions.branch(id,institution_id,designation,location_text) VALUES(:id,:parent,:name,:location)")
                    .param("id",id).param("parent",parent).param("name",name).param("location",location,Types.VARCHAR).update();
            return branch(parent,id);
        });
    }
    public Branch editBranch(SessionIdentity identity,UUID parent,UUID id,BranchDetails input) {
        String name=required(input.designation(),200),location=location(input.location());expected(input.version());
        return tx.execute(status->{
            var actor=identities.requireCurrent(identity);var organization=managed(parent,true);var current=lockBranch(parent,id);
            UUID localAccount=jdbc.sql("SELECT account_ref FROM institutions.branch_representative_assignment WHERE branch_id=:branch")
                    .param("branch",id).query(UUID.class).optional().orElse(null);
            if (!InstitutionAuthority.maintainsBranch(actor,organization.main(),localAccount))
                throw failure(HttpStatus.FORBIDDEN,"BRANCH_SCOPE_DENIED");
            version(current.version(),input.version());
            jdbc.sql("UPDATE institutions.branch SET designation=:name,location_text=:location,version=version+1 WHERE id=:id")
                    .param("id",id).param("name",name).param("location",location,Types.VARCHAR).update();
            return branch(parent,id);
        });
    }

    public Completion assign(SessionIdentity identity,UUID parent,String key,Assignment input) {
        if (input.branches()==null || input.branches().isEmpty() || input.branches().size()>100)
            throw failure(HttpStatus.BAD_REQUEST,"INVALID_BRANCH_SELECTION");
        var selected=new ArrayList<>(input.branches());
        if (selected.stream().anyMatch(b->b==null || b.id()==null || b.version()==null || b.version()<0)
                || selected.stream().map(SelectedBranch::id).distinct().count()!=selected.size())
            throw failure(HttpStatus.BAD_REQUEST,"INVALID_BRANCH_SELECTION");
        selected.sort(Comparator.comparing(b->b.id().toString()));
        String email=input.representativeEmail()==null?null:IdentityAccess.emailKey(input.representativeEmail());
        String fingerprint=fingerprint(List.of("CHANGE_BRANCH_ASSIGNMENTS",parent,selected,email==null?"REMOVE":email));
        var operation=claim(identity,key,"CHANGE_BRANCH_ASSIGNMENTS",fingerprint,parent,email!=null);
        if ("SUCCEEDED".equals(operation.state())) return new Completion(operation.id(),parent);
        try {
            // Validate actual membership before provisioning, then recheck under final branch locks.
            selected.forEach(b->branch(parent,b.id()));
            UUID account=email==null?null:provisioning.resolve(identity,operation.id(),operation.claim(),operation.correlation(),fingerprint,email,input.initialPassword());
            if (account!=null) ready(operation,account);
            return tx.execute(status->{
                var actor=identities.requireCurrent(identity);var current=lockedOperation(operation.id());checkClaim(current,operation);
                requireMain(actor,managed(parent,true));if(account!=null) provisioning.requireEligible(account);
                for(var item:selected){var branch=lockBranch(parent,item.id());version(branch.version(),item.version());}
                for(var item:selected){
                    var old=jdbc.sql("SELECT account_ref FROM institutions.branch_representative_assignment WHERE branch_id=:id")
                            .param("id",item.id()).query(UUID.class).optional();
                    if (Objects.equals(old.orElse(null),account)) continue;
                    if (account==null) jdbc.sql("DELETE FROM institutions.branch_representative_assignment WHERE branch_id=:id").param("id",item.id()).update();
                    else jdbc.sql("INSERT INTO institutions.branch_representative_assignment(branch_id,account_ref) VALUES(:id,:account) ON CONFLICT(branch_id) DO UPDATE SET account_ref=EXCLUDED.account_ref")
                            .param("id",item.id()).param("account",account).update();
                    jdbc.sql("UPDATE institutions.branch SET version=version+1 WHERE id=:id").param("id",item.id()).update();
                }
                completed(current,parent);return new Completion(current.id(),parent);
            });
        } catch(RuntimeException error){recover(operation);throw error;}
    }

    /** Coherent public content projection; grants no management or source-original access. */
    public void lockContentRead(UUID parent,UUID branch){managed(parent,true);if(branch!=null)lockBranch(parent,branch);}

    /** Consuming content domains call this in their write transaction before touching content rows. */
    public void requireContentManager(Account actor,UUID parent,UUID branch) {
        var institution=managed(parent,true);
        if(branch!=null) lockBranch(parent,branch);
        if(actor.role()==Account.Role.ADMIN || isMain(actor,institution)) return;
        if(actor.role()==Account.Role.REPRESENTATIVE && branch!=null && jdbc.sql("SELECT EXISTS(SELECT 1 FROM institutions.branch_representative_assignment WHERE branch_id=:id AND account_ref=:actor)")
                .param("id",branch).param("actor",actor.id()).query(Boolean.class).single()) return;
        throw failure(HttpStatus.FORBIDDEN,"INSTITUTION_SCOPE_DENIED");
    }

    /** Eligible inherited institutional material is readable by its branch representatives. */
    public void requireContentReader(Account actor,UUID parent,UUID branch,boolean representativeOnly) {
        var organization=managed(parent,true);
        if(branch!=null)lockBranch(parent,branch);
        if(!representativeOnly && actor.role()==Account.Role.ADMIN)return;
        if(actor.role()!=Account.Role.REPRESENTATIVE)throw failure(HttpStatus.FORBIDDEN,"SOURCE_SCOPE_DENIED");
        if(isMain(actor,organization))return;
        boolean local=jdbc.sql("SELECT EXISTS(SELECT 1 FROM institutions.branch b JOIN institutions.branch_representative_assignment a ON a.branch_id=b.id WHERE b.institution_id=:parent AND a.account_ref=:actor AND (:allBranches OR b.id=:branch))")
                .param("parent",parent).param("actor",actor.id()).param("allBranches",branch==null).param("branch",branch,Types.OTHER).query(Boolean.class).single();
        if(!local)throw failure(HttpStatus.FORBIDDEN,"SOURCE_SCOPE_DENIED");
    }

    private Operation claim(SessionIdentity identity,String key,String kind,String fingerprint,UUID parent,boolean needsAccount) {
        required(key,128);
        return tx.execute(status->{
            var actor=identities.requireCurrent(identity);
            if(parent==null) requireAdmin(actor);
            else requireMain(actor,managed(parent,false));
            UUID id=UUID.randomUUID(),correlation=needsAccount?UUID.randomUUID():null;
            jdbc.sql("INSERT INTO institutions.institution_operation(id,actor_account_ref,request_key,operation_kind,input_fingerprint,progress_state,provisioning_correlation,institution_id,updated_at) VALUES(:id,:actor,:key,:kind,:fingerprint,'PENDING',:correlation,:parent,:now) ON CONFLICT(actor_account_ref,request_key) DO NOTHING")
                    .param("id",id).param("actor",actor.id()).param("key",key).param("kind",kind).param("fingerprint",fingerprint)
                    .param("correlation",correlation,Types.OTHER).param("parent",parent,Types.OTHER).param("now",Timestamp.from(clock.instant())).update();
            var current=jdbc.sql("SELECT * FROM institutions.institution_operation WHERE actor_account_ref=:actor AND request_key=:key FOR UPDATE")
                    .param("actor",actor.id()).param("key",key).query((rs,n)->operation(rs)).single();
            if (!kind.equals(current.kind()) || !fingerprint.equals(current.fingerprint())) throw failure(HttpStatus.CONFLICT,"REQUEST_KEY_CONFLICT");
            if ("SUCCEEDED".equals(current.state())) return current;
            if(current.claim()!=null && current.lease().isAfter(clock.instant())) throw failure(HttpStatus.CONFLICT,"OPERATION_PENDING");
            UUID token=UUID.randomUUID();Instant until=clock.instant().plusSeconds(30);
            jdbc.sql("UPDATE institutions.institution_operation SET claim_token=:claim,lease_until=:lease,updated_at=:now WHERE id=:id")
                    .param("claim",token).param("lease",Timestamp.from(until)).param("now",Timestamp.from(clock.instant())).param("id",current.id()).update();
            return new Operation(current.id(),kind,fingerprint,current.state(),current.correlation(),current.account(),current.institution(),token,until);
        });
    }
    private void ready(Operation operation,UUID account) {
        tx.executeWithoutResult(status->{var current=lockedOperation(operation.id());checkClaim(current,operation);
            jdbc.sql("UPDATE institutions.institution_operation SET resolved_account_ref=:account,progress_state='ACCOUNT_READY',updated_at=:now WHERE id=:id")
                    .param("account",account).param("now",Timestamp.from(clock.instant())).param("id",operation.id()).update();});
    }
    private void recover(Operation operation) {
        tx.executeWithoutResult(status->jdbc.sql("UPDATE institutions.institution_operation SET progress_state='RECOVERY_REQUIRED',claim_token=NULL,lease_until=NULL,updated_at=:now WHERE id=:id AND claim_token=:claim AND progress_state<>'SUCCEEDED'")
                .param("now",Timestamp.from(clock.instant())).param("id",operation.id()).param("claim",operation.claim()).update());
    }
    private void completed(Operation operation,UUID institution) {
        jdbc.sql("UPDATE institutions.institution_operation SET progress_state='SUCCEEDED',institution_id=:parent,claim_token=NULL,lease_until=NULL,updated_at=:now WHERE id=:id")
                .param("parent",institution).param("now",Timestamp.from(clock.instant())).param("id",operation.id()).update();
    }
    private Operation lockedOperation(UUID id){return jdbc.sql("SELECT * FROM institutions.institution_operation WHERE id=:id FOR UPDATE").param("id",id).query((rs,n)->operation(rs)).single();}
    private void checkClaim(Operation current,Operation claimed){if(!Objects.equals(current.claim(),claimed.claim()) || !current.lease().isAfter(clock.instant()))throw failure(HttpStatus.CONFLICT,"OPERATION_CLAIM_EXPIRED");}
    private Managed managed(UUID id,boolean lock){return jdbc.sql("SELECT * FROM institutions.institution WHERE id=:id"+(lock?" FOR UPDATE":"")).param("id",id).query((rs,n)->new Managed(institution(rs),rs.getObject("main_representative_account_ref",UUID.class))).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"INSTITUTION_MISSING"));}
    private Branch lockBranch(UUID parent,UUID id){var value=jdbc.sql("SELECT * FROM institutions.branch WHERE id=:id FOR UPDATE").param("id",id).query((rs,n)->branch(rs)).optional().orElseThrow(()->failure(HttpStatus.NOT_FOUND,"BRANCH_MISSING"));if(!value.institutionId().equals(parent))throw failure(HttpStatus.CONFLICT,"BRANCH_PARENT_MISMATCH");return value;}
    private static boolean isMain(Account actor,Managed institution){return InstitutionAuthority.mainRepresentative(actor,institution.main());}
    private static void requireMain(Account actor,Managed institution){if(!isMain(actor,institution))throw failure(HttpStatus.FORBIDDEN,"MAIN_REPRESENTATIVE_REQUIRED");}
    private static void requireAdmin(Account actor){if(!InstitutionAuthority.registersInstitution(actor))throw failure(HttpStatus.FORBIDDEN,"ADMIN_REQUIRED");}
    private static void expected(Long version){if(version==null || version<0)throw failure(HttpStatus.BAD_REQUEST,"EXPECTED_VERSION_REQUIRED");}
    private static void version(long current,long submitted){if(current!=submitted)throw failure(HttpStatus.CONFLICT,"STALE_REVISION");}
    private static String required(String value,int max){if(value==null || value.isBlank() || value.length()>max)throw failure(HttpStatus.BAD_REQUEST,"INVALID_DETAILS");return value.strip();}
    private static String location(String value){if(value==null || value.isBlank())return null;if(value.length()>1000)throw failure(HttpStatus.BAD_REQUEST,"INVALID_LOCATION");return value.strip();}
    private String fingerprint(Object input){return IdentityAccess.digest(json.writeValueAsString(input));}
    private static Institution institution(ResultSet rs)throws SQLException{return new Institution(rs.getObject("id",UUID.class),rs.getString("name"),rs.getString("location_text"),rs.getLong("version"));}
    private static Branch branch(ResultSet rs)throws SQLException{return new Branch(rs.getObject("id",UUID.class),rs.getObject("institution_id",UUID.class),rs.getString("designation"),rs.getString("location_text"),rs.getLong("version"));}
    private static Operation operation(ResultSet rs)throws SQLException{return new Operation(rs.getObject("id",UUID.class),rs.getString("operation_kind"),rs.getString("input_fingerprint"),rs.getString("progress_state"),rs.getObject("provisioning_correlation",UUID.class),rs.getObject("resolved_account_ref",UUID.class),rs.getObject("institution_id",UUID.class),rs.getObject("claim_token",UUID.class),rs.getTimestamp("lease_until")==null?null:rs.getTimestamp("lease_until").toInstant());}
}
