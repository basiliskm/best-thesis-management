package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.CodeListValue;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CodeListValueRepository extends JpaRepository<CodeListValue, Long> {
    List<CodeListValue> findAllByListCodeAndActiveTrue(String listCode, Sort sort);

    Optional<CodeListValue> findByIdAndListCode(Long id, String listCode);

    boolean existsByUcode(String ucode);

    Optional<CodeListValue> findByUcode(String ucode);

    boolean existsByListCodeAndDescriptionIgnoreCase(String listCode, String description);

    boolean existsByListCodeAndDescriptionIgnoreCaseAndIdNot(String listCode, String description, Long id);

    List<CodeListValue> findAllByListCode(String listCode, Sort sort);

    long countByListCodeAndActiveTrue(String listCode);

    @Query("select coalesce(max(v.displayOrder), 0) from CodeListValue v where v.listCode = :listCode")
    int findMaxDisplayOrder(@Param("listCode") String listCode);
}
