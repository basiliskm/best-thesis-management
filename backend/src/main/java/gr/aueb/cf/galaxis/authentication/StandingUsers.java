package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.repository.CodeListValueRepository;
import gr.aueb.cf.galaxis.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(0)
@RequiredArgsConstructor
@Slf4j
public class StandingUsers implements ApplicationRunner {
    public static final String PASSWORD = "Admin12345!";

    record Account(String username, String email, String firstname, String lastname, Role role) {
    }

    static final List<Account> ACCOUNTS = List.of(
            new Account("admin", "admin@galaxis.local", "System", "Administrator", Role.ADMIN),
            new Account("basiliskm", "basiliskm@example.com", "Basiliskm", "GalAxis", Role.CANDIDATE),
            new Account("stef", "stef@example.com", "Stef", "GalAxis", Role.CANDIDATE));

    static final String EMPLOYMENT_STATUS = "EMP_FULL_TIME";
    static final String JOB_CATEGORY = "CAT_FULL_STACK";

    private final UserRepository userRepository;
    private final CodeListValueRepository codeListValueRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.standing-users.enabled:true}")
    private boolean enabled;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        for (Account account : ACCOUNTS) {
            if (exists(account)) {
                continue;
            }
            User user = new User(account.username(), account.email(), passwordEncoder.encode(PASSWORD),
                    account.firstname(), account.lastname(), account.role());
            CodeListValue category = value(JOB_CATEGORY);
            if (account.role() == Role.CANDIDATE && category != null) {
                user.changeProfile(value(EMPLOYMENT_STATUS), List.of(category));
            }
            userRepository.save(user);
            log.info("Created the standing user {}.", account.username());
        }
    }

    private boolean exists(Account account) {
        return (account.role() == Role.ADMIN && userRepository.existsByRolesRole(Role.ADMIN))
                || userRepository.existsByCredentialUsername(account.username())
                || userRepository.existsByDetailsEmail(account.email());
    }

    private CodeListValue value(String ucode) {
        return codeListValueRepository.findByUcode(ucode).orElse(null);
    }
}
