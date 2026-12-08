package gr.aueb.cf.hireflow.repository;

import gr.aueb.cf.hireflow.model.JobPosting;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long>, JpaSpecificationExecutor<JobPosting> {
    @EntityGraph(attributePaths = { "company", "category", "createdBy" })
    Optional<JobPosting> findByUuid(UUID uuid);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    Optional<JobPosting> findLockedByUuid(UUID uuid);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    Optional<JobPosting> findLockedById(Long id);

    @Override
    @EntityGraph(attributePaths = { "company", "category", "createdBy" })
    Page<JobPosting> findAll(Specification<JobPosting> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = { "company", "category", "createdBy" })
    Optional<JobPosting> findOne(Specification<JobPosting> spec);
}
