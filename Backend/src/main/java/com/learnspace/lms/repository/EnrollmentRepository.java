package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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
}