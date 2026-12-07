package gr.aueb.cf.best.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StudentRegisterDTO(

        @NotBlank @Email @Size(max = 150)
        String email,

        @NotNull
        @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE)
        String password,

        @NotBlank @Size(max = 100)
        String firstname,

        @NotBlank @Size(max = 100)
        String lastname,

        @NotBlank @Pattern(regexp = "^[A-Za-z0-9]{3,20}$", message = "3-20 letters or digits")
        String registrationNumber,

        @NotNull
        Long departmentId
) {
}
