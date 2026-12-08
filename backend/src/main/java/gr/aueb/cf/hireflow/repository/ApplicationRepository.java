package gr.aueb.cf.hireflow.repository;

import gr.aueb.cf.hireflow.model.Application;
import gr.aueb.cf.hireflow.model.ApplicationStatus;
import gr.aueb.cf.hireflow.model.JobPosting;
import gr.aueb.cf.hireflow.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    Optional<Application> findByUuid(UUID uuid);

    boolean existsByPostingAndCandidate(JobPosting posting, User candidate);

    long countByPostingAndStatus(JobPosting posting, ApplicationStatus status);

    List<Application> findAllByPostingAndStatusIn(JobPosting posting, Collection<ApplicationStatus> statuses);
}
