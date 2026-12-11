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
@Table(name = "salary_tax_brackets")
public class SalaryTaxBracket extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rate_year_id", nullable = false, updatable = false)
    private SalaryRateYear rateYear;

    @Column(name = "max_age")
    private Integer maxAge;

    @Column(name = "children", nullable = false)
    private int children;

    @Column(name = "up_to", precision = 12, scale = 2)
    private BigDecimal upTo;

    @Column(name = "rate_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal ratePct;

    SalaryTaxBracket(SalaryRateYear rateYear, Integer maxAge, int children, BigDecimal upTo, BigDecimal ratePct) {
        this.rateYear = rateYear;
        this.maxAge = maxAge;
        this.children = children;
        this.upTo = upTo;
        this.ratePct = ratePct;
    }
}
