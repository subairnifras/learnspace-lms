package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentRepository
        extends JpaRepository<Assignment, Long> {

    List<Assignment> findAllByCourse_IdOrderByDueAtAsc(
            Long courseId
    );

    List<Assignment> findAllByCourse_IdAndPublishedTrueOrderByDueAtAsc(
            Long courseId
    );

    Optional<Assignment> findByIdAndCourse_Id(
            Long id,
            Long courseId
    );

    Optional<Assignment> findByIdAndCourse_IdAndPublishedTrue(
            Long id,
            Long courseId
    );

    List<Assignment> findAllByCourse_IdAndPublishedTrueAndDueAtGreaterThanEqualOrderByDueAtAsc(
            Long courseId,
            Instant dueAt
    );

    List<Assignment> findAllByCourse_IdAndPublishedTrueAndDueAtBeforeOrderByDueAtAsc(
            Long courseId,
            Instant dueAt
    );

    long countByCourse_Id(Long courseId);

    long countByCourse_IdAndPublishedTrue(Long courseId);
}