package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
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
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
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

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
    private RecruiterProfile recruiterProfile;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<UserRole> roles = new ArrayList<>();

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private Set<UserJobCategory> jobCategories = new HashSet<>();

    public static final int MAX_JOB_CATEGORIES = 3;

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

    void linkRecruiterProfile(RecruiterProfile profile) {
        this.recruiterProfile = profile;
    }

    public boolean isSystem() {
        return id != null && id == SYSTEM_ID;
    }

    // ρόλοι

    public boolean hasRole(Role expected) {
        return roles.stream().anyMatch(role -> role.getRole() == expected);
    }

    public Role getType() {
        return getRoles().stream().filter(Role::isUserType).findFirst().orElse(null);
    }

    public boolean isAdmin() {
        return hasRole(Role.ADMIN);
    }

    public void grantAdmin() {
        if (!isAdmin()) {
            roles.add(new UserRole(this, Role.ADMIN));
        }
    }

    public void revokeAdmin() throws EntityInvalidStateException {
        if (getType() == null) {
            throw new EntityInvalidStateException("User", "An administrator without a type cannot lose the right");
        }
        roles.removeIf(role -> role.getRole() == Role.ADMIN);
    }

    public String getAvatarPath() {
        return details == null ? null : details.getAvatarPath();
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

    public void changeName(String firstname, String lastname) {
        this.firstname = firstname.strip();
        this.lastname = lastname.strip();
    }

    public void changeEmail(String email) {
        details.changeEmail(email);
    }

    public void changeAvatar(String avatarPath) {
        details.changeAvatar(avatarPath);
    }

    public CodeListValue getEmploymentStatus() {
        return details == null ? null : details.getEmploymentStatus();
    }

    public List<CodeListValue> getJobCategories() {
        return jobCategories.stream()
                .map(UserJobCategory::getJobCategory)
                .sorted(Comparator.comparingInt(CodeListValue::getDisplayOrder).thenComparing(CodeListValue::getUcode))
                .toList();
    }

    public String getFullName() {
        return firstname + " " + lastname;
    }

    public void changeProfile(CodeListValue employmentStatus, List<CodeListValue> categories) {
        Set<CodeListValue> wanted = new LinkedHashSet<>(categories);
        if (wanted.isEmpty() || wanted.size() > MAX_JOB_CATEGORIES) {
            throw new IllegalArgumentException("A candidate has 1 to " + MAX_JOB_CATEGORIES + " job categories, not "
                    + wanted.size());
        }
        for (CodeListValue category : wanted) {
            if (!category.belongsTo(CodeLists.JOB_CATEGORY)) {
                throw new IllegalArgumentException(category.getUcode() + " is not a value of list " + CodeLists.JOB_CATEGORY);
            }
        }
        details.changeProfile(employmentStatus);
        jobCategories.removeIf(existing -> !wanted.contains(existing.getJobCategory()));
        Set<CodeListValue> kept = new HashSet<>(getJobCategories());
        wanted.stream()
                .filter(category -> !kept.contains(category))
                .forEach(category -> jobCategories.add(new UserJobCategory(this, category)));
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
