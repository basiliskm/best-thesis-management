package gr.aueb.cf.galaxis.specification;

import gr.aueb.cf.galaxis.core.filters.JobFilters;
import gr.aueb.cf.galaxis.model.Application;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.EmploymentType;
import gr.aueb.cf.galaxis.model.JobPosting;
import gr.aueb.cf.galaxis.model.JobPostingTechnology;
import gr.aueb.cf.galaxis.model.JobPostingStatus;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.WorkMode;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.UUID;

public final class JobSpecification {
    private static final Specification<JobPosting> ANY = (root, query, cb) -> cb.conjunction();

    private static final Specification<JobPosting> NONE = (root, query, cb) -> cb.disjunction();

    private JobSpecification() {
    }

    public static Specification<JobPosting> build(JobFilters filters, User viewer, Company viewerCompany) {
        return Specification.allOf(
                visibleTo(viewer, viewerCompany),
                textContains(filters.q()),
                inCategory(filters.categoryId()),
                usesAnyTechnology(filters.technologyId()),
                ofCompany(filters.companyId()),
                hasWorkMode(filters.workMode()),
                hasEmploymentType(filters.employmentType()),
                locationContains(filters.location()),
                hasStatus(filters.status()),
                Boolean.TRUE.equals(filters.mine()) ? mine(viewer, viewerCompany) : ANY
        );
    }

    public static Specification<JobPosting> visibleTo(User viewer, Company viewerCompany) {
        if (viewer.hasRole(Role.ADMIN)) {
            return ANY;
        }
        Specification<JobPosting> open = hasStatus(JobPostingStatus.OPEN);
        return viewer.hasRole(Role.RECRUITER)
                ? open.or(companyIs(viewerCompany))
                : open.or(appliedBy(viewer));
    }

    public static Specification<JobPosting> hasUuid(UUID uuid) {
        return (root, query, cb) -> cb.equal(root.get("uuid"), uuid);
    }

    public static Specification<JobPosting> mine(User viewer, Company viewerCompany) {
        if (viewer.hasRole(Role.RECRUITER)) {
            return companyIs(viewerCompany);
        }
        return viewer.hasRole(Role.CANDIDATE) ? appliedBy(viewer) : ANY;
    }

    public static Specification<JobPosting> companyIs(Company company) {
        return company == null ? NONE : (root, query, cb) -> cb.equal(root.get("company"), company);
    }

    public static Specification<JobPosting> appliedBy(User candidate) {
        return (root, query, cb) -> {
            Subquery<Long> applied = query.subquery(Long.class);
            Root<Application> application = applied.from(Application.class);
            applied.select(application.get("id")).where(
                    cb.equal(application.get("posting"), root),
                    cb.equal(application.get("candidate"), candidate));
            return cb.exists(applied);
        };
    }

    public static Specification<JobPosting> textContains(String q) {
        if (q == null || q.isBlank()) return ANY;
        String pattern = "%" + escapeLike(q.strip().toLowerCase()) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("description")), pattern, '\\'),
                cb.like(cb.lower(root.get("company").get("name")), pattern, '\\'));
    }

    public static Specification<JobPosting> locationContains(String location) {
        if (location == null || location.isBlank()) return ANY;
        String pattern = "%" + escapeLike(location.strip().toLowerCase()) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("location")), pattern, '\\');
    }

    public static Specification<JobPosting> inCategory(List<Long> categoryIds) {
        return categoryIds == null || categoryIds.isEmpty() ? ANY
                : (root, query, cb) -> root.get("category").get("id").in(categoryIds);
    }

    // Αρκεί μία από τις τεχνολογίες. Υποερώτημα και όχι join, για να μη βγαίνει η αγγελία δύο φορές.
    public static Specification<JobPosting> usesAnyTechnology(List<Long> technologyIds) {
        if (technologyIds == null || technologyIds.isEmpty()) return ANY;
        return (root, query, cb) -> {
            Subquery<Long> asked = query.subquery(Long.class);
            Root<JobPostingTechnology> row = asked.from(JobPostingTechnology.class);
            asked.select(row.get("id")).where(
                    cb.equal(row.get("posting"), root),
                    row.get("technology").get("id").in(technologyIds));
            return cb.exists(asked);
        };
    }

    public static Specification<JobPosting> ofCompany(Long companyId) {
        return companyId == null ? ANY
                : (root, query, cb) -> cb.equal(root.get("company").get("id"), companyId);
    }

    public static Specification<JobPosting> hasWorkMode(WorkMode workMode) {
        return workMode == null ? ANY : (root, query, cb) -> cb.equal(root.get("workMode"), workMode);
    }

    public static Specification<JobPosting> hasEmploymentType(EmploymentType type) {
        return type == null ? ANY : (root, query, cb) -> cb.equal(root.get("employmentType"), type);
    }

    public static Specification<JobPosting> hasStatus(JobPostingStatus status) {
        return status == null ? ANY : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
