package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record SalaryTaxBracketDTO(
        @Min(18) @Max(100) Integer maxAge,
        @Min(0) @Max(20) int children,
        @Positive BigDecimal upTo,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal ratePct) {
}
