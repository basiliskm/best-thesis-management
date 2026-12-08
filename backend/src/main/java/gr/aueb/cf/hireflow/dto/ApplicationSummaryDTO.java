package gr.aueb.cf.hireflow.dto;

import java.time.Instant;

public record ApplicationSummaryDTO(
        String uuid,
        String postingUuid,
        String postingTitle,
        String companyName,
        UserSummaryDTO candidate,
        String status,
        Instant submittedAt,
        Instant lastUpdate
) {
}
