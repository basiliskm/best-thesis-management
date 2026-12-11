package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.RecruiterProfile;
import gr.aueb.cf.galaxis.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecruiterProfileRepository extends JpaRepository<RecruiterProfile, Long> {
    @EntityGraph(attributePaths = "company")
    Optional<RecruiterProfile> findByUser(User user);

    @EntityGraph(attributePaths = { "company", "user", "user.details" })
    Optional<RecruiterProfile> findByUserUuid(UUID uuid);

    // Οι recruiters μιας εταιρείας, με τη σειρά που γράφτηκαν.
    @EntityGraph(attributePaths = { "user", "user.details" })
    List<RecruiterProfile> findAllByCompanyOrderByIdAsc(Company company);

    boolean existsByCompany(Company company);
}
