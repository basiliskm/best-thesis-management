package gr.aueb.cf.galaxis.model;

import gr.aueb.cf.galaxis.model.converter.ApplicationStatusConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "application_status_changes")
public class ApplicationStatusChange extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, updatable = false)
    private Application application;

    @Convert(converter = ApplicationStatusConverter.class)
    @Column(name = "from_status_id", updatable = false)
    private ApplicationStatus fromStatus;

    @Convert(converter = ApplicationStatusConverter.class)
    @Column(name = "to_status_id", nullable = false, updatable = false)
    private ApplicationStatus toStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by_id", updatable = false)
    private User changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant changedAt;

    @Column(length = 1000, updatable = false)
    private String comment;

    ApplicationStatusChange(Application application, ApplicationStatus fromStatus, ApplicationStatus toStatus,
                            User changedBy, String comment) {
        this.application = application;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.changedAt = Instant.now();
        this.comment = comment;
    }
}
