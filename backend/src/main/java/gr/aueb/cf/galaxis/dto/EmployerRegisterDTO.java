package gr.aueb.cf.galaxis.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Objects;

public record EmployerRegisterDTO(

        @NotBlank
        @Pattern(regexp = UsernameRule.REGEX, message = UsernameRule.MESSAGE)
        String username,

        @NotBlank @Email @Size(max = 150)
        String email,

        @NotNull
        @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE)
        String password,

        @NotNull
        String confirmPassword,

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

        @NotBlank @Size(max = 100)
        String verificationToken,

        @Pattern(regexp = MailLanguage.REGEX, message = MailLanguage.MESSAGE)
        String language
) {
    @JsonIgnore
    @AssertTrue(message = "the two passwords must be the same")
    public boolean isPasswordConfirmed() {
        return Objects.equals(password, confirmPassword);
    }

    public EmployerSignupDTO details() {
        return new EmployerSignupDTO(username, email, firstname, lastname, companyName, vatNumber, cityId, website,
                language);
    }
}
