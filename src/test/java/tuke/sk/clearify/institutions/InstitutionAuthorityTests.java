package tuke.sk.clearify.institutions;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tuke.sk.clearify.backend.identity.Account;
import tuke.sk.clearify.backend.institutions.InstitutionAuthority;
import static org.junit.jupiter.api.Assertions.*;

class InstitutionAuthorityTests {
    private Account account(Account.Role role) { return new Account(UUID.randomUUID(),"actor@example.test",role); }
    @Test void ib01a02_onlyPlatformAdminRegistersAnInstitution() {
        assertTrue(InstitutionAuthority.registersInstitution(account(Account.Role.ADMIN)));
        assertFalse(InstitutionAuthority.registersInstitution(account(Account.Role.REPRESENTATIVE)));
        assertFalse(InstitutionAuthority.registersInstitution(account(Account.Role.USER)));
    }
    @Test void ib02a01_mainRepresentativeMaintainsTheirInstitution() {
        var main=account(Account.Role.REPRESENTATIVE);
        assertTrue(InstitutionAuthority.maintainsInstitution(main,main.id()));
    }
    @Test void ib02a02_branchRepresentativeDoesNotMaintainTheParentInstitution() {
        var local=account(Account.Role.REPRESENTATIVE);
        assertFalse(InstitutionAuthority.maintainsInstitution(local,UUID.randomUUID()));
    }
    @Test void ib03a02_localRepresentativeMayMaintainOnlyTheAssignedBranch() {
        var local=account(Account.Role.REPRESENTATIVE);UUID main=UUID.randomUUID();
        assertTrue(InstitutionAuthority.maintainsBranch(local,main,local.id()));
        assertFalse(InstitutionAuthority.maintainsBranch(local,main,UUID.randomUUID()));
        assertFalse(InstitutionAuthority.maintainsBranch(local,main,null));
    }
    @Test void ib04a06_localAssignmentDoesNotPermitDelegation() {
        var local=account(Account.Role.REPRESENTATIVE);
        assertFalse(InstitutionAuthority.mainRepresentative(local,UUID.randomUUID()));
    }
    @Test void ib02a05_accountIdCannotOverrideLossOfRepresentativeRole() {
        var user=account(Account.Role.USER);
        assertFalse(InstitutionAuthority.maintainsInstitution(user,user.id()));
        assertFalse(InstitutionAuthority.maintainsBranch(user,user.id(),user.id()));
    }
}
