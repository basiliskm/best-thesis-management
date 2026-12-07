package gr.aueb.cf.best.specification;

import gr.aueb.cf.best.core.filters.TopicFilters;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.ThesisTopic;
import gr.aueb.cf.best.model.TopicOrigin;
import gr.aueb.cf.best.model.TopicStatus;
import gr.aueb.cf.best.model.User;
import org.springframework.data.jpa.domain.Specification;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

public final class TopicSpecification {
    private static final Set<TopicStatus> PUBLIC_STATUSES = EnumSet.of(TopicStatus.OPEN, TopicStatus.ASSIGNED);

    private static final Specification<ThesisTopic> ANY = (root, query, cb) -> cb.conjunction();

    private TopicSpecification() {
    }

    public static Specification<ThesisTopic> build(TopicFilters filters, User viewer) {
        return Specification.allOf(
                visibleTo(viewer),
                textContains(filters.q()),
                inDepartment(filters.departmentId()),
                supervisedBy(filters.supervisorUuid()),
                inAcademicYear(filters.academicYear()),
                hasStatus(filters.status()),
                Boolean.TRUE.equals(filters.mine()) ? supervisorIs(viewer) : ANY
        );
    }

    public static Specification<ThesisTopic> visibleTo(User viewer) {
        if (viewer.hasRole(Role.ADMIN)) {
            return ANY;
        }
        Specification<ThesisTopic> publicCatalogue = (root, query, cb) -> cb.and(
                cb.equal(root.get("origin"), TopicOrigin.CATALOGUE),
                root.get("status").in(PUBLIC_STATUSES));

        Specification<ThesisTopic> own = viewer.hasRole(Role.PROFESSOR)
                ? supervisorIs(viewer)
                : (root, query, cb) -> cb.equal(root.get("proposedBy"), viewer);

        return publicCatalogue.or(own);
    }

    public static Specification<ThesisTopic> supervisorIs(User user) {
        return (root, query, cb) -> cb.equal(root.get("supervisor"), user);
    }

    public static Specification<ThesisTopic> textContains(String q) {
        if (q == null || q.isBlank()) return ANY;
        String pattern = "%" + escapeLike(q.strip().toLowerCase()) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("description")), pattern, '\\'));
    }

    public static Specification<ThesisTopic> inDepartment(Long departmentId) {
        return departmentId == null ? ANY
                : (root, query, cb) -> cb.equal(root.get("department").get("id"), departmentId);
    }

    public static Specification<ThesisTopic> supervisedBy(UUID supervisorUuid) {
        return supervisorUuid == null ? ANY
                : (root, query, cb) -> cb.equal(root.get("supervisor").get("uuid"), supervisorUuid);
    }

    public static Specification<ThesisTopic> inAcademicYear(String academicYear) {
        return academicYear == null || academicYear.isBlank() ? ANY
                : (root, query, cb) -> cb.equal(root.get("academicYear"), academicYear.strip());
    }

    public static Specification<ThesisTopic> hasStatus(TopicStatus status) {
        return status == null ? ANY : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
