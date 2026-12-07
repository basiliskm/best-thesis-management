package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.model.ProfessorProfile;
import gr.aueb.cf.best.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfessorProfileRepository extends JpaRepository<ProfessorProfile, Long> {

    Optional<ProfessorProfile> findByUser(User user);
}
