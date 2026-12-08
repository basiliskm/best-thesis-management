package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryInsertDTO(@NotBlank @Size(max = 100) String name) {
}
