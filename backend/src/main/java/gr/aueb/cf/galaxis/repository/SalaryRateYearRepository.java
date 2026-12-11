package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.SalaryRateYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalaryRateYearRepository extends JpaRepository<SalaryRateYear, Long> {

    Optional<SalaryRateYear> findByTaxYear(int taxYear);

    Optional<SalaryRateYear> findFirstByActiveTrue();

    List<SalaryRateYear> findAllByOrderByTaxYearDesc();

    boolean existsByTaxYear(int taxYear);
}
