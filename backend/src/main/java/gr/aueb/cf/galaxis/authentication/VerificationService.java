package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.core.exceptions.VerificationException;
import gr.aueb.cf.galaxis.core.exceptions.VerificationException.Reason;
import gr.aueb.cf.galaxis.dto.VerificationStartedDTO;
import gr.aueb.cf.galaxis.dto.VerificationTokenDTO;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.VerificationCode;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import gr.aueb.cf.galaxis.repository.VerificationCodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class VerificationService {
    public static final Duration CODE_VALID_FOR = Duration.ofMinutes(10);
    public static final int MAX_ATTEMPTS = 5;
    public static final Duration RESEND_AFTER = Duration.ofSeconds(60);
    public static final int MAX_CODES_PER_HOUR = 5;
    public static final Duration TOKEN_VALID_FOR = Duration.ofMinutes(15);

    private final VerificationCodeRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Transactional(propagation = Propagation.MANDATORY)
    public VerificationStartedDTO issue(VerificationPurpose purpose, String email, User user, boolean deliver,
                                        String language, ClientInfo client) throws VerificationException {
        String address = User.normalizeEmail(email);
        Instant now = Instant.now(clock);

        List<VerificationCode> lastHour = repository.findByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(
                address, purpose, now.minus(Duration.ofHours(1)));
        boolean tooSoon = !lastHour.isEmpty() && lastHour.getFirst().getCreatedAt().isAfter(now.minus(RESEND_AFTER));
        if (tooSoon || lastHour.size() >= MAX_CODES_PER_HOUR) {
            throw new VerificationException(Reason.TOO_MANY_REQUESTS);
        }
        lastHour.forEach(previous -> previous.endAt(now));

        String code = newCode();
        VerificationCode verification = repository.save(new VerificationCode(purpose, address, user,
                passwordEncoder.encode(code), now, CODE_VALID_FOR,
                client == null ? null : client.ip(), client == null ? null : client.userAgent()));
        if (deliver) {
            events.publishEvent(new VerificationCodeIssued(verification.getUuid(), purpose, address, code, language));
        }

        log.info("Verification code issued uuid={} purpose={} delivered={}", verification.getUuid(), purpose, deliver);
        return new VerificationStartedDTO(verification.getUuid(), verification.getExpiresAt(), RESEND_AFTER.toSeconds());
    }

    @Transactional(noRollbackFor = VerificationException.class)
    public VerificationTokenDTO verify(UUID verificationId, String code) throws VerificationException {
        Instant now = Instant.now(clock);
        VerificationCode verification = repository.findByUuid(verificationId)
                .orElseThrow(() -> new VerificationException(Reason.EXPIRED));

        if (verification.isBlocked(MAX_ATTEMPTS)) {
            throw new VerificationException(Reason.BLOCKED);
        }
        if (!verification.isOpenAt(now, MAX_ATTEMPTS)) {
            throw new VerificationException(Reason.EXPIRED);
        }
        if (!passwordEncoder.matches(code, verification.getCodeHash())) {
            boolean nowBlocked = verification.recordWrongCode(MAX_ATTEMPTS);
            log.warn("Wrong verification code uuid={} attempts={}", verificationId, verification.getAttempts());
            throw new VerificationException(nowBlocked ? Reason.BLOCKED : Reason.CODE_INVALID);
        }

        String token = newToken();
        verification.markVerified(sha256(token), now);
        return new VerificationTokenDTO(token);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public VerificationCode consume(String token, VerificationPurpose purpose, String email)
            throws VerificationException {
        Instant now = Instant.now(clock);
        VerificationCode verification = repository.findByTokenHash(sha256(token))
                .filter(found -> found.getPurpose() == purpose)
                .filter(found -> found.acceptsTokenAt(now, TOKEN_VALID_FOR))
                .filter(found -> email == null || found.getEmail().equals(User.normalizeEmail(email)))
                .orElseThrow(() -> new VerificationException(Reason.TOKEN_INVALID));
        verification.markUsed(now);
        return verification;
    }

    private String newCode() {
        return String.valueOf(10_000 + random.nextInt(90_000));
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
