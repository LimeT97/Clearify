package tuke.sk.clearify.backend.identity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** IA-01: trusted Account identity and fixed-duration opaque server sessions. */
@Service
@ConditionalOnProperty(name="clearify.database.enabled", havingValue="true")
public class IdentityAccess {
    public static final Duration SESSION_LIFETIME = Duration.ofHours(12);
    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final String invalidAccountVerifier;

    public IdentityAccess(JdbcClient jdbc, TransactionTemplate transactions, PasswordEncoder passwords, Clock clock) {
        this.jdbc = jdbc; this.transactions = transactions; this.passwords = passwords; this.clock = clock;
        this.invalidAccountVerifier = passwords.encode(UUID.randomUUID().toString());
    }

    public record IssuedSession(Account account, String credential, Instant expiresAt) {
        @Override public String toString() { return "IssuedSession[redacted]"; }
    }

    public IssuedSession signIn(String email, String password, String oldCredential) {
        String key = emailKey(email);
        validatePassword(password);
        var existing = jdbc.sql("SELECT id,email_key,role,password_verifier FROM identity_access.account WHERE email_key=:email")
                .param("email", key).query((rs,n) -> new Credential(account(rs), rs.getString("password_verifier"))).optional();
        String verifier = existing.map(Credential::verifier).orElse(null);
        if (!passwords.matches(password, verifier == null ? invalidAccountVerifier : verifier)
                || existing.isEmpty() || verifier == null) throw failure(HttpStatus.UNAUTHORIZED,"INVALID_CREDENTIALS");
        return transactions.execute(status -> {
            // Coordinate role/credential changes with final credential validation and session issuance.
            var current = jdbc.sql("SELECT id,email_key,role,password_verifier FROM identity_access.account WHERE id=:id FOR SHARE")
                    .param("id",existing.get().account().id())
                    .query((rs,n) -> new Credential(account(rs),rs.getString("password_verifier"))).single();
            if (!verifier.equals(current.verifier())) throw failure(HttpStatus.UNAUTHORIZED,"INVALID_CREDENTIALS");
            if (oldCredential != null) endSession(oldCredential);
            byte[] bytes = new byte[32]; random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            Instant now = clock.instant(), expires = now.plus(SESSION_LIFETIME);
            jdbc.sql("INSERT INTO identity_access.account_session(id,account_id,session_verifier,created_at,expires_at) VALUES(:id,:account,:verifier,:created,:expires)")
                    .param("id",UUID.randomUUID()).param("account",current.account().id()).param("verifier",digest(token))
                    .param("created",Timestamp.from(now)).param("expires",Timestamp.from(expires)).update();
            return new IssuedSession(current.account(),token,expires);
        });
    }

    public Optional<SessionIdentity> resolve(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) return Optional.empty();
        return jdbc.sql("SELECT a.id,a.email_key,a.role,s.id AS session_id FROM identity_access.account_session s JOIN identity_access.account a ON a.id=s.account_id WHERE s.session_verifier=:verifier AND s.ended_at IS NULL AND s.expires_at>:now")
                .param("verifier",digest(token)).param("now",Timestamp.from(clock.instant()))
                .query((rs,n) -> new SessionIdentity(account(rs),rs.getObject("session_id",UUID.class))).optional();
    }

    /** Protected domain writes use this inside their transaction, then check current assignment. */
    public Account requireCurrent(SessionIdentity identity) {
        if (identity == null) throw failure(HttpStatus.UNAUTHORIZED,"SIGN_IN_REQUIRED");
        return jdbc.sql("SELECT a.id,a.email_key,a.role FROM identity_access.account_session s JOIN identity_access.account a ON a.id=s.account_id WHERE s.id=:session AND a.id=:account AND s.ended_at IS NULL AND s.expires_at>:now FOR SHARE OF a,s")
                .param("session",identity.sessionId()).param("account",identity.account().id())
                .param("now",Timestamp.from(clock.instant())).query((rs,n) -> account(rs)).optional()
                .orElseThrow(() -> failure(HttpStatus.UNAUTHORIZED,"SESSION_ENDED"));
    }

    public void signOut(String token) { if (token != null) transactions.executeWithoutResult(s -> endSession(token)); }
    private void endSession(String token) {
        jdbc.sql("UPDATE identity_access.account_session SET ended_at=:now WHERE session_verifier=:verifier AND ended_at IS NULL")
                .param("now",Timestamp.from(clock.instant())).param("verifier",digest(token)).update();
    }

    /** Internal first-start provisioning only. No public registration endpoint exists. */
    public void bootstrap(String email, String password, Account.Role role) {
        boolean noEmail = email == null || email.isBlank(), noPassword = password == null || password.isBlank();
        if (noEmail && noPassword) return;
        if (noEmail || noPassword) throw new IllegalStateException("Bootstrap account needs both email and password");
        String key=emailKey(email); validatePassword(password);
        String verifier=passwords.encode(password);
        transactions.executeWithoutResult(status -> {
            jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:email,0))").param("email",key).query(rs -> { rs.next(); return true; });
            var existing=jdbc.sql("SELECT id,email_key,role FROM identity_access.account WHERE email_key=:email")
                    .param("email",key).query((rs,n) -> account(rs)).optional();
            if (existing.isPresent()) {
                if (existing.get().role()!=role) throw new IllegalStateException("Bootstrap account role conflicts with existing account");
                return; // Never reset an existing password on restart.
            }
            jdbc.sql("INSERT INTO identity_access.account(id,email_key,role,password_verifier,created_at) VALUES(:id,:email,:role,:password,:created)")
                    .param("id",UUID.randomUUID()).param("email",key).param("role",role.name()).param("password",verifier)
                    .param("created",Timestamp.from(clock.instant())).update();
        });
    }

    public static String emailKey(String value) {
        if (value==null) throw failure(HttpStatus.BAD_REQUEST,"INVALID_EMAIL");
        String normalized=value.strip().toLowerCase(Locale.ROOT);
        if (normalized.length()>254 || !normalized.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw failure(HttpStatus.BAD_REQUEST,"INVALID_EMAIL");
        return normalized;
    }
    private static void validatePassword(String value) {
        if (value==null || value.isBlank() || value.length()>1024) throw failure(HttpStatus.BAD_REQUEST,"INVALID_PASSWORD");
    }
    public static String digest(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
    public static ResponseStatusException failure(HttpStatus status,String code) { return new ResponseStatusException(status,code); }
    private record Credential(Account account,String verifier) {
        @Override public String toString() { return "Credential[redacted]"; }
    }
    private static Account account(ResultSet rs) throws SQLException {
        return new Account(rs.getObject("id",UUID.class),rs.getString("email_key"),Account.Role.valueOf(rs.getString("role")));
    }
}
