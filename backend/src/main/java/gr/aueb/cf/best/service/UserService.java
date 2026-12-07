package gr.aueb.cf.best.service;

import gr.aueb.cf.best.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.dto.PageDTO;
import gr.aueb.cf.best.dto.ProfessorInsertDTO;
import gr.aueb.cf.best.dto.StudentRegisterDTO;
import gr.aueb.cf.best.dto.UserReadOnlyDTO;
import gr.aueb.cf.best.mapper.Mapper;
import gr.aueb.cf.best.model.Department;
import gr.aueb.cf.best.model.ProfessorProfile;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.StudentProfile;
import gr.aueb.cf.best.model.User;
import gr.aueb.cf.best.repository.DepartmentRepository;
import gr.aueb.cf.best.repository.ProfessorProfileRepository;
import gr.aueb.cf.best.repository.StudentProfileRepository;
import gr.aueb.cf.best.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService implements IUserService {
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ProfessorProfileRepository professorProfileRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final Mapper mapper;

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO registerStudent(StudentRegisterDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        ensureEmailIsFree(dto.email());
        if (studentProfileRepository.existsByRegistrationNumber(dto.registrationNumber())) {
            throw new EntityAlreadyExistsException("RegistrationNumber",
                    "Registration number " + dto.registrationNumber() + " is already registered");
        }
        Department department = findDepartment(dto.departmentId());

        User user = userRepository.save(new User(dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.STUDENT));
        studentProfileRepository.save(new StudentProfile(user, dto.registrationNumber(), department));

        log.info("Student registered uuid={}", user.getUuid());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(rollbackFor = { EntityAlreadyExistsException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO createProfessor(ProfessorInsertDTO dto)
            throws EntityAlreadyExistsException, EntityInvalidArgumentException {
        ensureEmailIsFree(dto.email());
        Department department = findDepartment(dto.departmentId());

        User user = userRepository.save(new User(dto.email(), passwordEncoder.encode(dto.password()),
                dto.firstname(), dto.lastname(), Role.PROFESSOR));
        professorProfileRepository.save(new ProfessorProfile(user, dto.academicRank(), department));

        log.info("Professor created uuid={}", user.getUuid());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageDTO<UserReadOnlyDTO> getUsers(Role role, Pageable pageable) {
        Page<User> users = role == null
                ? userRepository.findAll(pageable)
                : userRepository.findAllByRole(role, pageable);
        return PageDTO.of(users.map(mapper::mapToUserReadOnlyDTO));
    }

    @Override
    @Transactional(rollbackFor = { EntityNotFoundException.class, EntityInvalidArgumentException.class })
    public UserReadOnlyDTO setActive(UUID uuid, boolean active, User actor)
            throws EntityNotFoundException, EntityInvalidArgumentException {
        User user = userRepository.findByUuid(uuid)
                .orElseThrow(() -> new EntityNotFoundException("User", "User " + uuid + " not found"));

        if (!active && user.equals(actor)) {
            throw new EntityInvalidArgumentException("User", "You cannot deactivate your own account");
        }

        if (active) {
            user.activate();
        } else {
            user.deactivate();
        }
        log.info("User uuid={} active={} by admin uuid={}", uuid, active, actor.getUuid());
        return mapper.mapToUserReadOnlyDTO(user);
    }

    private void ensureEmailIsFree(String email) throws EntityAlreadyExistsException {
        if (userRepository.existsByEmail(User.normalizeEmail(email))) {
            throw new EntityAlreadyExistsException("Email", "Email " + email + " is already registered");
        }
    }

    private Department findDepartment(Long id) throws EntityInvalidArgumentException {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new EntityInvalidArgumentException("Department", "Department " + id + " does not exist"));
    }
}
