package gr.aueb.cf.hireflow.dto;

import java.time.Instant;

public record InterviewReadOnlyDTO(
        int roundNumber,
        Instant scheduledAt,
        String location,
        String notes,
        UserSummaryDTO scheduledBy
) {
}
