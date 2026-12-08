package gr.aueb.cf.galaxis.dto;

public record AuthenticationResponseDTO(String token, long expiresIn, UserReadOnlyDTO user) {
}
