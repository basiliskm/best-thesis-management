package gr.aueb.cf.best.model;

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
@Table(name = "thesis_submissions")
public class ThesisSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "thesis_id", nullable = false, updatable = false)
    private Thesis thesis;

    @Column(nullable = false, updatable = false)
    private int version;

    @Column(name = "file_name", nullable = false, length = 255, updatable = false)
    private String fileName;

    @Column(name = "content_type", length = 100, updatable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false, updatable = false)
    private long sizeBytes;

    @Column(name = "storage_path", nullable = false, length = 500, updatable = false)
    private String storagePath;

    @Column(name = "student_comment", length = 1000, updatable = false)
    private String studentComment;

    @Column(name = "submitted_at", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private Instant submittedAt;

    @Column(name = "review_comment", length = 2000)
    private String reviewComment;

    ThesisSubmission(Thesis thesis, int version, StoredFile file, String studentComment) {
        this.thesis = thesis;
        this.version = version;
        this.fileName = file.fileName();
        this.contentType = file.contentType();
        this.sizeBytes = file.sizeBytes();
        this.storagePath = file.storagePath();
        this.studentComment = studentComment;
        this.submittedAt = Instant.now();
    }

    void review(String comment) {
        this.reviewComment = comment;
    }
}
