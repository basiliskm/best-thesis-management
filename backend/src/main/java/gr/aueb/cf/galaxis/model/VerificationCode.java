package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.model.converter.VerificationPurposeConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "verification_codes")
public class VerificationCode extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, columnDefinition = "BINARY(16)")
    private UUID uuid = UUID.randomUUID();

    @Convert(converter = VerificationPurposeConverter.class)
    @Column(name = "purpose_id", nullable = false, updatable = false)
    private VerificationPurpose purpose;

    @Column(nullable = false, length = 150, updatable = false)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private User user;

    @Column(name = "code_hash", nullable = false, length = 100, updatable = false)
    private String codeHash;

    @Column(name = "expires_at", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "verified_at", columnDefinition = "DATETIME(6)")
    private Instant verifiedAt;

    @Column(name = "token_hash", length = 64, unique = true, columnDefinition = "CHAR(64)")
    private String tokenHash;

    @Column(name = "used_at", columnDefinition = "DATETIME(6)")
    private Instant usedAt;

    @Column(length = UserLog.MAX_IP_LENGTH, updatable = false)
    private String ip;

    @Column(name = "user_agent", length = UserLog.MAX_USER_AGENT_LENGTH, updatable = false)
    private String userAgent;

    public VerificationCode(VerificationPurpose purpose, String email, User user, String codeHash,
                            Instant now, Duration validFor, String ip, String userAgent) {
        this.purpose = purpose;
        this.email = User.normalizeEmail(email);
        this.user = user;
        this.codeHash = codeHash;
        this.expiresAt = now.plus(validFor);
        this.ip = cut(ip, UserLog.MAX_IP_LENGTH);
        this.userAgent = cut(userAgent, UserLog.MAX_USER_AGENT_LENGTH);
    }

    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isBlocked(int maxAttempts) {
        return attempts >= maxAttempts;
    }

    public boolean isVerified() {
        return verifiedAt != null;
    }

    public boolean isOpenAt(Instant now, int maxAttempts) {
        return !isVerified() && !isExpiredAt(now) && !isBlocked(maxAttempts);
    }

    public void endAt(Instant now) {
        if (now.isBefore(expiresAt)) {
            expiresAt = now;
        }
    }

    public boolean recordWrongCode(int maxAttempts) {
        attempts++;
        return isBlocked(maxAttempts);
    }

    public void markVerified(String tokenHash, Instant now) {
        this.tokenHash = tokenHash;
        this.verifiedAt = now;
    }

    public boolean acceptsTokenAt(Instant now, Duration tokenValidFor) {
        return isVerified() && usedAt == null && now.isBefore(verifiedAt.plus(tokenValidFor));
    }

    public void markUsed(Instant now) {
        this.usedAt = now;
    }

    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }
}
