package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.dto.PasswordRule;
import gr.aueb.cf.galaxis.model.CodeListValue;
import gr.aueb.cf.galaxis.model.CodeLists;
import gr.aueb.cf.galaxis.model.Role;
import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.repository.CodeListValueRepository;
import gr.aueb.cf.galaxis.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StandingUsersTest {
    @Mock private UserRepository userRepository;
    @Mock private CodeListValueRepository codeListValueRepository;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private StandingUsers standingUsers;

    @BeforeEach
    void setUp() {
        standingUsers = new StandingUsers(userRepository, codeListValueRepository, encoder);
        ReflectionTestUtils.setField(standingUsers, "enabled", true);
    }

    private List<User> saved(int times) {
        ArgumentCaptor<User> users = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(times)).save(users.capture());
        return users.getAllValues();
    }

    @Test
    void anEmptyDatabaseGetsTheAdminAndTwoCandidates() {
        CodeListValue fullTime = new CodeListValue(CodeLists.EMPLOYMENT_STATUS, "EMP_FULL_TIME", "Full-time", 10);
        CodeListValue fullStack = new CodeListValue(CodeLists.JOB_CATEGORY, "CAT_FULL_STACK", "Full Stack", 30);
        when(codeListValueRepository.findByUcode("EMP_FULL_TIME")).thenReturn(Optional.of(fullTime));
        when(codeListValueRepository.findByUcode("CAT_FULL_STACK")).thenReturn(Optional.of(fullStack));

        standingUsers.run(null);

        List<User> users = saved(3);
        assertThat(users).extracting(User::getUsername).containsExactly("admin", "basiliskm", "stef");
        assertThat(users).extracting(User::getType).containsExactly(null, Role.CANDIDATE, Role.CANDIDATE);
        assertThat(users).extracting(User::isAdmin).containsExactly(true, false, false);
        assertThat(users).allSatisfy(user ->
                assertThat(encoder.matches(StandingUsers.PASSWORD, user.getCredential().getPasswordHash())).isTrue());
        assertThat(users.get(2).getEmploymentStatus()).isSameAs(fullTime);
        assertThat(users.get(2).getJobCategories()).containsExactly(fullStack);
        assertThat(users.get(0).getJobCategories()).isEmpty();
    }

    @Test
    void neverTouchesAnAccountThatExists() {
        when(userRepository.existsByRolesRole(Role.ADMIN)).thenReturn(true);
        when(userRepository.existsByCredentialUsername("basiliskm")).thenReturn(true);
        when(userRepository.existsByDetailsEmail("stef@example.com")).thenReturn(true);

        standingUsers.run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void aMissingListValueLeavesTheProfileEmpty() {
        when(userRepository.existsByRolesRole(Role.ADMIN)).thenReturn(true);

        standingUsers.run(null);

        assertThat(saved(2)).allSatisfy(user -> {
            assertThat(user.getEmploymentStatus()).isNull();
            assertThat(user.getJobCategories()).isEmpty();
        });
    }

    @Test
    void switchedOffItDoesNothing() {
        ReflectionTestUtils.setField(standingUsers, "enabled", false);

        standingUsers.run(null);

        verifyNoInteractions(userRepository, codeListValueRepository);
    }

    @Test
    void thePasswordFollowsThePasswordRule() {
        assertThat(StandingUsers.PASSWORD).matches(PasswordRule.REGEX);
    }
}
