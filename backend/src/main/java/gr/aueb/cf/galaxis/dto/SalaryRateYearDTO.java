package gr.aueb.cf.galaxis.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalaryRateYearDTO(
        int taxYear,
        BigDecimal employeePct,
        BigDecimal employerPct,
        BigDecimal contributionCeiling,
        String sourceUrl,
        LocalDate checkedOn,
        boolean active,
        List<SalaryTaxBracketDTO> brackets,
        List<SalaryTaxReductionDTO> reductions) {
}
