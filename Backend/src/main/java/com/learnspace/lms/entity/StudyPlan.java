package com.learnspace.lms.entity;

import com.learnspace.lms.enums.StudyPlanStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "study_plans")
public class StudyPlan {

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes = 30;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StudyPlanStatus status = StudyPlanStatus.PENDING;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StudyPlan() {
    }

    public StudyPlan(
            User student,
            Course course,
            String title,
            LocalDate plannedDate
    ) {

        this.student = Objects.requireNonNull(
                student, "Student is required"
        );

        this.course = course;

        setTitle(title);
        setPlannedDate(plannedDate);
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

    public User getStudent() {
        return student;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {

        if (title == null || title.isBlank()) {

            throw new IllegalArgumentException(
                    "Study plan title is required"
            );
        }

        if (title.trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Study plan title cannot exceed 255 characters"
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

    public LocalDate getPlannedDate() {
        return plannedDate;
    }

    public void setPlannedDate(LocalDate plannedDate) {

        this.plannedDate = Objects.requireNonNull(
                plannedDate, "Planned date is required"
        );
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {

        if (durationMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Study duration must be greater than zero"
            );
        }

        this.durationMinutes = durationMinutes;
    }

    public StudyPlanStatus getStatus() {
        return status;
    }

    public void setStatus(StudyPlanStatus status) {

        this.status = Objects.requireNonNull(
                status, "Study plan status is required"
        );
    }

    public boolean isCompleted() {

        return status == StudyPlanStatus.COMPLETED;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}