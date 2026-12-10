package gr.aueb.cf.galaxis.dto;

import java.time.Instant;

public record PendingMemberDTO(UserSummaryDTO user, String email, Long companyId, String companyName,
                               Instant created) {
}
