package tuke.sk.clearify.backend.identity;

import java.util.UUID;

/** Safe identity projection; never contains credential verifiers. */
public record Account(UUID id, String email, Role role) {
    public enum Role { USER, REPRESENTATIVE, ADMIN }
}
