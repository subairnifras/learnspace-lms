package com.learnspace.lms.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

@Entity
@Table(
        name = "lesson_progress",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_lesson_progress_student_lesson",
                        columnNames = {"student_id", "lesson_id"}
                )
        }
)
public class LessonProgress {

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "lesson_id",
            nullable = false,
            updatable = false
    )
    private Lesson lesson;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "course_id",
            nullable = false,
            updatable = false
    )
    private Course course;

    @Column(name = "is_completed", nullable = false)
    private boolean completed = false;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "last_accessed_at", nullable = false)
    private Instant lastAccessedAt;

    protected LessonProgress() {
    }

    public LessonProgress(User student, Lesson lesson) {

        this.student = Objects.requireNonNull(
                student, "Student is required"
        );

        this.lesson = Objects.requireNonNull(
                lesson, "Lesson is required"
        );

        this.course = Objects.requireNonNull(
                lesson.getCourse(), "Lesson course is required"
        );

        this.lastAccessedAt = currentTimestamp();
    }

    private static Instant currentTimestamp() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    @PrePersist
    protected void onCreate() {

        if (lastAccessedAt == null) {
            lastAccessedAt = currentTimestamp();
        }
    }

    public void markCompleted() {

        Instant now = currentTimestamp();

        if (!completed) {
            this.completed = true;
            this.completedAt = now;
        }

        this.lastAccessedAt = now;
    }

    public void markIncomplete() {

        this.completed = false;
        this.completedAt = null;
        this.lastAccessedAt = currentTimestamp();
    }

    public void recordAccess() {

        this.lastAccessedAt = currentTimestamp();
    }

    public Long getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public Lesson getLesson() {
        return lesson;
    }

    public Course getCourse() {
        return course;
    }

    public boolean isCompleted() {
        return completed;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getLastAccessedAt() {
        return lastAccessedAt;
    }
}
