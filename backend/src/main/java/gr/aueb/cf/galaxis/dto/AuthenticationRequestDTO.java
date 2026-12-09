package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthenticationRequestDTO(
        @NotBlank @Size(max = 150) String username,
        @NotBlank @Size(max = 200) String password
) {
}
