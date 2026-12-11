package gr.aueb.cf.galaxis.model;

import jakarta.persistence.Column;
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

    // Head of HR: φτιάχνει recruiters της εταιρείας και δίνει ή παίρνει αυτό το δικαίωμα.
    @Column(name = "is_hr", nullable = false)
    private boolean hr;

    public RecruiterProfile(User user, Company company, boolean hr) {
        this.user = user;
        this.company = company;
        this.hr = hr;
        user.linkRecruiterProfile(this);
    }

    public boolean belongsTo(Company other) {
        return company.getId().equals(other.getId());
    }

    // Ο κανόνας «τουλάχιστον ένας ενεργός Head of HR» ελέγχεται στο service, που βλέπει όλη την εταιρεία.
    public void changeHr(boolean hr) {
        this.hr = hr;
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
