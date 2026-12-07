package gr.aueb.cf.best.mapper;

import gr.aueb.cf.best.dto.DepartmentReadOnlyDTO;
import gr.aueb.cf.best.dto.UserReadOnlyDTO;
import gr.aueb.cf.best.model.Department;
import gr.aueb.cf.best.model.User;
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

    public UserReadOnlyDTO mapToUserReadOnlyDTO(User user) {
        return new UserReadOnlyDTO(
                user.getUuid().toString(),
                user.getEmail(),
                user.getFirstname(),
                user.getLastname(),
                user.getRole().name(),
                user.isActive());
    }
}
