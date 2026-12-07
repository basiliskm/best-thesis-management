package gr.aueb.cf.best.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TopicUpdateDTO(

        @NotBlank @Size(max = 200)
        String title,

        @NotBlank @Size(max = 10_000)
        String description,

        @Min(1) @Max(10)
        int maxStudents
) {
}
