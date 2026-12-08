package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    boolean existsByNameIgnoreCase(String name);
}
