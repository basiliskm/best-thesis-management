package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTypeAndAdminTest {

    private static User user(Role role) {
        return new User("someone", "someone@example.com", "x", "Some", "One", role);
    }

    @Test
    void theTypeIsTheCandidateOrEmployerRole() {
        assertThat(user(Role.CANDIDATE).getType()).isEqualTo(Role.CANDIDATE);
        assertThat(user(Role.RECRUITER).getType()).isEqualTo(Role.RECRUITER);
        assertThat(user(Role.ADMIN).getType()).isNull();
        assertThat(user(Role.CANDIDATE).isAdmin()).isFalse();
        assertThat(user(Role.ADMIN).isAdmin()).isTrue();
    }

    @Test
    void theAdminRightSitsBesideTheTypeAndDoesNotChangeIt() throws Exception {
        User employer = user(Role.RECRUITER);

        employer.grantAdmin();
        employer.grantAdmin();

        assertThat(employer.isAdmin()).isTrue();
        assertThat(employer.getType()).isEqualTo(Role.RECRUITER);
        assertThat(employer.getRoles()).containsExactlyInAnyOrder(Role.RECRUITER, Role.ADMIN);
        assertThat(employer.getAuthorities()).extracting(Object::toString)
                .containsExactlyInAnyOrder("ROLE_RECRUITER", "ROLE_ADMIN");

        employer.revokeAdmin();

        assertThat(employer.isAdmin()).isFalse();
        assertThat(employer.getRoles()).containsExactly(Role.RECRUITER);
    }

    @Test
    void anAdministratorWithoutATypeKeepsTheRight() {
        User admin = user(Role.ADMIN);

        assertThatThrownBy(admin::revokeAdmin).isInstanceOf(EntityInvalidStateException.class);
        assertThat(admin.isAdmin()).isTrue();
    }

    @Test
    void aNewUserHasNoAvatar() {
        assertThat(user(Role.CANDIDATE).getAvatarPath()).isNull();
    }
}
