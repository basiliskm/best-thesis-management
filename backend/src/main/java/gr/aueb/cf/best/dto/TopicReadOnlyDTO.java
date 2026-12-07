package gr.aueb.cf.best.dto;

import java.time.Instant;

public record TopicReadOnlyDTO(
        String uuid,
        String title,
        String description,
        UserSummaryDTO supervisor,
        UserSummaryDTO proposedBy,
        Long departmentId,
        String departmentName,
        String academicYear,
        int maxStudents,
        String origin,
        String status,
        Instant createdAt
) {
}
