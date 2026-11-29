package tuke.sk.clearify.backend.identity;

import java.sql.*;
import java.time.Clock;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tuke.sk.clearify.backend.identity.*;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

/** IA-02 account resolution. Account commit is independent of the later IB assignment commit. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class RepresentativeProvisioning {
    private final JdbcClient jdbc;private final TransactionTemplate tx;private final IdentityAccess identities;
    private final PasswordEncoder passwords;private final Clock clock;
    public RepresentativeProvisioning(JdbcClient jdbc,TransactionTemplate tx,IdentityAccess identities,PasswordEncoder passwords,Clock clock){this.jdbc=jdbc;this.tx=tx;this.identities=identities;this.passwords=passwords;this.clock=clock;}

    public UUID resolve(SessionIdentity identity,UUID operation,UUID claim,UUID correlation,String fingerprint,String email,String initialPassword){
        String key=IdentityAccess.emailKey(email);
        return tx.execute(status->{
            var actor=identities.requireCurrent(identity);
            var scope=jdbc.sql("SELECT operation_kind,institution_id FROM institutions.institution_operation WHERE id=:id AND actor_account_ref=:actor AND claim_token=:claim AND provisioning_correlation=:correlation AND input_fingerprint=:fingerprint AND lease_until>:now FOR UPDATE")
                    .param("id",operation).param("actor",actor.id()).param("claim",claim).param("correlation",correlation).param("fingerprint",fingerprint).param("now",Timestamp.from(clock.instant()))
                    .query((rs,n)->new Scope(rs.getString("operation_kind"),rs.getObject("institution_id",UUID.class))).optional()
                    .orElseThrow(()->failure(HttpStatus.CONFLICT,"INVALID_PROVISIONING_INTENT"));
            if("CREATE_INSTITUTION".equals(scope.kind())){if(actor.role()!=Account.Role.ADMIN)throw failure(HttpStatus.FORBIDDEN,"ADMIN_REQUIRED");}
            else {
                if(actor.role()!=Account.Role.REPRESENTATIVE || !jdbc.sql("SELECT EXISTS(SELECT 1 FROM institutions.institution WHERE id=:id AND main_representative_account_ref=:actor)")
                        .param("id",scope.institution()).param("actor",actor.id()).query(Boolean.class).single())throw failure(HttpStatus.FORBIDDEN,"MAIN_REPRESENTATIVE_REQUIRED");
            }
            jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:email,0))").param("email",key).query(rs->{rs.next();return true;});
            String intent=IdentityAccess.digest(fingerprint+"|"+key);
            var prior=jdbc.sql("SELECT account_id,request_fingerprint FROM identity_access.representative_provisioning WHERE provisioning_correlation=:correlation")
                    .param("correlation",correlation).query((rs,n)->new Resolution(rs.getObject("account_id",UUID.class),rs.getString("request_fingerprint"))).optional();
            if(prior.isPresent()){
                if(!prior.get().fingerprint().equals(intent))throw failure(HttpStatus.CONFLICT,"PROVISIONING_CONFLICT");
                requireEligible(prior.get().id());return prior.get().id();
            }
            var existing=jdbc.sql("SELECT id,role FROM identity_access.account WHERE email_key=:email FOR SHARE").param("email",key)
                    .query((rs,n)->new Candidate(rs.getObject("id",UUID.class),rs.getString("role"))).optional();
            UUID id;
            if(existing.isPresent()){
                if(!"REPRESENTATIVE".equals(existing.get().role()))throw failure(HttpStatus.CONFLICT,"ACCOUNT_ROLE_CONFLICT");
                id=existing.get().id();
            }else{
                if(initialPassword==null || initialPassword.isBlank() || initialPassword.length()>1024)throw failure(HttpStatus.BAD_REQUEST,"INITIAL_PASSWORD_REQUIRED");
                id=UUID.randomUUID();
                jdbc.sql("INSERT INTO identity_access.account(id,email_key,role,password_verifier,created_at) VALUES(:id,:email,'REPRESENTATIVE',:password,:now)")
                        .param("id",id).param("email",key).param("password",passwords.encode(initialPassword)).param("now",Timestamp.from(clock.instant())).update();
            }
            jdbc.sql("INSERT INTO identity_access.representative_provisioning(provisioning_correlation,account_id,request_fingerprint,resolved_at) VALUES(:correlation,:account,:fingerprint,:now)")
                    .param("correlation",correlation).param("account",id).param("fingerprint",intent).param("now",Timestamp.from(clock.instant())).update();
            return id;
        });
    }
    public void requireEligible(UUID id){
        String role=jdbc.sql("SELECT role FROM identity_access.account WHERE id=:id FOR SHARE").param("id",id).query(String.class).optional().orElseThrow(()->failure(HttpStatus.CONFLICT,"REPRESENTATIVE_MISSING"));
        if(!"REPRESENTATIVE".equals(role))throw failure(HttpStatus.CONFLICT,"ACCOUNT_ROLE_CONFLICT");
    }
    private record Scope(String kind,UUID institution){}
    private record Resolution(UUID id,String fingerprint){}
    private record Candidate(UUID id,String role){}
}
