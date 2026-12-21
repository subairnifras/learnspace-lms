package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository
        extends JpaRepository<Enrollment, Long> {

    Optional<Enrollment> findByStudent_IdAndCourse_Id(
            Long studentId,
            Long courseId
    );

    boolean existsByStudent_IdAndCourse_Id(
            Long studentId,
            Long courseId
    );

    boolean existsByStudent_IdAndCourse_IdAndStatus(
            Long studentId,
            Long courseId,
            EnrollmentStatus status
    );

    List<Enrollment> findAllByStudent_IdOrderByEnrolledAtDesc(
            Long studentId
    );

    List<Enrollment> findAllByStudent_IdAndStatusOrderByEnrolledAtDesc(
            Long studentId,
            EnrollmentStatus status
    );

    List<Enrollment> findAllByCourse_Id(
            Long courseId
    );

    List<Enrollment> findAllByCourse_IdAndStatus(
            Long courseId,
            EnrollmentStatus status
    );

    long countByStudent_Id(Long studentId);

    long countByStudent_IdAndStatus(
            Long studentId,
            EnrollmentStatus status
    );

    long countByCourse_Id(Long courseId);

    long countByCourse_IdAndStatus(
            Long courseId,
            EnrollmentStatus status
    );

    // Paginated student enrollments
    Page<Enrollment> findAllByStudent_IdAndStatusIn(
            Long studentId,
            Collection<EnrollmentStatus> statuses,
            Pageable pageable
    );

    // Paginated student enrollments with course title search
    Page<Enrollment> findAllByStudent_IdAndStatusInAndCourse_TitleContainingIgnoreCase(
            Long studentId,
            Collection<EnrollmentStatus> statuses,
            String title,
            Pageable pageable
    );

    // Paginated enrollments with course-status filtering
    Page<Enrollment> findAllByStudent_IdAndStatusInAndCourse_StatusIn(
            Long studentId,
            Collection<EnrollmentStatus> enrollmentStatuses,
            Collection<CourseStatus> courseStatuses,
            Pageable pageable
    );

    // Paginated enrollments with course-status and title filtering
    Page<Enrollment> findAllByStudent_IdAndStatusInAndCourse_StatusInAndCourse_TitleContainingIgnoreCase(
            Long studentId,
            Collection<EnrollmentStatus> enrollmentStatuses,
            Collection<CourseStatus> courseStatuses,
            String title,
            Pageable pageable
    );
}