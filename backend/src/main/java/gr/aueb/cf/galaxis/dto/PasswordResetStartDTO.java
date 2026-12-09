package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordResetStartDTO(

        @NotBlank @Email @Size(max = 150)
        String email,

        @Pattern(regexp = MailLanguage.REGEX, message = MailLanguage.MESSAGE)
        String language
) {
}
