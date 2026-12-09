package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.core.exceptions.VerificationException;
import gr.aueb.cf.galaxis.core.exceptions.VerificationException.Reason;
import gr.aueb.cf.galaxis.dto.AuthenticationRequestDTO;
import gr.aueb.cf.galaxis.dto.AuthenticationResponseDTO;
import gr.aueb.cf.galaxis.dto.PasswordResetDTO;
import gr.aueb.cf.galaxis.dto.PasswordResetStartDTO;
import gr.aueb.cf.galaxis.dto.VerificationStartedDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.LoginEvent;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.UserCredential;
import gr.aueb.cf.galaxis.model.VerificationCode;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import gr.aueb.cf.galaxis.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class AuthenticationService {
    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginHistory loginHistory;
    private final VerificationService verificationService;
    private final Mapper mapper;
    private final Clock clock;

    private final String dummyHash;

    public AuthenticationService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                                 LoginHistory loginHistory, VerificationService verificationService, Mapper mapper,
                                 Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginHistory = loginHistory;
        this.verificationService = verificationService;
        this.mapper = mapper;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("no-such-user-" + System.nanoTime());
    }

    @Transactional(noRollbackFor = AuthenticationException.class)
    public AuthenticationResponseDTO authenticate(AuthenticationRequestDTO dto, ClientInfo client) {
        Instant now = Instant.now(clock);
        Optional<User> found = findForLogin(dto.username());

        if (found.isEmpty()) {
            passwordEncoder.matches(dto.password(), dummyHash);
            loginHistory.record(null, LoginEvent.LOGIN_FAIL, client);
            throw invalidCredentials();
        }

        User user = found.get();
        UserCredential credential = user.getCredential();
        boolean passwordMatches = passwordEncoder.matches(dto.password(), credential.getPasswordHash());

        if (credential.isLockedAt(now)) {
            loginHistory.record(user, LoginEvent.LOGIN_FAIL, client);
            throw invalidCredentials();
        }
        if (!passwordMatches) {
            if (credential.recordFailedLogin(now, MAX_FAILED_ATTEMPTS, LOCK_DURATION)) {
                log.warn("Login locked for user id={} until {}", user.getId(), credential.getLockedUntil());
            }
            loginHistory.record(user, LoginEvent.LOGIN_FAIL, client);
            throw invalidCredentials();
        }
        if (!user.isEnabled()) {
            loginHistory.record(user, LoginEvent.LOGIN_FAIL, client);
            throw new DisabledException("Account is not active");
        }

        credential.recordSuccessfulLogin(now);
        loginHistory.record(user, LoginEvent.LOGIN_OK, client);

        List<String> roles = user.getRoles().stream().map(CodeLists.ROLE::ucodeOf).toList();
        String token = jwtService.generateToken(user.getUuid().toString(), user.getId(), roles);

        return new AuthenticationResponseDTO(token, jwtService.getExpirationMillis() / 1000,
                mapper.mapToUserReadOnlyDTO(user));
    }

    @Transactional
    public void logout(User principal, ClientInfo client) {
        User user = userRepository.findById(principal.getId()).orElseThrow();
        user.getCredential().revokeTokens(Instant.now(clock));
        loginHistory.record(user, LoginEvent.LOGOUT, client);
    }

    @Transactional(rollbackFor = VerificationException.class)
    public VerificationStartedDTO startPasswordReset(PasswordResetStartDTO dto, ClientInfo client)
            throws VerificationException {
        Optional<User> user = userRepository.findByDetailsEmail(User.normalizeEmail(dto.email()))
                .filter(User::isEnabled);
        return verificationService.issue(VerificationPurpose.PASSWORD_RESET, dto.email(), user.orElse(null),
                user.isPresent(), dto.language(), client);
    }

    @Transactional(rollbackFor = VerificationException.class)
    public void resetPassword(PasswordResetDTO dto, ClientInfo client) throws VerificationException {
        VerificationCode verification = verificationService.consume(dto.verificationToken(),
                VerificationPurpose.PASSWORD_RESET, null);
        User user = verification.getUser();
        if (user == null || !user.isEnabled()) {
            throw new VerificationException(Reason.TOKEN_INVALID);
        }

        user.getCredential().resetPassword(passwordEncoder.encode(dto.password()), Instant.now(clock));
        loginHistory.record(user, LoginEvent.PASSWORD_RESET, client);
        log.info("Password reset for user id={}", user.getId());
    }

    private Optional<User> findForLogin(String usernameOrEmail) {
        return usernameOrEmail.contains("@")
                ? userRepository.findByDetailsEmail(User.normalizeEmail(usernameOrEmail))
                : userRepository.findByCredentialUsername(User.normalizeUsername(usernameOrEmail));
    }

    private static BadCredentialsException invalidCredentials() {
        return new BadCredentialsException("Bad credentials");
    }
}
