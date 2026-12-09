package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.model.converter.AccountStatusConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "user_details")
public class UserDetail extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, updatable = false)
    private User user;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employment_status_id")
    private CodeListValue employmentStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_category_id")
    private CodeListValue jobCategory;

    @Convert(converter = AccountStatusConverter.class)
    @Column(name = "active_id", nullable = false)
    private AccountStatus accountStatus;

    UserDetail(User user, String email) {
        this.user = user;
        this.email = User.normalizeEmail(email);
        this.accountStatus = AccountStatus.ACTIVE;
    }

    void changeProfile(CodeListValue employmentStatus, CodeListValue jobCategory) {
        requireList(employmentStatus, CodeLists.EMPLOYMENT_STATUS);
        requireList(jobCategory, CodeLists.JOB_CATEGORY);
        this.employmentStatus = employmentStatus;
        this.jobCategory = jobCategory;
    }

    void changeStatus(AccountStatus status) {
        this.accountStatus = status;
    }

    private static void requireList(CodeListValue value, String listCode) {
        if (value != null && !value.belongsTo(listCode)) {
            throw new IllegalArgumentException(value.getUcode() + " is not a value of list " + listCode);
        }
    }
}
