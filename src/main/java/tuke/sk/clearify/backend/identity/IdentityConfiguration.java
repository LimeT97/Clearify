package tuke.sk.clearify.backend.identity;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class IdentityConfiguration {
    @Bean PasswordEncoder passwordEncoder() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    // Authentication is owned by IdentityAccess; do not provision a generated default user.
    @Bean UserDetailsService noDefaultUser() {
        return username -> { throw new UsernameNotFoundException("No default account"); };
    }

    @Bean SecurityFilterChain security(HttpSecurity http, ObjectProvider<IdentityAccess> identities,
            @Value("${clearify.database.enabled:false}") boolean enabled,
            @Value("${clearify.auth.secure-cookie:false}") boolean secureCookie) throws Exception {
        http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c -> c.disable()).formLogin(c -> c.disable())
            .httpBasic(c -> c.disable()).logout(c -> c.disable());
        if (!enabled) {
            // Isolated legacy chat tests and explicitly database-disabled runs retain public chat.
            http.csrf(c -> c.disable()).authorizeHttpRequests(a -> a.anyRequest().permitAll());
            return http.build();
        }
        var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrf.setCookieCustomizer(cookie -> cookie.sameSite("Lax").secure(secureCookie));
        RequestMatcher guestChat = request -> "POST".equals(request.getMethod())
                && "/api/chat/stream".equals(request.getServletPath());
        http.csrf(c -> c.csrfTokenRepository(csrf)
                    .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                    .ignoringRequestMatchers(guestChat))
            .addFilterBefore(new OpaqueSessionFilter(identities.getObject()), AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(a -> a
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers("/api/status", "/actuator/health", "/api/auth/session",
                        "/api/auth/login", "/api/auth/logout", "/api/chat/stream").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/sources/*/revisions/*/attribution", "/api/public-sources/*/revisions/*/original").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/institutions", "/api/institutions/*",
                        "/api/institutions/*/branches", "/api/institutions/*/branches/*").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req,res,error) -> failure(res,401,"SIGN_IN_REQUIRED"))
                .accessDeniedHandler((req,res,error) -> failure(res,403,"ACCESS_DENIED")));
        return http.build();
    }

    private static void failure(jakarta.servlet.http.HttpServletResponse response, int status, String code)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"code\":\"" + code + "\"}");
    }
}
