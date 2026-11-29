package tuke.sk.clearify.backend.identity;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

final class OpaqueSessionFilter extends OncePerRequestFilter {
    private final IdentityAccess identities;
    OpaqueSessionFilter(IdentityAccess identities) { this.identities = identities; }

    static String credential(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        var matching = Arrays.stream(request.getCookies())
                .filter(c -> "CLEARIFY_SESSION".equals(c.getName())).toList();
        return matching.size() == 1 ? matching.getFirst().getValue() : null;
    }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String token = credential(request);
        if (token != null) {
            var resolved = identities.resolve(token);
            resolved.ifPresent(identity -> {
                var authentication = new UsernamePasswordAuthenticationToken(identity, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + identity.account().role().name())));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            });
        }
        chain.doFilter(request, response);
    }
}
