package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.model.Thesis;
import gr.aueb.cf.best.model.ThesisStatus;
import gr.aueb.cf.best.model.ThesisTopic;
import gr.aueb.cf.best.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ThesisRepository extends JpaRepository<Thesis, Long> {
    Optional<Thesis> findByUuid(UUID uuid);

    boolean existsByStudentAndStatusIn(User student, Collection<ThesisStatus> statuses);

    boolean existsByTopicAndStatusIn(ThesisTopic topic, Collection<ThesisStatus> statuses);

    long countByTopicAndStatusIn(ThesisTopic topic, Collection<ThesisStatus> statuses);

    List<Thesis> findAllByStudentOrderByCreatedAtDesc(User student);

    List<Thesis> findAllBySupervisorAndStatusInOrderByCreatedAtDesc(User supervisor, Collection<ThesisStatus> statuses);
}
