package gr.aueb.cf.hireflow.dto;

import java.time.Instant;
import java.time.LocalDate;

public record JobPostingReadOnlyDTO(
        String uuid,
        String title,
        String description,
        Long companyId,
        String companyName,
        Long categoryId,
        String categoryName,
        String location,
        String workMode,
        String employmentType,
        Integer salaryMin,
        Integer salaryMax,
        int openings,
        LocalDate applicationDeadline,
        String status,
        boolean acceptingApplications,
        UserSummaryDTO createdBy,
        Instant createdAt
) {
}
