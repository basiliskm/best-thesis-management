package gr.aueb.cf.galaxis.service;

import gr.aueb.cf.galaxis.authentication.CandidateRegistered;
import org.springframework.context.ApplicationEventPublisher;
import gr.aueb.cf.galaxis.authentication.ClientInfo;
import gr.aueb.cf.galaxis.authentication.LoginHistory;
import gr.aueb.cf.galaxis.authentication.VerificationService;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.core.exceptions.VerificationException;
import gr.aueb.cf.galaxis.core.exceptions.VerificationException.Reason;
import gr.aueb.cf.galaxis.dto.CandidateRegisterDTO;
import gr.aueb.cf.galaxis.dto.CandidateSignupDTO;
import gr.aueb.cf.galaxis.dto.RecruiterInsertDTO;
import gr.aueb.cf.galaxis.dto.UserReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.VerificationStartedDTO;
import gr.aueb.cf.galaxis.mapper.Mapper;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.Company;
import gr.aueb.cf.galaxis.model.LoginEvent;
import gr.aueb.cf.galaxis.model.RecruiterProfile;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import gr.aueb.cf.galaxis.repository.CompanyRepository;
import gr.aueb.cf.galaxis.repository.RecruiterProfileRepository;
import gr.aueb.cf.galaxis.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    private static final ClientInfo CLIENT = new ClientInfo("10.0.0.7", "JUnit");

    @Mock private UserRepository userRepository;
    @Mock private RecruiterProfileRepository recruiterProfileRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private ICodeListService codeListService;
    @Mock private LoginHistory loginHistory;
    @Mock private VerificationService verificationService;
    @Mock private PasswordEncoder passwordEncoder;
    @Spy private Mapper mapper;
    @Mock private ApplicationEventPublisher events;

    private UserService userService;

    private final Company acme = new Company("Acme", null, null);
    private final User admin = new User("admin", "admin@galaxis.local", "x", "System", "Administrator", Role.ADMIN);
    private final CodeListValue fullTime =
            new CodeListValue(CodeLists.EMPLOYMENT_STATUS, "EMP_FULL_TIME", "Full-time employee", 10);
    private final CodeListValue backend = new CodeListValue(CodeLists.JOB_CATEGORY, "CAT_BACKEND", "Backend", 10);

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, recruiterProfileRepository, companyRepository,
                codeListService, loginHistory, verificationService, passwordEncoder, mapper, events);
    }

    private static CandidateRegisterDTO candidate(String username, String email) {
        return new CandidateRegisterDTO(username, email, "Secret#123", "Secret#123", "Maria", "Papadopoulou",
                1L, List.of(2L, 2L), "token", "el");
    }

    private static CandidateSignupDTO signup(String username, String email) {
        return new CandidateSignupDTO(username, email, "Maria", "Papadopoulou", 1L, List.of(2L), "el");
    }

    private static RecruiterInsertDTO recruiter(Long companyId) {
        return new RecruiterInsertDTO("anna", "anna@acme.example", "Secret#123", "Anna", "Recruiter", companyId);
    }

    private void listsAccept() throws Exception {
        when(codeListService.requireActiveValue(1L, CodeLists.EMPLOYMENT_STATUS, "EmploymentStatus")).thenReturn(fullTime);
        when(codeListService.requireActiveValue(2L, CodeLists.JOB_CATEGORY, "JobCategory")).thenReturn(backend);
    }

    @Test
    void registerStoresAHashedPasswordTheProfileAndASignupLine() throws Exception {
        listsAccept();
        when(passwordEncoder.encode("Secret#123")).thenReturn("{bcrypt}hash");
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserReadOnlyDTO result = userService.registerCandidate(candidate("Maria.P", "Maria@Example.com"), CLIENT);

        // Το token πρέπει να είναι της εγγραφής ΚΑΙ του ίδιου email.
        verify(verificationService).consume("token", VerificationPurpose.SIGNUP, "Maria@Example.com");
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("{bcrypt}hash");
        assertThat(saved.getValue().getType()).isEqualTo(Role.CANDIDATE);
        assertThat(saved.getValue().isAdmin()).isFalse();
        assertThat(saved.getValue().isActive()).isTrue();
        verify(loginHistory).record(saved.getValue(), LoginEvent.SIGNUP, CLIENT);

        assertThat(result.username()).isEqualTo("maria.p");
        assertThat(result.email()).isEqualTo("maria@example.com");
        assertThat(result.type()).isEqualTo("CANDIDATE");
        assertThat(result.employmentStatus()).isEqualTo("EMP_FULL_TIME");
        assertThat(result.jobCategories()).containsExactly("CAT_BACKEND");

        verify(events).publishEvent(new CandidateRegistered(saved.getValue().getUuid(), "maria@example.com", "Maria", "maria.p",
                List.of("Backend"), "el"));
    }

    @Test
    void registerRejectsAnEmailInUseWhateverTheCase() {
        when(userRepository.existsByDetailsEmail("maria@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerCandidate(candidate("maria", "MARIA@example.com"), CLIENT))
                .isInstanceOf(EntityAlreadyExistsException.class)
                .hasFieldOrPropertyWithValue("code", "EmailAlreadyExists");
        verify(userRepository, never()).save(any());
        verifyNoInteractions(loginHistory);
        verifyNoInteractions(events);
    }

    @Test
    void registerRejectsAUsernameInUseWhateverTheCase() {
        when(userRepository.existsByCredentialUsername("maria")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerCandidate(candidate("MARIA", "other@example.com"), CLIENT))
                .isInstanceOf(EntityAlreadyExistsException.class)
                .hasFieldOrPropertyWithValue("code", "UsernameAlreadyExists");
        verify(userRepository, never()).save(any());
    }

    @Test
    void aValueOutsideItsListStopsTheRegistration() throws Exception {
        when(codeListService.requireActiveValue(1L, CodeLists.EMPLOYMENT_STATUS, "EmploymentStatus"))
                .thenThrow(new EntityInvalidArgumentException("EmploymentStatus", "not a value of the list"));

        assertThatThrownBy(() -> userService.registerCandidate(candidate("maria", "maria@example.com"), CLIENT))
                .isInstanceOf(EntityInvalidArgumentException.class);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(loginHistory);
    }

    @Test
    void aTokenThatDoesNotMatchStopsTheRegistration() throws Exception {
        listsAccept();
        doThrow(new VerificationException(Reason.TOKEN_INVALID)).when(verificationService)
                .consume(anyString(), eq(VerificationPurpose.SIGNUP), anyString());

        assertThatThrownBy(() -> userService.registerCandidate(candidate("maria", "maria@example.com"), CLIENT))
                .isInstanceOf(VerificationException.class)
                .hasFieldOrPropertyWithValue("code", "VERIFICATION_TOKEN_INVALID");
        verify(userRepository, never()).save(any());
        verifyNoInteractions(loginHistory);
    }

    @Test
    void theSignupCodeIsSentOnlyAfterTheSameChecksAsTheRegistration() throws Exception {
        listsAccept();
        VerificationStartedDTO started = new VerificationStartedDTO(UUID.randomUUID(), Instant.now(), 60);
        when(verificationService.issue(VerificationPurpose.SIGNUP, "maria@example.com", null, true, "el", CLIENT))
                .thenReturn(started);

        assertThat(userService.startCandidateSignup(signup("maria", "maria@example.com"), CLIENT)).isSameAs(started);
        verify(userRepository, never()).save(any());
    }

    @Test
    void noSignupCodeForAnEmailInUse() throws Exception {
        when(userRepository.existsByDetailsEmail("maria@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.startCandidateSignup(signup("maria", "maria@example.com"), CLIENT))
                .isInstanceOf(EntityAlreadyExistsException.class);
        verify(verificationService, never()).issue(any(), anyString(), isNull(), anyBoolean(), anyString(), any());
    }

    @Test
    void aRecruiterIsLinkedToTheirCompany() throws Exception {
        when(companyRepository.findById(1L)).thenReturn(Optional.of(acme));
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserReadOnlyDTO result = userService.createRecruiter(recruiter(1L));

        assertThat(result.type()).isEqualTo("RECRUITER");
        assertThat(result.admin()).isFalse();
        assertThat(result.username()).isEqualTo("anna");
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
        User maria = new User("maria", "maria@example.com", "x", "Maria", "Papadopoulou", Role.CANDIDATE);
        when(userRepository.findByUuid(maria.getUuid())).thenReturn(Optional.of(maria));

        UserReadOnlyDTO result = userService.setActive(maria.getUuid(), false, admin);

        assertThat(result.active()).isFalse();
        assertThat(maria.isEnabled()).isFalse();
    }

    @Test
    void anUnknownUserIsNotFound() {
        User ghost = new User("ghost", "ghost@example.com", "x", "G", "H", Role.CANDIDATE);
        when(userRepository.findByUuid(ghost.getUuid())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.setActive(ghost.getUuid(), true, admin))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void theSystemUserIsNotAnAccountTheAdminCanChange() {
        User system = new User("system", "system@galaxis.local", "x", "System", "GalAxis", Role.ADMIN);
        ReflectionTestUtils.setField(system, "id", User.SYSTEM_ID);
        when(userRepository.findByUuid(system.getUuid())).thenReturn(Optional.of(system));

        assertThatThrownBy(() -> userService.setActive(system.getUuid(), false, admin))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
