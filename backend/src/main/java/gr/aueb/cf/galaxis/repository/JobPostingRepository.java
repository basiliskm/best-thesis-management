package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.JobPosting;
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
    @EntityGraph(attributePaths = { "company", "category", "author", "author.details", "author.credential" })
    Optional<JobPosting> findByUuid(UUID uuid);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    Optional<JobPosting> findLockedByUuid(UUID uuid);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    Optional<JobPosting> findLockedById(Long id);

    @Override
    @EntityGraph(attributePaths = { "company", "category", "author", "author.details", "author.credential" })
    Page<JobPosting> findAll(Specification<JobPosting> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = { "company", "category", "author", "author.details", "author.credential" })
    Optional<JobPosting> findOne(Specification<JobPosting> spec);
}
