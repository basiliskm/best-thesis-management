package gr.aueb.cf.galaxis.model;

import java.time.LocalDate;

public record JobPostingDetails(
        String title,
        String description,
        CodeListValue category,
        String location,
        WorkMode workMode,
        EmploymentType employmentType,
        Integer salaryMin,
        Integer salaryMax,
        int openings,
        LocalDate applicationDeadline
) {
}
