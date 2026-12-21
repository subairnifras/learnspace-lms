package com.learnspace.lms.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "grades")
public class Grade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "submission_id",
            nullable = false,
            unique = true,
            updatable = false
    )
    private Submission submission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "graded_by", nullable = false)
    private User gradedBy;

    @Column(
            name = "marks_obtained",
            nullable = false,
            precision = 7,
            scale = 2
    )
    private BigDecimal marksObtained;

    @Column(name = "feedback", columnDefinition = "TEXT")
    private String feedback;

    @Column(
            name = "graded_at",
            nullable = false,
            updatable = false
    )
    private Instant gradedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Grade() {
    }

    public Grade(
            Submission submission,
            User gradedBy,
            BigDecimal marksObtained,
            String feedback
    ) {

        this.submission = Objects.requireNonNull(
                submission, "Submission is required"
        );

        updateGrade(gradedBy, marksObtained, feedback);
    }

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        this.gradedAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }

    public void updateGrade(
            User gradedBy,
            BigDecimal marksObtained,
            String feedback
    ) {

        User grader = Objects.requireNonNull(
                gradedBy, "Grader is required"
        );

        Objects.requireNonNull(
                marksObtained, "Marks are required"
        );

        BigDecimal normalizedMarks = marksObtained.setScale(
                2, RoundingMode.UNNECESSARY
        );

        if (normalizedMarks.signum() < 0) {
            throw new IllegalArgumentException(
                    "Marks cannot be negative"
            );
        }

        if (normalizedMarks.precision() > 7) {
            throw new IllegalArgumentException(
                    "Marks exceed the supported precision"
            );
        }

        BigDecimal maximumMarks = submission
                .getAssignment()
                .getMaxMarks();

        if (normalizedMarks.compareTo(maximumMarks) > 0) {
            throw new IllegalArgumentException(
                    "Marks cannot exceed assignment maximum marks"
            );
        }

        this.gradedBy = grader;
        this.marksObtained = normalizedMarks;
        this.feedback = feedback;
    }

    public Long getId() {
        return id;
    }

    public Submission getSubmission() {
        return submission;
    }

    public User getGradedBy() {
        return gradedBy;
    }

    public BigDecimal getMarksObtained() {
        return marksObtained;
    }

    public String getFeedback() {
        return feedback;
    }

    public Instant getGradedAt() {
        return gradedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}