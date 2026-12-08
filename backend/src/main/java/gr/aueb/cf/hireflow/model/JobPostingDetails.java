package gr.aueb.cf.hireflow.model;

import java.time.LocalDate;

public record JobPostingDetails(
        String title,
        String description,
        Category category,
        String location,
        WorkMode workMode,
        EmploymentType employmentType,
        Integer salaryMin,
        Integer salaryMax,
        int openings,
        LocalDate applicationDeadline
) {
}
