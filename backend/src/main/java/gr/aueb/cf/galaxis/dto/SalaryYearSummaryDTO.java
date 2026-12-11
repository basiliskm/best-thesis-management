package gr.aueb.cf.galaxis.dto;

import java.time.LocalDate;

public record SalaryYearSummaryDTO(int taxYear, boolean active, LocalDate checkedOn) {
}
