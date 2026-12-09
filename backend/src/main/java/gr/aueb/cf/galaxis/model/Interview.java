package gr.aueb.cf.galaxis.model;

import jakarta.persistence.Column;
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
@Table(name = "interviews")
public class Interview extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, updatable = false)
    private Application application;

    @Column(name = "round_number", nullable = false, updatable = false)
    private int roundNumber;

    @Column(name = "scheduled_at", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant scheduledAt;

    @Column(length = 255)
    private String location;

    @Column(length = 2000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheduled_by_id", nullable = false, updatable = false)
    private User scheduledBy;

    Interview(Application application, int roundNumber, Instant scheduledAt, String location, String notes,
              User scheduledBy) {
        this.application = application;
        this.roundNumber = roundNumber;
        this.scheduledAt = scheduledAt;
        this.location = location;
        this.notes = notes;
        this.scheduledBy = scheduledBy;
    }
}
