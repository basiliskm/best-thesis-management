package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CodeListValueInsertDTO(
        @NotBlank @Size(max = 200)
        String description,

        @Size(max = 200)
        String descriptionEl,

        @Pattern(regexp = "^[a-z0-9-]{1,40}$")
        String icon,

        @Min(0) @Max(400)
        Integer mapX,

        @Min(0) @Max(340)
        Integer mapY,
        Long groupId
) {
    @AssertTrue(message = "mapX and mapY go together")
    public boolean isMapPositionComplete() {
        return (mapX == null) == (mapY == null);
    }
}
