package gr.aueb.cf.best.mapper;

import gr.aueb.cf.best.dto.DepartmentReadOnlyDTO;
import gr.aueb.cf.best.model.Department;
import org.springframework.stereotype.Component;

@Component
public class Mapper {
    public DepartmentReadOnlyDTO mapToDepartmentReadOnlyDTO(Department department) {
        return new DepartmentReadOnlyDTO(
                department.getId(),
                department.getName(),
                department.getUniversity().getId(),
                department.getUniversity().getName());
    }
}
