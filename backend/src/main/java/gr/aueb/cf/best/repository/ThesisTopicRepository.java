package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.model.ThesisTopic;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface ThesisTopicRepository extends JpaRepository<ThesisTopic, Long>, JpaSpecificationExecutor<ThesisTopic> {
    @EntityGraph(attributePaths = { "supervisor", "proposedBy", "department" })
    Optional<ThesisTopic> findByUuid(UUID uuid);

    @Override
    @EntityGraph(attributePaths = { "supervisor", "proposedBy", "department" })
    Page<ThesisTopic> findAll(Specification<ThesisTopic> spec, Pageable pageable);
}
