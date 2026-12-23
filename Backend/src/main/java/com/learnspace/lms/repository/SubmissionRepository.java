package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionRepository
        extends JpaRepository<Submission, Long> {

    // Include historical and ungraded work regardless of current enrollment status.
    boolean existsByAssignment_Id(Long assignmentId);

    Optional<Submission> findByAssignment_IdAndStudent_Id(
            Long assignmentId,
            Long studentId
    );

    boolean existsByAssignment_IdAndStudent_Id(
            Long assignmentId,
            Long studentId
    );

    Optional<Submission> findByIdAndStudent_Id(
            Long id,
            Long studentId
    );

    List<Submission> findAllByAssignment_IdOrderBySubmittedAtDesc(
            Long assignmentId
    );

    List<Submission> findAllByStudent_IdOrderBySubmittedAtDesc(
            Long studentId
    );

    List<Submission> findAllByStudent_IdAndCourse_IdOrderBySubmittedAtDesc(
            Long studentId,
            Long courseId
    );

    List<Submission> findAllByCourse_IdOrderBySubmittedAtDesc(
            Long courseId
    );

    long countByAssignment_Id(Long assignmentId);

    long countByStudent_Id(Long studentId);

    long countByStudent_IdAndCourse_Id(
            Long studentId,
            Long courseId
    );
}
