package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.model.converter.ApprovalStatusConverter;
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

import java.util.Objects;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "recruiter_profiles")
public class RecruiterProfile extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Convert(converter = ApprovalStatusConverter.class)
    @Column(name = "approval_id", nullable = false)
    private ApprovalStatus approval;

    public RecruiterProfile(User user, Company company) {
        this(user, company, ApprovalStatus.APPROVED);
    }

    public RecruiterProfile(User user, Company company, ApprovalStatus approval) {
        this.user = user;
        this.company = company;
        this.approval = approval;
        user.linkRecruiterProfile(this);
    }

    public boolean isApproved() {
        return approval == ApprovalStatus.APPROVED;
    }

    // Μπορεί να δημοσιεύει: εγκεκριμένο μέλος εγκεκριμένης εταιρείας.
    public boolean canPublish() {
        return isApproved() && company.isApproved();
    }

    public void approve() throws EntityInvalidStateException {
        requirePending();
        approval = ApprovalStatus.APPROVED;
    }

    public void reject() throws EntityInvalidStateException {
        requirePending();
        approval = ApprovalStatus.REJECTED;
    }

    private void requirePending() throws EntityInvalidStateException {
        if (approval != ApprovalStatus.PENDING) {
            throw new EntityInvalidStateException("Approval", "Membership " + id + " is not pending");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof RecruiterProfile other)) return false;
        return Objects.equals(user, other.getUser());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(user);
    }
}
