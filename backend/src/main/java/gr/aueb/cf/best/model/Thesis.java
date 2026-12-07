package gr.aueb.cf.best.model;

import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "theses")
public class Thesis extends AbstractEntity {
    private static final String CODE = "Thesis";
    public static final BigDecimal MIN_PASSING_GRADE = new BigDecimal("5");
    public static final BigDecimal MAX_GRADE = BigDecimal.TEN;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, columnDefinition = "BINARY(16)")
    private UUID uuid = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, updatable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supervisor_id", nullable = false, updatable = false)
    private User supervisor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false, updatable = false)
    private ThesisTopic topic;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ThesisStatus status;

    @Column(name = "request_message", length = 1000)
    private String requestMessage;

    @Column(precision = 4, scale = 2)
    private BigDecimal grade;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "thesis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("changedAt ASC, id ASC")
    private List<ThesisStatusChange> statusChanges = new ArrayList<>();

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "thesis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("version ASC")
    private List<ThesisSubmission> submissions = new ArrayList<>();

    // ο φοιτητής κάνει αίτηση

    public static Thesis request(User student, ThesisTopic topic, String message)
            throws EntityNotAuthorizedException, EntityInvalidStateException {
        if (student == null || !student.hasRole(Role.STUDENT)) {
            throw new EntityNotAuthorizedException(CODE, "Only students can request a thesis");
        }
        if (!topic.isOpenFor(student)) {
            throw new EntityInvalidStateException(CODE, "The topic is not open for requests");
        }
        Thesis thesis = new Thesis();
        thesis.student = student;
        thesis.topic = topic;
        thesis.supervisor = topic.getSupervisor();
        thesis.requestMessage = message;
        thesis.status = ThesisStatus.REQUESTED;
        thesis.statusChanges.add(new ThesisStatusChange(thesis, null, ThesisStatus.REQUESTED, student, message));
        return thesis;
    }

    // ενέργειες του επιβλέποντα

    public void approve(User actor, String comment)
            throws EntityNotAuthorizedException, EntityInvalidStateException {
        requireSupervisor(actor);
        moveTo(ThesisStatus.IN_PROGRESS, actor, comment);
    }

    public void reject(User actor, String comment)
            throws EntityNotAuthorizedException, EntityInvalidStateException {
        requireSupervisor(actor);
        moveTo(ThesisStatus.REJECTED, actor, comment);
    }

    public void requestChanges(User actor, String comment)
            throws EntityNotAuthorizedException, EntityInvalidStateException, EntityInvalidArgumentException {
        requireSupervisor(actor);
        ensureCanMoveTo(ThesisStatus.IN_PROGRESS);
        if (comment == null || comment.isBlank()) {
            throw new EntityInvalidArgumentException(CODE, "Explain what needs to change");
        }
        latestSubmission().ifPresent(s -> s.review(comment));
        moveTo(ThesisStatus.IN_PROGRESS, actor, comment);
    }

    public void complete(User actor, BigDecimal grade, String comment)
            throws EntityNotAuthorizedException, EntityInvalidStateException, EntityInvalidArgumentException {
        requireSupervisor(actor);
        ensureCanMoveTo(ThesisStatus.COMPLETED);
        if (grade == null || grade.compareTo(MIN_PASSING_GRADE) < 0 || grade.compareTo(MAX_GRADE) > 0) {
            throw new EntityInvalidArgumentException(CODE, "The grade must be between 5 and 10");
        }
        this.grade = grade;
        latestSubmission().ifPresent(s -> s.review(comment));
        moveTo(ThesisStatus.COMPLETED, actor, comment);
    }

    // ενέργειες του φοιτητή

    public void withdraw(User actor, String comment)
            throws EntityNotAuthorizedException, EntityInvalidStateException {
        requireStudent(actor);
        moveTo(ThesisStatus.WITHDRAWN, actor, comment);
    }

    public ThesisSubmission submit(User actor, StoredFile file, String comment)
            throws EntityNotAuthorizedException, EntityInvalidStateException {
        requireStudent(actor);
        ensureCanMoveTo(ThesisStatus.UNDER_REVIEW);
        ThesisSubmission submission = new ThesisSubmission(this, submissions.size() + 1, file, comment);
        submissions.add(submission);
        moveTo(ThesisStatus.UNDER_REVIEW, actor, comment);
        return submission;
    }

    // ερωτήσεις

    public boolean isActive() {
        return status.isActive();
    }

    public boolean isParticipant(User user) {
        return student.equals(user) || supervisor.equals(user);
    }

    public List<ThesisStatusChange> getStatusChanges() {
        return List.copyOf(statusChanges);
    }

    public List<ThesisSubmission> getSubmissions() {
        return List.copyOf(submissions);
    }

    public Optional<ThesisSubmission> latestSubmission() {
        return submissions.isEmpty() ? Optional.empty() : Optional.of(submissions.getLast());
    }

    // βοηθητικά

    private void moveTo(ThesisStatus next, User actor, String comment) throws EntityInvalidStateException {
        ensureCanMoveTo(next);
        statusChanges.add(new ThesisStatusChange(this, status, next, actor, comment));
        status = next;
    }

    private void ensureCanMoveTo(ThesisStatus next) throws EntityInvalidStateException {
        if (!status.canMoveTo(next)) {
            throw new EntityInvalidStateException(CODE,
                    "A thesis cannot move from " + status + " to " + next);
        }
    }

    private void requireSupervisor(User actor) throws EntityNotAuthorizedException {
        if (!supervisor.equals(actor)) {
            throw new EntityNotAuthorizedException(CODE, "Only the supervisor can do this");
        }
    }

    private void requireStudent(User actor) throws EntityNotAuthorizedException {
        if (!student.equals(actor)) {
            throw new EntityNotAuthorizedException(CODE, "Only the student of this thesis can do this");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Thesis other)) return false;
        return Objects.equals(uuid, other.uuid);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(uuid);
    }
}
