package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.ApprovalStatus;
import gr.aueb.cf.galaxis.model.Company;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    boolean existsByNameIgnoreCase(String name);

    Optional<Company> findByNameIgnoreCase(String name);

    Optional<Company> findByVatNumber(String vatNumber);

    @EntityGraph(attributePaths = "city")
    List<Company> findAllByApproval(ApprovalStatus approval, Sort sort);
}
