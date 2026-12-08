package gr.aueb.cf.hireflow.dto;

import java.time.Instant;
import java.util.List;

public record ApplicationReadOnlyDTO(
        String uuid,
        String postingUuid,
        String postingTitle,
        String postingStatus,
        Long companyId,
        String companyName,
        UserSummaryDTO candidate,
        String candidateEmail,
        String status,
        String coverLetter,
        String cvFileName,
        long cvSizeBytes,
        List<StatusChangeDTO> history,
        List<InterviewReadOnlyDTO> interviews,
        List<String> availableActions,
        Instant submittedAt
) {
}
