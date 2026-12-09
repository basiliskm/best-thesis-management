package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CandidateSignupDTO(

        @NotBlank
        @Pattern(regexp = UsernameRule.REGEX, message = UsernameRule.MESSAGE)
        String username,

        @NotBlank @Email @Size(max = 150)
        String email,

        @NotBlank @Size(max = 100)
        String firstname,

        @NotBlank @Size(max = 100)
        String lastname,

        @NotNull
        Long employmentStatusId,

        @NotNull
        Long jobCategoryId,

        @Pattern(regexp = MailLanguage.REGEX, message = MailLanguage.MESSAGE)
        String language
) {
}
