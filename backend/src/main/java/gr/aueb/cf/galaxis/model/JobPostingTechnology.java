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

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "job_posting_technologies")
public class JobPostingTechnology extends AbstractEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "posting_id", nullable = false, updatable = false)
    private JobPosting posting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "technology_id", nullable = false, updatable = false)
    private CodeListValue technology;

    // Κενό = οποιοδήποτε επίπεδο.
    @Column(name = "min_level")
    private Integer minLevel;

    JobPostingTechnology(JobPosting posting, CodeListValue technology, Integer minLevel) {
        this.posting = posting;
        this.technology = technology;
        this.minLevel = minLevel;
    }

    void changeMinLevel(Integer minLevel) {
        this.minLevel = minLevel;
    }
}
