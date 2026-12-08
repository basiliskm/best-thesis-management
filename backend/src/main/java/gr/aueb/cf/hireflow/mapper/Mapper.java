package gr.aueb.cf.hireflow.mapper;

import gr.aueb.cf.hireflow.dto.ApplicationReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.ApplicationRefDTO;
import gr.aueb.cf.hireflow.dto.ApplicationSummaryDTO;
import gr.aueb.cf.hireflow.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.CompanyReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.InterviewReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.JobPostingReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.StatusChangeDTO;
import gr.aueb.cf.hireflow.dto.UserReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.UserSummaryDTO;
import gr.aueb.cf.hireflow.model.Application;
import gr.aueb.cf.hireflow.model.ApplicationAction;
import gr.aueb.cf.hireflow.model.ApplicationStatusChange;
import gr.aueb.cf.hireflow.model.Category;
import gr.aueb.cf.hireflow.model.Company;
import gr.aueb.cf.hireflow.model.Interview;
import gr.aueb.cf.hireflow.model.JobPosting;
import gr.aueb.cf.hireflow.model.StoredFile;
import gr.aueb.cf.hireflow.model.User;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class Mapper {
    public UserReadOnlyDTO mapToUserReadOnlyDTO(User user) {
        return new UserReadOnlyDTO(
                user.getUuid().toString(),
                user.getEmail(),
                user.getFirstname(),
                user.getLastname(),
                user.getRole().name(),
                user.isActive());
    }

    public UserSummaryDTO mapToUserSummaryDTO(User user) {
        return user == null ? null : new UserSummaryDTO(user.getUuid().toString(), user.getFullName());
    }

    public CompanyReadOnlyDTO mapToCompanyReadOnlyDTO(Company company) {
        return new CompanyReadOnlyDTO(company.getId(), company.getName(), company.getDescription(), company.getWebsite());
    }

    public CategoryReadOnlyDTO mapToCategoryReadOnlyDTO(Category category) {
        return new CategoryReadOnlyDTO(category.getId(), category.getName());
    }

    public JobPostingReadOnlyDTO mapToJobPostingReadOnlyDTO(JobPosting posting, LocalDate today) {
        return mapToJobPostingReadOnlyDTO(posting, today, null);
    }

    public JobPostingReadOnlyDTO mapToJobPostingReadOnlyDTO(JobPosting posting, LocalDate today, Company viewerCompany) {
        return new JobPostingReadOnlyDTO(
                posting.getUuid().toString(),
                posting.getTitle(),
                posting.getDescription(),
                posting.getCompany().getId(),
                posting.getCompany().getName(),
                posting.getCategory().getId(),
                posting.getCategory().getName(),
                posting.getLocation(),
                posting.getWorkMode().name(),
                posting.getEmploymentType().name(),
                posting.getSalaryMin(),
                posting.getSalaryMax(),
                posting.getOpenings(),
                posting.getApplicationDeadline(),
                posting.getStatus().name(),
                posting.isAcceptingApplications(today),
                viewerCompany != null && posting.belongsTo(viewerCompany),
                mapToUserSummaryDTO(posting.getCreatedBy()),
                posting.getCreatedAt(),
                null);
    }

    public ApplicationRefDTO mapToApplicationRefDTO(Application application) {
        return new ApplicationRefDTO(application.getUuid().toString(), application.getStatus().name());
    }

    public ApplicationSummaryDTO mapToApplicationSummaryDTO(Application application) {
        return new ApplicationSummaryDTO(
                application.getUuid().toString(),
                application.getPosting().getUuid().toString(),
                application.getPosting().getTitle(),
                application.getCompany().getName(),
                mapToUserSummaryDTO(application.getCandidate()),
                application.getStatus().name(),
                application.getCreatedAt(),
                application.getUpdatedAt());
    }

    public ApplicationReadOnlyDTO mapToApplicationReadOnlyDTO(Application application,
                                                              ApplicationAction.Side viewerSide) {
        JobPosting posting = application.getPosting();
        StoredFile cv = application.getCv();
        return new ApplicationReadOnlyDTO(
                application.getUuid().toString(),
                posting.getUuid().toString(),
                posting.getTitle(),
                posting.getStatus().name(),
                application.getCompany().getId(),
                application.getCompany().getName(),
                mapToUserSummaryDTO(application.getCandidate()),
                application.getCandidate().getEmail(),
                application.getStatus().name(),
                application.getCoverLetter(),
                cv.fileName(),
                cv.sizeBytes(),
                application.getStatusChanges().stream().map(this::mapToStatusChangeDTO).toList(),
                application.getInterviews().stream().map(this::mapToInterviewReadOnlyDTO).toList(),
                ApplicationAction.availableFor(application.getStatus(), viewerSide).stream().map(Enum::name).toList(),
                application.getCreatedAt());
    }

    public StatusChangeDTO mapToStatusChangeDTO(ApplicationStatusChange change) {
        return new StatusChangeDTO(
                change.getFromStatus() == null ? null : change.getFromStatus().name(),
                change.getToStatus().name(),
                mapToUserSummaryDTO(change.getChangedBy()),
                change.getChangedAt(),
                change.getComment());
    }

    public InterviewReadOnlyDTO mapToInterviewReadOnlyDTO(Interview interview) {
        return new InterviewReadOnlyDTO(
                interview.getRoundNumber(),
                interview.getScheduledAt(),
                interview.getLocation(),
                interview.getNotes(),
                mapToUserSummaryDTO(interview.getScheduledBy()));
    }
}
