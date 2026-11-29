package tuke.sk.clearify.backend.identity;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
class BootstrapAccounts implements ApplicationRunner {
    private final IdentityAccess identities;
    @Value("${clearify.bootstrap.admin-email:}") private String adminEmail;
    @Value("${clearify.bootstrap.admin-password:}") private String adminPassword;
    @Value("${clearify.bootstrap.user-email:}") private String userEmail;
    @Value("${clearify.bootstrap.user-password:}") private String userPassword;
    BootstrapAccounts(IdentityAccess identities) { this.identities=identities; }
    @Override public void run(ApplicationArguments arguments) {
        identities.bootstrap(adminEmail,adminPassword,Account.Role.ADMIN);
        identities.bootstrap(userEmail,userPassword,Account.Role.USER);
    }
}
