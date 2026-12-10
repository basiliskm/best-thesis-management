package gr.aueb.cf.galaxis.dto;

import java.util.List;

public record CompanyReadOnlyDTO(Long id, String name, String description, String website, List<Long> cityIds, String logo) {
}
