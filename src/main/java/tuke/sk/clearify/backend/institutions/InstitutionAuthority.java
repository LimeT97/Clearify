package tuke.sk.clearify.backend.institutions;

import java.util.UUID;
import tuke.sk.clearify.backend.identity.Account;

/** Organizational authority defined by IB-R01, IB-R06 and IB-R12/R13/R19. */
public final class InstitutionAuthority {
    private InstitutionAuthority() {}
    public static boolean registersInstitution(Account actor) { return actor.role()==Account.Role.ADMIN; }
    public static boolean mainRepresentative(Account actor,UUID mainAccount) {
        return actor.role()==Account.Role.REPRESENTATIVE && actor.id().equals(mainAccount);
    }
    public static boolean maintainsInstitution(Account actor,UUID mainAccount) {
        return registersInstitution(actor) || mainRepresentative(actor,mainAccount);
    }
    public static boolean maintainsBranch(Account actor,UUID mainAccount,UUID localAccount) {
        return mainRepresentative(actor,mainAccount)
                || actor.role()==Account.Role.REPRESENTATIVE && actor.id().equals(localAccount);
    }
}
