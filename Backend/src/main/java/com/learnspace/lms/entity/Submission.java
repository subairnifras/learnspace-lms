package com.learnspace.lms.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(
        name = "submissions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_submissions_assignment_student",
                        columnNames = {
                                "assignment_id",
                                "student_id"
                        }
                )
        }
)
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "assignment_id",
            nullable = false,
            updatable = false
    )
    private Assignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "student_id",
            nullable = false,
            updatable = false
    )
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "course_id",
            nullable = false,
            updatable = false
    )
    private Course course;

    @Column(name = "submission_text", columnDefinition = "TEXT")
    private String submissionText;

    @Column(name = "file_url", columnDefinition = "TEXT")
    private String fileUrl;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    protected Submission() {
    }

    public Submission(
            Assignment assignment,
            User student,
            String submissionText,
            String fileUrl
    ) {

        this.assignment = Objects.requireNonNull(
                assignment, "Assignment is required"
        );

        this.student = Objects.requireNonNull(
                student, "Student is required"
        );

        this.course = Objects.requireNonNull(
                assignment.getCourse(),
                "Assignment course is required"
        );

        updateContent(submissionText, fileUrl);
    }

    @PrePersist
    protected void onCreate() {

        if (submittedAt == null) {
            submittedAt = Instant.now();
        }
    }

    public void updateContent(
            String submissionText,
            String fileUrl
    ) {

        boolean hasText = submissionText != null
                && !submissionText.isBlank();

        boolean hasFile = fileUrl != null
                && !fileUrl.isBlank();

        if (!hasText && !hasFile) {
            throw new IllegalArgumentException(
                    "Submission must contain text or a file"
            );
        }

        this.submissionText = hasText
                ? submissionText
                : null;

        this.fileUrl = hasFile
                ? fileUrl.trim()
                : null;

        this.submittedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Assignment getAssignment() {
        return assignment;
    }

    public User getStudent() {
        return student;
    }

    public Course getCourse() {
        return course;
    }

    public String getSubmissionText() {
        return submissionText;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}