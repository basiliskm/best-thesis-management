package gr.aueb.cf.galaxis.dto;

public record UserReadOnlyDTO(
        String uuid,
        String username,
        String email,
        String firstname,
        String lastname,
        String role,
        boolean active,
        String employmentStatus,
        String jobCategory
) {
}
