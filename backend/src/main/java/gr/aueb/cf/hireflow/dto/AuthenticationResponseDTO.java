package gr.aueb.cf.hireflow.dto;

public record AuthenticationResponseDTO(String token, long expiresIn, UserReadOnlyDTO user) {
}
