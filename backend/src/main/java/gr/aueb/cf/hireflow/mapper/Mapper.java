package gr.aueb.cf.hireflow.mapper;

import gr.aueb.cf.hireflow.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.CompanyReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.JobPostingReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.UserReadOnlyDTO;
import gr.aueb.cf.hireflow.dto.UserSummaryDTO;
import gr.aueb.cf.hireflow.model.Category;
import gr.aueb.cf.hireflow.model.Company;
import gr.aueb.cf.hireflow.model.JobPosting;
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
                mapToUserSummaryDTO(posting.getCreatedBy()),
                posting.getCreatedAt());
    }
}
