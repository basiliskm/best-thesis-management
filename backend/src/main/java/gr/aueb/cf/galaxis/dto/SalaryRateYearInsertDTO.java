package gr.aueb.cf.galaxis.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalaryRateYearInsertDTO(
        @NotNull @Min(2000) @Max(2100) Integer taxYear,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal employeePct,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal employerPct,
        @NotNull @Positive BigDecimal contributionCeiling,
        @Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$") String sourceUrl,
        LocalDate checkedOn,
        @NotEmpty List<@Valid @NotNull SalaryTaxBracketDTO> brackets,
        @NotEmpty List<@Valid @NotNull SalaryTaxReductionDTO> reductions) {
}
