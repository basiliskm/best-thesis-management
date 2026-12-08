package gr.aueb.cf.galaxis.dto;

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
