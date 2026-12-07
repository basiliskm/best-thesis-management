package gr.aueb.cf.best.mapper;

import gr.aueb.cf.best.dto.DepartmentReadOnlyDTO;
import gr.aueb.cf.best.dto.TopicReadOnlyDTO;
import gr.aueb.cf.best.dto.UserReadOnlyDTO;
import gr.aueb.cf.best.dto.UserSummaryDTO;
import gr.aueb.cf.best.model.Department;
import gr.aueb.cf.best.model.ThesisTopic;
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

    public UserSummaryDTO mapToUserSummaryDTO(User user) {
        return user == null ? null : new UserSummaryDTO(user.getUuid().toString(), user.getFullName());
    }

    public TopicReadOnlyDTO mapToTopicReadOnlyDTO(ThesisTopic topic) {
        return new TopicReadOnlyDTO(
                topic.getUuid().toString(),
                topic.getTitle(),
                topic.getDescription(),
                mapToUserSummaryDTO(topic.getSupervisor()),
                mapToUserSummaryDTO(topic.getProposedBy()),
                topic.getDepartment().getId(),
                topic.getDepartment().getName(),
                topic.getAcademicYear(),
                topic.getMaxStudents(),
                topic.getOrigin().name(),
                topic.getStatus().name(),
                topic.getCreatedAt());
    }
}
