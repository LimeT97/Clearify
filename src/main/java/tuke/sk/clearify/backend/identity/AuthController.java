package tuke.sk.clearify.backend.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
public class AuthController {
    private final IdentityAccess identities;
    private final boolean secureCookie;
    public AuthController(IdentityAccess identities,@Value("${clearify.auth.secure-cookie:false}") boolean secureCookie) {
        this.identities=identities; this.secureCookie=secureCookie;
    }
    public record Credentials(String email,String password) {
        @Override public String toString() { return "Credentials[redacted]"; }
    }
    public record SessionView(Account account,String csrfToken) {}

    @GetMapping("/session")
    public SessionView session(Authentication authentication,CsrfToken csrf,HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL,"no-store");
        Account account=authentication!=null && authentication.getPrincipal() instanceof SessionIdentity identity
                ? identity.account() : null;
        return new SessionView(account,csrf.getToken());
    }
    @PostMapping("/login")
    public Account login(@RequestBody Credentials credentials,HttpServletRequest request,HttpServletResponse response) {
        var issued=identities.signIn(credentials.email(),credentials.password(),OpaqueSessionFilter.credential(request));
        response.setHeader(HttpHeaders.CACHE_CONTROL,"no-store");
        response.addHeader(HttpHeaders.SET_COOKIE,cookie(issued.credential(),IdentityAccess.SESSION_LIFETIME.toSeconds()).toString());
        return issued.account();
    }
    @PostMapping("/logout")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request,HttpServletResponse response) {
        identities.signOut(OpaqueSessionFilter.credential(request));
        response.setHeader(HttpHeaders.CACHE_CONTROL,"no-store");
        response.addHeader(HttpHeaders.SET_COOKIE,cookie("",0).toString());
    }
    private ResponseCookie cookie(String value,long seconds) {
        return ResponseCookie.from("CLEARIFY_SESSION",value).httpOnly(true).secure(secureCookie)
                .sameSite("Lax").path("/").maxAge(seconds).build();
    }
}
