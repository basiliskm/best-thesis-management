package gr.aueb.cf.hireflow.core.filters;

import gr.aueb.cf.hireflow.model.EmploymentType;
import gr.aueb.cf.hireflow.model.JobPostingStatus;
import gr.aueb.cf.hireflow.model.WorkMode;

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
