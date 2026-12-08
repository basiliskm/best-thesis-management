package gr.aueb.cf.hireflow.dto;

import java.time.Instant;

public record StatusChangeDTO(
        String fromStatus,
        String toStatus,
        UserSummaryDTO changedBy,
        Instant changedAt,
        String comment
) {
}
