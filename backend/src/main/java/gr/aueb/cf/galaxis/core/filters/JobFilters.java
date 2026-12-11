package gr.aueb.cf.galaxis.core.filters;

import gr.aueb.cf.galaxis.model.EmploymentType;
import gr.aueb.cf.galaxis.model.JobPostingStatus;
import gr.aueb.cf.galaxis.model.WorkMode;

import java.util.List;

public record JobFilters(
        String q,
        List<Long> categoryId,
        List<Long> technologyId,
        Long companyId,
        WorkMode workMode,
        EmploymentType employmentType,
        String location,
        JobPostingStatus status,
        Boolean mine
) {
}
