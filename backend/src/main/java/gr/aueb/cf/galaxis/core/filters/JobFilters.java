package gr.aueb.cf.galaxis.core.filters;

import gr.aueb.cf.galaxis.model.EmploymentType;
import gr.aueb.cf.galaxis.model.JobPostingStatus;
import gr.aueb.cf.galaxis.model.WorkMode;

public record JobFilters(
        String q,
        Long categoryId,
        Long companyId,
        WorkMode workMode,
        EmploymentType employmentType,
        String location,
        JobPostingStatus status,
        Boolean mine
) {
}
