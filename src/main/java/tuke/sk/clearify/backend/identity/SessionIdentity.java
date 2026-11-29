package tuke.sk.clearify.backend.identity;

import java.security.Principal;
import java.util.UUID;

/** Trusted server-side identity. The session reference is not a browser credential. */
public record SessionIdentity(Account account, UUID sessionId) implements Principal {
    @Override public String getName() { return account.id().toString(); }
}
