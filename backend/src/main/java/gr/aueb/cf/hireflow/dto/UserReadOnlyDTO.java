package gr.aueb.cf.hireflow.dto;

public record UserReadOnlyDTO(
        String uuid,
        String email,
        String firstname,
        String lastname,
        String role,
        boolean active
) {
}
