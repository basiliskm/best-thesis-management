package gr.aueb.cf.galaxis.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Οι συντελεστές ενός έτους, όπως τους δίνει ο admin· ο ίδιος τύπος για νέο έτος και για αλλαγή.
public record SalaryRates(
        BigDecimal employeePct,
        BigDecimal employerPct,
        BigDecimal contributionCeiling,
        String sourceUrl,
        LocalDate checkedOn,
        List<Bracket> brackets,
        List<Reduction> reductions) {

    public record Bracket(Integer maxAge, int children, BigDecimal upTo, BigDecimal ratePct) {
    }

    public record Reduction(int children, BigDecimal amount, BigDecimal phaseOutFrom, BigDecimal phaseOutPer1000) {
    }
}
