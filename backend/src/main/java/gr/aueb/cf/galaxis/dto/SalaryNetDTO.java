package gr.aueb.cf.galaxis.dto;

import java.math.BigDecimal;

public record SalaryNetDTO(BigDecimal grossAnnual, BigDecimal netAnnual, BigDecimal netPerPayment) {
}
