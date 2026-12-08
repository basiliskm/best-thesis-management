package gr.aueb.cf.hireflow.dto;

import java.util.Map;

public record JobStatsDTO(
        String postingUuid,
        String postingStatus,
        int openings,
        long hired,
        long openOffers,
        long remainingOpenings,
        long totalApplications,
        Map<String, Long> applicationsByStatus
) {
}
