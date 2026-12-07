package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUuid(UUID uuid);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    Page<User> findAllByRole(Role role, Pageable pageable);
}
