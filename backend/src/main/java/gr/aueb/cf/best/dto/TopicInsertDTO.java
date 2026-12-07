package gr.aueb.cf.best.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TopicInsertDTO(

        @NotBlank @Size(max = 200)
        String title,

        @NotBlank @Size(max = 10_000)
        String description,

        @NotBlank @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "must look like 2026-2027")
        String academicYear,

        @Min(1) @Max(10)
        int maxStudents
) {
}
