package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GradeRepository
        extends JpaRepository<Grade, Long> {

    Optional<Grade> findBySubmission_Id(
            Long submissionId
    );

    boolean existsBySubmission_Id(
            Long submissionId
    );

    List<Grade> findAllBySubmission_Student_IdOrderByGradedAtDesc(
            Long studentId
    );

    List<Grade> findAllBySubmission_Student_IdAndSubmission_Course_IdOrderByGradedAtDesc(
            Long studentId,
            Long courseId
    );

    List<Grade> findAllBySubmission_Assignment_IdOrderByGradedAtDesc(
            Long assignmentId
    );

    List<Grade> findAllBySubmission_Course_IdOrderByGradedAtDesc(
            Long courseId
    );

    List<Grade> findAllByGradedBy_IdOrderByGradedAtDesc(
            Long graderId
    );

    long countBySubmission_Student_Id(
            Long studentId
    );

    long countBySubmission_Assignment_Id(
            Long assignmentId
    );

    long countBySubmission_Student_IdAndSubmission_Course_Id(
            Long studentId,
            Long courseId
    );
}