package gr.aueb.cf.galaxis.dto;

import java.util.List;

public record UserReadOnlyDTO(
        String uuid,
        String username,
        String email,
        String firstname,
        String lastname,
        String type,
        boolean admin,
        boolean active,
        String employmentStatus,
        List<String> jobCategories,
        UserCompanyDTO company,
        String avatar
) {
}
