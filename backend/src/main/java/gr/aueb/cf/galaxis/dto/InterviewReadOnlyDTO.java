package gr.aueb.cf.galaxis.dto;

import java.time.Instant;

public record InterviewReadOnlyDTO(
        int roundNumber,
        Instant scheduledAt,
        String location,
        String notes,
        UserSummaryDTO scheduledBy
) {
}
