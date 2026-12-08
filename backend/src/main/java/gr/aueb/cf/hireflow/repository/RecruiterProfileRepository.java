package gr.aueb.cf.hireflow.repository;

import gr.aueb.cf.hireflow.model.RecruiterProfile;
import gr.aueb.cf.hireflow.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecruiterProfileRepository extends JpaRepository<RecruiterProfile, Long> {
    @EntityGraph(attributePaths = "company")
    Optional<RecruiterProfile> findByUser(User user);
}
