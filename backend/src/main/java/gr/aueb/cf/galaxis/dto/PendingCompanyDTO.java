package gr.aueb.cf.galaxis.dto;

import java.time.Instant;

public record PendingCompanyDTO(Long id, String name, String vatNumber, String city, String cityEl, String website,
                                Instant created, UserSummaryDTO requestedBy) {
}
