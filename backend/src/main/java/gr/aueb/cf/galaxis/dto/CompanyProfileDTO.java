package gr.aueb.cf.galaxis.dto;

import java.util.List;

public record CompanyProfileDTO(
        Long id,
        String name,
        String description,
        String mission,
        String website,
        String email,
        String phone,
        String address,
        String vatNumber,
        String logo,
        CodeListValueDTO city,
        CodeListValueDTO size,
        List<CodeListValueDTO> sectors,
        List<CodeListValueDTO> offices,
        String approval,
        List<CodeListValueDTO> technologies,
        boolean editable,
        List<CompanyJobDTO> openJobs
) {
}
