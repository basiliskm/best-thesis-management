package gr.aueb.cf.galaxis.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalaryCalculationDTO(
        int taxYear,
        String sourceUrl,
        LocalDate checkedOn,
        BigDecimal employeePct,
        BigDecimal employerPct,
        int payments,
        BigDecimal grossAnnual,
        BigDecimal grossPerPayment,
        BigDecimal employeeContributions,
        BigDecimal taxableIncome,
        List<Bracket> brackets,
        BigDecimal taxBeforeReduction,
        BigDecimal taxReduction,
        BigDecimal incomeTax,
        BigDecimal netAnnual,
        BigDecimal netPerPayment,
        BigDecimal employerContributions,
        BigDecimal employerCost) {

    public record Bracket(BigDecimal from, BigDecimal upTo, BigDecimal ratePct, BigDecimal taxed, BigDecimal tax) {
    }
}
