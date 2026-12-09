package com.learnspace.lms.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "assignments")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "course_id",
            nullable = false,
            updatable = false
    )
    private Course course;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(
            name = "max_marks",
            nullable = false,
            precision = 7,
            scale = 2
    )
    private BigDecimal maxMarks;

    @Column(name = "is_published", nullable = false)
    private boolean published = false;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Assignment() {
    }

    public Assignment(
            Course course,
            String title,
            Instant dueAt,
            BigDecimal maxMarks
    ) {

        this.course = Objects.requireNonNull(
                course, "Course is required"
        );

        setTitle(title);
        setDueAt(dueAt);
        setMaxMarks(maxMarks);
    }

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Course getCourse() {
        return course;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Assignment title is required"
            );
        }

        if (title.trim().length() > 255) {
            throw new IllegalArgumentException(
                    "Assignment title cannot exceed 255 characters"
            );
        }

        this.title = title.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public void setDueAt(Instant dueAt) {

        this.dueAt = Objects.requireNonNull(
                dueAt, "Due date is required"
        );
    }

    public BigDecimal getMaxMarks() {
        return maxMarks;
    }

    public void setMaxMarks(BigDecimal maxMarks) {

        Objects.requireNonNull(
                maxMarks, "Maximum marks are required"
        );

        BigDecimal normalizedMarks = maxMarks.setScale(
                2, RoundingMode.UNNECESSARY
        );

        if (normalizedMarks.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Maximum marks must be greater than zero"
            );
        }

        if (normalizedMarks.precision() > 7) {
            throw new IllegalArgumentException(
                    "Maximum marks exceed the supported precision"
            );
        }

        this.maxMarks = normalizedMarks;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}