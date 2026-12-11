package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CompanyUpdateDTO(
        @NotBlank @Size(max = 150)
        String name,

        @VatNumber
        String vatNumber,

        @Size(max = 5_000)
        String description,

        @Size(max = 5_000)
        String mission,

        @Size(max = 255)
        @Pattern(regexp = "^(https?://\\S+)?$", message = "must start with http:// or https://")
        String website,

        @Email @Size(max = 150)
        String email,

        @Size(max = 30)
        @Pattern(regexp = "^[0-9+ ()-]*$", message = "digits, spaces, + ( ) - only")
        String phone,

        @Size(max = 255)
        String address,

        Long cityId,

        Long sizeId,

        @NotNull @Size(max = 5)
        List<Long> sectorIds,

        @NotNull @Size(max = 20)
        List<Long> officeCityIds,
        @NotNull @Size(max = 30)
        List<@NotNull Long> technologyIds
) {
}
