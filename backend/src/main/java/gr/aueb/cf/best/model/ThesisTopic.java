package gr.aueb.cf.best.model;

import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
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
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "thesis_topics")
public class ThesisTopic extends AbstractEntity {
    private static final String CODE = "ThesisTopic";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, columnDefinition = "BINARY(16)")
    private UUID uuid = UUID.randomUUID();

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supervisor_id", nullable = false)
    private User supervisor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proposed_by_id")
    private User proposedBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "academic_year", nullable = false, length = 9)
    private String academicYear;

    @Column(name = "max_students", nullable = false)
    private int maxStudents;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TopicOrigin origin;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TopicStatus status;

    // δημιουργία

    public static ThesisTopic create(User supervisor, String title, String description, Department department,
                                    String academicYear, int maxStudents)
            throws EntityNotAuthorizedException, EntityInvalidArgumentException {
        requireRole(supervisor, Role.PROFESSOR, "Only professors can create thesis topics");
        ThesisTopic topic = new ThesisTopic();
        topic.supervisor = supervisor;
        topic.department = department;
        topic.academicYear = requireAcademicYear(academicYear);
        topic.origin = TopicOrigin.CATALOGUE;
        topic.status = TopicStatus.DRAFT;
        topic.applyDetails(title, description, maxStudents);
        return topic;
    }

    public static ThesisTopic propose(User student, User supervisor, String title, String description,
                                     Department department, String academicYear)
            throws EntityNotAuthorizedException, EntityInvalidArgumentException {
        requireRole(student, Role.STUDENT, "Only students can propose a thesis topic");
        requireRole(supervisor, Role.PROFESSOR, "A thesis topic can only be proposed to a professor");
        ThesisTopic topic = new ThesisTopic();
        topic.supervisor = supervisor;
        topic.proposedBy = student;
        topic.department = department;
        topic.academicYear = requireAcademicYear(academicYear);
        topic.origin = TopicOrigin.STUDENT_PROPOSAL;
        topic.status = TopicStatus.OPEN;
        topic.applyDetails(title, description, 1);
        return topic;
    }

    // ενέργειες του επιβλέποντα

    public void update(User actor, String title, String description, int maxStudents, long approvedTheses)
            throws EntityNotAuthorizedException, EntityInvalidStateException, EntityInvalidArgumentException {
        requireSupervisor(actor);
        if (status == TopicStatus.ARCHIVED) {
            throw new EntityInvalidStateException(CODE, "An archived topic cannot be changed");
        }
        if (maxStudents < approvedTheses) {
            throw new EntityInvalidArgumentException(CODE,
                    approvedTheses + " students are already approved on this topic; it needs at least that many places");
        }
        applyDetails(title, description, maxStudents);
        refreshAvailability(approvedTheses);
    }

    public void publish(User actor) throws EntityNotAuthorizedException, EntityInvalidStateException {
        requireSupervisor(actor);
        if (status != TopicStatus.DRAFT) {
            throw new EntityInvalidStateException(CODE, "Only a draft topic can be published (status: " + status + ")");
        }
        status = TopicStatus.OPEN;
    }

    public void archive(User actor, boolean hasActiveTheses)
            throws EntityNotAuthorizedException, EntityInvalidStateException {
        requireSupervisor(actor);
        if (status == TopicStatus.ARCHIVED) {
            throw new EntityInvalidStateException(CODE, "The topic is already archived");
        }
        if (hasActiveTheses) {
            throw new EntityInvalidStateException(CODE, "A topic with active theses cannot be archived");
        }
        status = TopicStatus.ARCHIVED;
    }

    // από το service, όταν αλλάζουν πτυχιακές

    public void refreshAvailability(long approvedTheses) {
        if (status == TopicStatus.OPEN && approvedTheses >= maxStudents) {
            status = TopicStatus.ASSIGNED;
        } else if (status == TopicStatus.ASSIGNED && approvedTheses < maxStudents) {
            status = TopicStatus.OPEN;
        }
    }

    // ερωτήσεις

    public boolean isSupervisedBy(User user) {
        return supervisor != null && supervisor.equals(user);
    }

    public boolean isOpenFor(User student) {
        if (status != TopicStatus.OPEN) return false;
        return origin == TopicOrigin.CATALOGUE || Objects.equals(proposedBy, student);
    }

    // βοηθητικά

    private void applyDetails(String title, String description, int maxStudents)
            throws EntityInvalidArgumentException {
        if (title == null || title.isBlank()) {
            throw new EntityInvalidArgumentException(CODE, "Title is required");
        }
        if (description == null || description.isBlank()) {
            throw new EntityInvalidArgumentException(CODE, "Description is required");
        }
        if (maxStudents < 1) {
            throw new EntityInvalidArgumentException(CODE, "A topic needs room for at least one student");
        }
        this.title = title.strip();
        this.description = description.strip();
        this.maxStudents = maxStudents;
    }

    private static String requireAcademicYear(String academicYear) throws EntityInvalidArgumentException {
        if (academicYear != null && academicYear.matches("\\d{4}-\\d{4}")) {
            int start = Integer.parseInt(academicYear.substring(0, 4));
            int end = Integer.parseInt(academicYear.substring(5));
            if (end == start + 1) {
                return academicYear;
            }
        }
        throw new EntityInvalidArgumentException(CODE, "Academic year must look like 2026-2027");
    }

    private void requireSupervisor(User actor) throws EntityNotAuthorizedException {
        if (!isSupervisedBy(actor)) {
            throw new EntityNotAuthorizedException(CODE, "Only the supervisor can change this topic");
        }
    }

    private static void requireRole(User user, Role role, String message) throws EntityNotAuthorizedException {
        if (user == null || !user.hasRole(role)) {
            throw new EntityNotAuthorizedException(CODE, message);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ThesisTopic other)) return false;
        return Objects.equals(uuid, other.uuid);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(uuid);
    }
}
