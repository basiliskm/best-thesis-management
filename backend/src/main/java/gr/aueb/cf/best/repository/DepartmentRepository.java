package gr.aueb.cf.best.repository;

import gr.aueb.cf.best.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    @Query("select d from Department d join fetch d.university u order by u.name, d.name")
    List<Department> findAllWithUniversity();
}
