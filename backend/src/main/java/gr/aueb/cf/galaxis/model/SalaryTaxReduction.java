package gr.aueb.cf.galaxis.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "salary_tax_reductions")
public class SalaryTaxReduction extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rate_year_id", nullable = false, updatable = false)
    private SalaryRateYear rateYear;

    @Column(name = "children", nullable = false)
    private int children;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "phase_out_from", precision = 12, scale = 2)
    private BigDecimal phaseOutFrom;

    @Column(name = "phase_out_per_1000", nullable = false, precision = 10, scale = 2)
    private BigDecimal phaseOutPer1000;

    SalaryTaxReduction(SalaryRateYear rateYear, int children, BigDecimal amount, BigDecimal phaseOutFrom,
                       BigDecimal phaseOutPer1000) {
        this.rateYear = rateYear;
        this.children = children;
        this.amount = amount;
        this.phaseOutFrom = phaseOutFrom;
        this.phaseOutPer1000 = phaseOutPer1000;
    }
}
