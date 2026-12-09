package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.VerificationCode;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Long> {
    Optional<VerificationCode> findByUuid(UUID uuid);

    Optional<VerificationCode> findByTokenHash(String tokenHash);

    List<VerificationCode> findByEmailAndPurposeAndCreatedAtAfterOrderByCreatedAtDesc(
            String email, VerificationPurpose purpose, Instant since);
}
