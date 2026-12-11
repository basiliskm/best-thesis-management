package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SalaryTaxReductionDTO(
        @Min(0) @Max(20) int children,
        @NotNull @DecimalMin("0") BigDecimal amount,
        @DecimalMin("0") BigDecimal phaseOutFrom,
        @DecimalMin("0") BigDecimal phaseOutPer1000) {
}
