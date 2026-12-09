package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerificationCodeDTO(

        @NotBlank
        @Pattern(regexp = "[0-9]{5}", message = "5 digits")
        String code
) {
}
