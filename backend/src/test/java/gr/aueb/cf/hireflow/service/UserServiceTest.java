package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.dto.CandidateRegisterDTO;
import gr.aueb.cf.hireflow.dto.RecruiterInsertDTO;
import gr.aueb.cf.hireflow.dto.UserReadOnlyDTO;
import gr.aueb.cf.hireflow.mapper.Mapper;
import gr.aueb.cf.hireflow.model.Company;
import gr.aueb.cf.hireflow.model.RecruiterProfile;
import gr.aueb.cf.hireflow.model.Role;
import gr.aueb.cf.hireflow.model.User;
import gr.aueb.cf.hireflow.repository.CompanyRepository;
import gr.aueb.cf.hireflow.repository.RecruiterProfileRepository;
import gr.aueb.cf.hireflow.repository.UserRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private RecruiterProfileRepository recruiterProfileRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Spy private Mapper mapper;

    private UserService userService;

    private final Company acme = new Company("Acme", null, null);
    private final User admin = new User("admin@hireflow.local", "x", "System", "Administrator", Role.ADMIN);

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, recruiterProfileRepository, companyRepository,
                passwordEncoder, mapper);
    }

    private static CandidateRegisterDTO candidate(String email) {
        return new CandidateRegisterDTO(email, "Secret#123", "Maria", "Papadopoulou");
    }

    private static RecruiterInsertDTO recruiter(Long companyId) {
        return new RecruiterInsertDTO("anna@acme.example", "Secret#123", "Anna", "Recruiter", companyId);
    }

    @Test
    void registerStoresAHashedPasswordAndTheCandidateRole() throws Exception {
        when(passwordEncoder.encode("Secret#123")).thenReturn("{bcrypt}hash");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserReadOnlyDTO result = userService.registerCandidate(candidate("Maria@Example.com"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("{bcrypt}hash");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.CANDIDATE);

        assertThat(result.email()).isEqualTo("maria@example.com");
        assertThat(result.role()).isEqualTo("CANDIDATE");
    }

    @Test
    void registerRejectsAnEmailInUseWhateverTheCase() {
        when(userRepository.existsByEmail("maria@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerCandidate(candidate("MARIA@example.com")))
                .isInstanceOf(EntityAlreadyExistsException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void aRecruiterIsLinkedToTheirCompany() throws Exception {
        when(companyRepository.findById(1L)).thenReturn(Optional.of(acme));
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserReadOnlyDTO result = userService.createRecruiter(recruiter(1L));

        assertThat(result.role()).isEqualTo("RECRUITER");
        ArgumentCaptor<RecruiterProfile> profile = ArgumentCaptor.forClass(RecruiterProfile.class);
        verify(recruiterProfileRepository).save(profile.capture());
        assertThat(profile.getValue().getCompany()).isEqualTo(acme);
        assertThat(profile.getValue().getUser().getEmail()).isEqualTo("anna@acme.example");
    }

    @Test
    void aRecruiterNeedsAnExistingCompany() {
        when(companyRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.createRecruiter(recruiter(9L)))
                .isInstanceOf(EntityInvalidArgumentException.class);
        verify(userRepository, never()).save(any());
        verify(recruiterProfileRepository, never()).save(any());
    }

    @Test
    void anAdminCannotDeactivateThemselves() {
        when(userRepository.findByUuid(admin.getUuid())).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.setActive(admin.getUuid(), false, admin))
                .isInstanceOf(EntityInvalidArgumentException.class);
        assertThat(admin.isActive()).isTrue();
    }

    @Test
    void deactivatingAnotherUserWorks() throws Exception {
        User maria = new User("maria@example.com", "x", "Maria", "Papadopoulou", Role.CANDIDATE);
        when(userRepository.findByUuid(maria.getUuid())).thenReturn(Optional.of(maria));

        UserReadOnlyDTO result = userService.setActive(maria.getUuid(), false, admin);

        assertThat(result.active()).isFalse();
        assertThat(maria.isEnabled()).isFalse();
    }

    @Test
    void anUnknownUserIsNotFound() {
        User ghost = new User("ghost@example.com", "x", "G", "H", Role.CANDIDATE);
        when(userRepository.findByUuid(ghost.getUuid())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.setActive(ghost.getUuid(), true, admin))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
