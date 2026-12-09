package gr.aueb.cf.galaxis.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Objects;

public record PasswordResetDTO(

        @NotBlank @Size(max = 100)
        String verificationToken,

        @NotNull
        @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE)
        String password,

        @NotNull
        String confirmPassword
) {
    @JsonIgnore
    @AssertTrue(message = "the two passwords must be the same")
    public boolean isPasswordConfirmed() {
        return Objects.equals(password, confirmPassword);
    }
}
