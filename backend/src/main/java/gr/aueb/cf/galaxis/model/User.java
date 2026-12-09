package gr.aueb.cf.galaxis.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "users")
public class User extends AbstractEntity implements UserDetails {
    public static final long SYSTEM_ID = 0L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Το uuid βγαίνει προς τα έξω (URLs, JWT)· το id μένει εσωτερικό.
    @Column(nullable = false, unique = true, updatable = false, columnDefinition = "BINARY(16)")
    private UUID uuid = UUID.randomUUID();

    @Column(nullable = false, length = 100)
    private String firstname;

    @Column(nullable = false, length = 100)
    private String lastname;

    @Getter(AccessLevel.NONE)
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private UserDetail details;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private UserCredential credential;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<UserRole> roles = new ArrayList<>();

    public User(String username, String email, String passwordHash, String firstname, String lastname, Role role) {
        this.firstname = firstname.strip();
        this.lastname = lastname.strip();
        this.details = new UserDetail(this, email);
        this.credential = new UserCredential(this, username, passwordHash, Instant.now());
        this.roles.add(new UserRole(this, role));
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    public static String normalizeUsername(String username) {
        return username == null ? null : username.strip().toLowerCase(Locale.ROOT);
    }

    public boolean isSystem() {
        return id != null && id == SYSTEM_ID;
    }

    // ρόλοι

    public boolean hasRole(Role expected) {
        return roles.stream().anyMatch(role -> role.getRole() == expected);
    }

    public Role getRole() {
        return roles.isEmpty() ? null : roles.getFirst().getRole();
    }

    public List<Role> getRoles() {
        return roles.stream().map(UserRole::getRole).toList();
    }

    // στοιχεία

    public String getEmail() {
        return details == null ? null : details.getEmail();
    }

    public AccountStatus getAccountStatus() {
        return details == null ? null : details.getAccountStatus();
    }

    public CodeListValue getEmploymentStatus() {
        return details == null ? null : details.getEmploymentStatus();
    }

    public CodeListValue getJobCategory() {
        return details == null ? null : details.getJobCategory();
    }

    public String getFullName() {
        return firstname + " " + lastname;
    }

    public void changeProfile(CodeListValue employmentStatus, CodeListValue jobCategory) {
        details.changeProfile(employmentStatus, jobCategory);
    }

    public boolean isActive() {
        return getAccountStatus() == AccountStatus.ACTIVE;
    }

    public void activate() {
        details.changeStatus(AccountStatus.ACTIVE);
    }

    public void deactivate() {
        details.changeStatus(AccountStatus.INACTIVE);
    }

    // UserDetails

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority(CodeLists.ROLE.ucodeOf(role.getRole())))
                .toList();
    }

    @Override
    public String getUsername() {
        return credential == null ? null : credential.getUsername();
    }

    @Override
    public String getPassword() {
        return credential == null ? null : credential.getPasswordHash();
    }

    @Override
    public boolean isEnabled() {
        return isActive();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof User other)) return false;
        return Objects.equals(uuid, other.getUuid());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(uuid);
    }
}
