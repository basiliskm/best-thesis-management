package gr.aueb.cf.galaxis.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Μικτά → καθαρά για μισθωτό, με τους συντελεστές ενός έτους. Ο κανόνας ζει μόνο εδώ: η σελίδα του
 * υπολογιστή και το «≈ καθαρά» των αγγελιών καλούν αυτό.
 */
public record SalaryCalculation(
        int payments,
        BigDecimal grossAnnual,
        BigDecimal employeeContributions,
        BigDecimal taxableIncome,
        List<BracketUse> brackets,
        BigDecimal taxBeforeReduction,
        BigDecimal taxReduction,
        BigDecimal incomeTax,
        BigDecimal netAnnual,
        BigDecimal employerContributions) {

    public record BracketUse(BigDecimal from, BigDecimal upTo, BigDecimal ratePct, BigDecimal taxed, BigDecimal tax) {
    }

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    public BigDecimal grossPerPayment() {
        return divide(grossAnnual, payments);
    }

    public BigDecimal netPerPayment() {
        return divide(netAnnual, payments);
    }

    public BigDecimal employerCost() {
        return grossAnnual.add(employerContributions);
    }

    public static SalaryCalculation fromGross(SalaryRateYear year, BigDecimal grossAnnual, int payments,
                                              int children, int age) {
        BigDecimal perPayment = divide(grossAnnual, payments);
        BigDecimal insured = perPayment.min(year.getContributionCeiling());
        BigDecimal employee = money(percent(insured, year.getEmployeePct()).multiply(BigDecimal.valueOf(payments)));
        BigDecimal employer = money(percent(insured, year.getEmployerPct()).multiply(BigDecimal.valueOf(payments)));
        BigDecimal taxable = grossAnnual.subtract(employee).max(BigDecimal.ZERO);

        List<BracketUse> uses = new ArrayList<>();
        BigDecimal from = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        for (SalaryTaxBracket b : scaleFor(year, age, children)) {
            BigDecimal room = b.getUpTo() == null ? taxable : b.getUpTo().subtract(from);
            BigDecimal taxed = taxable.subtract(from).max(BigDecimal.ZERO).min(room.max(BigDecimal.ZERO));
            BigDecimal bracketTax = money(percent(taxed, b.getRatePct()));
            uses.add(new BracketUse(from, b.getUpTo(), b.getRatePct(), money(taxed), bracketTax));
            tax = tax.add(bracketTax);
            if (b.getUpTo() == null) {
                break;
            }
            from = b.getUpTo();
        }

        BigDecimal reduction = money(reductionFor(year, children, taxable)).min(tax);
        BigDecimal incomeTax = tax.subtract(reduction);
        BigDecimal net = grossAnnual.subtract(employee).subtract(incomeTax);
        return new SalaryCalculation(payments, money(grossAnnual), employee, money(taxable), uses, tax, reduction,
                incomeTax, money(net), employer);
    }

    // Καθαρά → μικτά: τα καθαρά μεγαλώνουν πάντα με τα μικτά, άρα η διχοτόμηση στα λεπτά βρίσκει το
    // μικρότερο μικτό που δίνει τουλάχιστον τα ζητούμενα καθαρά, με τον ίδιο κανόνα.
    public static SalaryCalculation fromNet(SalaryRateYear year, BigDecimal netAnnual, int payments,
                                            int children, int age) {
        long low = netAnnual.movePointRight(2).longValue();
        long high = low * 3 + 100_000;
        while (low < high) {
            long middle = (low + high) / 2;
            BigDecimal net = fromGross(year, BigDecimal.valueOf(middle, 2), payments, children, age).netAnnual();
            if (net.compareTo(netAnnual) < 0) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return fromGross(year, BigDecimal.valueOf(low, 2), payments, children, age);
    }

    // Η μικρότερη ομάδα ηλικίας που χωρά τον μισθωτό· μέσα της, η κλίμακα με τα περισσότερα παιδιά
    // που δεν ξεπερνούν τα δικά του. Αν η ομάδα δεν έχει τέτοια, η γενική κλίμακα.
    static List<SalaryTaxBracket> scaleFor(SalaryRateYear year, int age, int children) {
        Integer group = year.getBrackets().stream()
                .map(SalaryTaxBracket::getMaxAge)
                .filter(Objects::nonNull)
                .filter(maxAge -> maxAge >= age && hasScale(year, maxAge, children))
                .min(Integer::compare)
                .orElse(null);
        int level = year.getBrackets().stream()
                .filter(b -> Objects.equals(b.getMaxAge(), group) && b.getChildren() <= children)
                .mapToInt(SalaryTaxBracket::getChildren)
                .max()
                .orElse(0);
        return year.getBrackets().stream()
                .filter(b -> Objects.equals(b.getMaxAge(), group) && b.getChildren() == level)
                .sorted(Comparator.comparing(SalaryTaxBracket::getUpTo,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private static boolean hasScale(SalaryRateYear year, int maxAge, int children) {
        return year.getBrackets().stream()
                .anyMatch(b -> Objects.equals(b.getMaxAge(), maxAge) && b.getChildren() <= children);
    }

    private static BigDecimal reductionFor(SalaryRateYear year, int children, BigDecimal taxable) {
        return year.getReductions().stream()
                .filter(r -> r.getChildren() <= children)
                .max(Comparator.comparingInt(SalaryTaxReduction::getChildren))
                .map(r -> {
                    if (r.getPhaseOutFrom() == null || taxable.compareTo(r.getPhaseOutFrom()) <= 0) {
                        return r.getAmount();
                    }
                    BigDecimal lost = taxable.subtract(r.getPhaseOutFrom())
                            .multiply(r.getPhaseOutPer1000())
                            .divide(THOUSAND, 2, RoundingMode.HALF_UP);
                    return r.getAmount().subtract(lost).max(BigDecimal.ZERO);
                })
                .orElse(BigDecimal.ZERO);
    }

    private static BigDecimal percent(BigDecimal amount, BigDecimal pct) {
        return amount.multiply(pct).divide(HUNDRED, 6, RoundingMode.HALF_UP);
    }

    private static BigDecimal divide(BigDecimal amount, int payments) {
        return amount.divide(BigDecimal.valueOf(payments), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
