package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, Long> {
    @EntityGraph(attributePaths = { "details", "details.employmentStatus", "jobCategories", "jobCategories.jobCategory",
            "credential", "roles", "recruiterProfile", "recruiterProfile.company" })
    Optional<User> findByUuid(UUID uuid);

    @EntityGraph(attributePaths = { "details", "credential" })
    Optional<User> findByCredentialUsername(String username);

    @EntityGraph(attributePaths = { "details", "credential" })
    Optional<User> findByDetailsEmail(String email);

    boolean existsByDetailsEmail(String email);

    boolean existsByCredentialUsername(String username);

    boolean existsByRolesRole(Role role);

    @EntityGraph(attributePaths = { "details", "credential" })
    Page<User> findAllByRolesRole(Role role, Pageable pageable);

    @EntityGraph(attributePaths = { "details", "credential" })
    Page<User> findAllByIdNot(Long id, Pageable pageable);
}
