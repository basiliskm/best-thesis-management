package gr.aueb.cf.best.dto;

import gr.aueb.cf.best.model.AcademicRank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfessorInsertDTO(

        @NotBlank @Email @Size(max = 150)
        String email,

        @NotNull
        @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE)
        String password,

        @NotBlank @Size(max = 100)
        String firstname,

        @NotBlank @Size(max = 100)
        String lastname,

        @NotNull
        AcademicRank academicRank,

        @NotNull
        Long departmentId
) {
}
