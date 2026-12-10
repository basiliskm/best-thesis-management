package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EmployerSignupDTO(

        @NotBlank
        @Pattern(regexp = UsernameRule.REGEX, message = UsernameRule.MESSAGE)
        String username,

        @NotBlank @Email @Size(max = 150)
        String email,

        @NotBlank @Size(max = 100)
        String firstname,

        @NotBlank @Size(max = 100)
        String lastname,

        @NotBlank @Size(max = 150)
        String companyName,

        @NotBlank @VatNumber
        String vatNumber,

        @NotNull
        Long cityId,

        @Size(max = 255)
        @Pattern(regexp = "^(https?://\\S+)?$", message = "must start with http:// or https://")
        String website,

        @Pattern(regexp = MailLanguage.REGEX, message = MailLanguage.MESSAGE)
        String language
) {
}
