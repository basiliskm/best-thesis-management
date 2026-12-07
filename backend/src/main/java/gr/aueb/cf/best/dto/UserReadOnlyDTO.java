package gr.aueb.cf.best.dto;

public record UserReadOnlyDTO(
        String uuid,
        String email,
        String firstname,
        String lastname,
        String role,
        boolean active
) {
}
