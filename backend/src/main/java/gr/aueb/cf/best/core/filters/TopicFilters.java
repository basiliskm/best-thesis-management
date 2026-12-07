package gr.aueb.cf.best.core.filters;

import gr.aueb.cf.best.model.TopicStatus;

import java.util.UUID;

public record TopicFilters(
        String q,
        Long departmentId,
        UUID supervisorUuid,
        String academicYear,
        TopicStatus status,
        Boolean mine
) {
}
