package com.learnspace.lms.entity;

import com.learnspace.lms.enums.EnrollmentStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

@Entity
@Table(
        name = "enrollments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_enrollments_student_course",
                        columnNames = {"student_id", "course_id"}
                )
        }
)
public class Enrollment {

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
            name = "course_id",
            nullable = false,
            updatable = false
    )
    private Course course;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    @Column(
            name = "enrolled_at",
            nullable = false,
            updatable = false
    )
    private Instant enrolledAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected Enrollment() {
    }

    public Enrollment(User student, Course course) {

        this.student = Objects.requireNonNull(
                student, "Student is required"
        );

        this.course = Objects.requireNonNull(
                course, "Course is required"
        );

        // Match PostgreSQL timestamp precision before the first response is mapped.
        this.enrolledAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    @PrePersist
    protected void onCreate() {

        if (enrolledAt == null) {
            enrolledAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        }
    }

    public void complete() {

        if (status != EnrollmentStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active enrollments can be completed"
            );
        }

        Instant completionTime = Instant.now();

        if (completionTime.isBefore(enrolledAt)) {
            throw new IllegalStateException(
                    "Completion cannot precede enrollment"
            );
        }

        this.status = EnrollmentStatus.COMPLETED;
        this.completedAt = completionTime;
    }

    public void cancel() {

        if (status != EnrollmentStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active enrollments can be cancelled"
            );
        }

        this.status = EnrollmentStatus.CANCELLED;
        this.completedAt = null;
    }

    public void reactivate() {

        if (status != EnrollmentStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Only cancelled enrollments can be reactivated"
            );
        }

        this.status = EnrollmentStatus.ACTIVE;
        this.completedAt = null;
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

    public EnrollmentStatus getStatus() {
        return status;
    }

    public Instant getEnrolledAt() {
        return enrolledAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public boolean isActive() {
        return status == EnrollmentStatus.ACTIVE;
    }

    public boolean isCompleted() {
        return status == EnrollmentStatus.COMPLETED;
    }

    public boolean isCancelled() {
        return status == EnrollmentStatus.CANCELLED;
    }
}
