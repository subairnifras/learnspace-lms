package com.learnspace.lms.entity;

import com.learnspace.lms.enums.ChecklistPriority;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "checklist_items")
public class ChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "student_id",
            nullable = false,
            updatable = false
    )
    private User student;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private ChecklistPriority priority = ChecklistPriority.MEDIUM;

    @Column(name = "is_completed", nullable = false)
    private boolean completed = false;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ChecklistItem() {
    }

    public ChecklistItem(
            User student,
            String title
    ) {

        this.student = Objects.requireNonNull(
                student, "Student is required"
        );

        setTitle(title);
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

    public void markCompleted() {

        if (!completed) {

            this.completed = true;
            this.completedAt = Instant.now();
        }
    }

    public void markIncomplete() {

        this.completed = false;
        this.completedAt = null;
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {

        if (title == null || title.isBlank()) {

            throw new IllegalArgumentException(
                    "Checklist title is required"
            );
        }

        if (title.trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Checklist title cannot exceed 255 characters"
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

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public ChecklistPriority getPriority() {
        return priority;
    }

    public void setPriority(ChecklistPriority priority) {

        this.priority = Objects.requireNonNull(
                priority, "Priority is required"
        );
    }

    public boolean isCompleted() {
        return completed;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}