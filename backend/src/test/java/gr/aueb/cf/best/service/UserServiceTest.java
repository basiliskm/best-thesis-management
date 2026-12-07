package gr.aueb.cf.best.service;

import gr.aueb.cf.best.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.best.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.dto.ProfessorInsertDTO;
import gr.aueb.cf.best.dto.StudentRegisterDTO;
import gr.aueb.cf.best.dto.UserReadOnlyDTO;
import gr.aueb.cf.best.mapper.Mapper;
import gr.aueb.cf.best.model.AcademicRank;
import gr.aueb.cf.best.model.Department;
import gr.aueb.cf.best.model.ProfessorProfile;
import gr.aueb.cf.best.model.Role;
import gr.aueb.cf.best.model.StudentProfile;
import gr.aueb.cf.best.model.User;
import gr.aueb.cf.best.repository.DepartmentRepository;
import gr.aueb.cf.best.repository.ProfessorProfileRepository;
import gr.aueb.cf.best.repository.StudentProfileRepository;
import gr.aueb.cf.best.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private ProfessorProfileRepository professorProfileRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Spy private Mapper mapper;

    private UserService userService;

    private final Department informatics = mock(Department.class);

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, studentProfileRepository, professorProfileRepository,
                departmentRepository, passwordEncoder, mapper);
    }

    private static StudentRegisterDTO student(String email) {
        return new StudentRegisterDTO(email, "Secret#123", "Maria", "Papadopoulou", "P3200001", 1L);
    }

    @Test
    void registerStoresAHashedPasswordAndAStudentProfile() throws Exception {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(informatics));
        when(passwordEncoder.encode("Secret#123")).thenReturn("{bcrypt}hash");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserReadOnlyDTO result = userService.registerStudent(student("Maria@AUEB.gr"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("{bcrypt}hash");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.STUDENT);
        verify(studentProfileRepository).save(any(StudentProfile.class));

        assertThat(result.email()).isEqualTo("maria@aueb.gr");
        assertThat(result.role()).isEqualTo("STUDENT");
    }

    @Test
    void registerRejectsAnEmailInUseWhateverTheCase() {
        when(userRepository.existsByEmail("maria@aueb.gr")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerStudent(student("MARIA@aueb.gr")))
                .isInstanceOf(EntityAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsADuplicateRegistrationNumber() {
        when(studentProfileRepository.existsByRegistrationNumber("P3200001")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerStudent(student("maria@aueb.gr")))
                .isInstanceOf(EntityAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsAnUnknownDepartment() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.registerStudent(student("maria@aueb.gr")))
                .isInstanceOf(EntityInvalidArgumentException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void createProfessorGivesTheProfessorRoleAndProfile() throws Exception {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(informatics));
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserReadOnlyDTO result = userService.createProfessor(new ProfessorInsertDTO(
                "nikos@aueb.gr", "Secret#123", "Nikos", "Georgiou", AcademicRank.ASSOCIATE_PROFESSOR, 1L));

        assertThat(result.role()).isEqualTo("PROFESSOR");
        verify(professorProfileRepository).save(any(ProfessorProfile.class));
    }

    @Test
    void anAdminCannotDeactivateThemselves() {
        User admin = new User("admin@best.local", "x", "System", "Administrator", Role.ADMIN);
        when(userRepository.findByUuid(admin.getUuid())).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.setActive(admin.getUuid(), false, admin))
                .isInstanceOf(EntityInvalidArgumentException.class);
        assertThat(admin.isActive()).isTrue();
    }

    @Test
    void deactivatingAnotherUserWorks() throws Exception {
        User admin = new User("admin@best.local", "x", "System", "Administrator", Role.ADMIN);
        User student = new User("maria@aueb.gr", "x", "Maria", "Papadopoulou", Role.STUDENT);
        when(userRepository.findByUuid(student.getUuid())).thenReturn(Optional.of(student));

        UserReadOnlyDTO result = userService.setActive(student.getUuid(), false, admin);

        assertThat(result.active()).isFalse();
        assertThat(student.isEnabled()).isFalse();
    }

    @Test
    void anUnknownUserIsNotFound() {
        User admin = new User("admin@best.local", "x", "System", "Administrator", Role.ADMIN);
        User ghost = new User("ghost@aueb.gr", "x", "G", "H", Role.STUDENT);
        when(userRepository.findByUuid(ghost.getUuid())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.setActive(ghost.getUuid(), true, admin))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
