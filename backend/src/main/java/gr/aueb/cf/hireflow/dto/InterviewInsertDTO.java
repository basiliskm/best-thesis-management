package gr.aueb.cf.hireflow.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record InterviewInsertDTO(
        @NotNull(message = "Choose a date and time")
        @Future(message = "The interview must be in the future")
        Instant scheduledAt,

        @Size(max = 255, message = "At most 255 characters")
        String location,

        @Size(max = 2000, message = "At most 2000 characters")
        String notes
) {
}
