package gr.aueb.cf.galaxis.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * amount = μικτά (GROSS) ή καθαρά (NET), ανά μισθό (MONTHLY) ή ανά έτος (ANNUAL).
 * Με 14 μισθούς ο «μηνιαίος» είναι ένας από τους 14 (δώρα και επίδομα αδείας μέσα).
 */
public record SalaryCalculationRequestDTO(
        @NotNull @Positive @DecimalMax("10000000") BigDecimal amount,
        @NotNull Basis basis,
        @NotNull Period period,
        @NotNull @Min(12) @Max(14) Integer payments,
        @NotNull @Min(0) @Max(20) Integer children,
        @NotNull @Min(15) @Max(100) Integer age) {

    public enum Basis { GROSS, NET }

    public enum Period { MONTHLY, ANNUAL }
}
