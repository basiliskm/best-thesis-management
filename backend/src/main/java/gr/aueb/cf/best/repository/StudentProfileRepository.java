package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.model.StudentProfile;
import gr.aueb.cf.best.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    Optional<StudentProfile> findByUser(User user);

    boolean existsByRegistrationNumber(String registrationNumber);
}
