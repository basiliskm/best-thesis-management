package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.CodeList;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodeListRepository extends JpaRepository<CodeList, Long> {

    boolean existsByCode(String code);

    Optional<CodeList> findByCode(String code);
}
