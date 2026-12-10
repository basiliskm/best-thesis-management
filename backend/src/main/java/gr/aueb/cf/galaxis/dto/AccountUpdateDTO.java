package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// Η εργασιακή κατάσταση και οι ειδικότητες αφορούν μόνο τον υποψήφιο.
public record AccountUpdateDTO(
        @NotBlank @Size(max = 100)
        String firstname,
        @NotBlank @Size(max = 100)
        String lastname,
        Long employmentStatusId,
        @Size(max = 3)
        List<@NotNull Long> jobCategoryIds
) {
}
