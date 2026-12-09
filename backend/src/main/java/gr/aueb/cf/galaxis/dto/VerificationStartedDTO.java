package gr.aueb.cf.galaxis.dto;

import java.time.Instant;
import java.util.UUID;

public record VerificationStartedDTO(UUID verificationId, Instant expiresAt, long resendAfterSeconds) {
}
