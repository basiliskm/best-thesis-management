package gr.aueb.cf.galaxis.dto;

import java.util.List;

public record ApprovalsDTO(List<PendingCompanyDTO> companies, List<PendingMemberDTO> members) {
}
