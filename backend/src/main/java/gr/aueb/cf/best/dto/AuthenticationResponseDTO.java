package gr.aueb.cf.best.dto;

public record AuthenticationResponseDTO(String token, long expiresIn, UserReadOnlyDTO user) {
}
