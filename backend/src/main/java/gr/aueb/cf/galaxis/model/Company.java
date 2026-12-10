package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.galaxis.model.converter.ApprovalStatusConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "companies")
public class Company extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 255)
    private String website;

    @Column(name = "vat_number", unique = true, length = 9, columnDefinition = "CHAR(9)")
    private String vatNumber;

    @Column(length = 150)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 255)
    private String address;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id")
    private CodeListValue city;

    @Column(name = "logo_path", length = 255)
    private String logoPath;

    @Convert(converter = ApprovalStatusConverter.class)
    @Column(name = "approval_id", nullable = false)
    private ApprovalStatus approval;

    // Από τον admin: εγκεκριμένη από την αρχή.
    public Company(String name, String description, String website) {
        this.name = name.strip();
        this.description = description;
        this.website = website;
        this.approval = ApprovalStatus.APPROVED;
    }

    // Από την εγγραφή ενός εργοδότη: περιμένει τον admin.
    public static Company registered(String name, String vatNumber, CodeListValue city, String website) {
        Company company = new Company(name, null, blankToNull(website));
        company.vatNumber = vatNumber;
        company.city = city;
        company.approval = ApprovalStatus.PENDING;
        return company;
    }

    public boolean isApproved() {
        return approval == ApprovalStatus.APPROVED;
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
            throw new EntityInvalidStateException("Approval", "Company " + id + " is not pending");
        }
    }

    static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Company other)) return false;
        return Objects.equals(name, other.getName());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }
}
