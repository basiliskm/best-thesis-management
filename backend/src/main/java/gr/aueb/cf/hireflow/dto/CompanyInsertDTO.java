package gr.aueb.cf.hireflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyInsertDTO(

        @NotBlank @Size(max = 150)
        String name,

        @Size(max = 5_000)
        String description,

        @Size(max = 255)
        @Pattern(regexp = "^https?://\\S+$", message = "must start with http:// or https://")
        String website
) {
}
