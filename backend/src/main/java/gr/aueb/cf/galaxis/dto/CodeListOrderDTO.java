package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CodeListOrderDTO(
        @NotEmpty
        List<@NotNull Long> valueIds
) {
}
