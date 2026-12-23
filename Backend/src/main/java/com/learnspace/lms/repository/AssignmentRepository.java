package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Assignment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentRepository
        extends JpaRepository<Assignment, Long> {

    // Course (if needed) -> V9 guard -> assignment -> submission. Do not advance
    // the revision here. The existing statement triggers do that when DML runs.
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = "SELECT id FROM grade_validation_guard WHERE id = 1 FOR UPDATE", nativeQuery = true)
    int lockGradeValidationGuard();

    // Acquire the guard before this row so a submission holding it can finish its FK checks.
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = """
            SELECT a.* FROM assignments a
            WHERE a.id = :assignmentId AND a.course_id = :courseId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Assignment> lockAssignment(long courseId, long assignmentId);

    @EntityGraph(attributePaths = "course")
    @Query(AssignmentQueries.BASE + AssignmentQueries.OWNER + " and a.id = :assignmentId")
    Optional<Assignment> findInstructorAssignment(long instructorId, long courseId, long assignmentId);

    @EntityGraph(attributePaths = "course")
    @Query(AssignmentQueries.VISIBLE + " and c.id = :courseId and a.id = :assignmentId")
    Optional<Assignment> findStudentAssignment(long studentId, long courseId, long assignmentId);

    // Pass validated sorting (including the ID tie-breaker) and a trimmed literal search term.
    @EntityGraph(attributePaths = "course")
    @Query(AssignmentQueries.BASE + AssignmentQueries.OWNER + AssignmentQueries.STATUS + AssignmentQueries.FILTERS)
    Page<Assignment> findInstructorAssignments(long instructorId, long courseId, String status,
            Instant now, String search, Instant dueFrom, Instant dueTo, Pageable pageable);

    @EntityGraph(attributePaths = "course")
    @Query(AssignmentQueries.BASE + AssignmentQueries.ADMIN + AssignmentQueries.STATUS + AssignmentQueries.FILTERS)
    Page<Assignment> findAdminAssignments(Long courseId, Long instructorId, String status,
            Instant now, String search, Instant dueFrom, Instant dueTo, Pageable pageable);

    @EntityGraph(attributePaths = "course")
    @Query(AssignmentQueries.VISIBLE + AssignmentQueries.COURSE_FILTER
            + AssignmentQueries.STATUS + AssignmentQueries.FILTERS)
    Page<Assignment> findStudentAssignments(long studentId, Long courseId, String status,
            Instant now, String search, Instant dueFrom, Instant dueTo, Pageable pageable);

    @EntityGraph(attributePaths = "course")
    @Query(AssignmentQueries.UPCOMING + AssignmentQueries.COURSE_FILTER + AssignmentQueries.FILTERS)
    Page<Assignment> findUpcomingAssignments(long studentId, Long courseId, Instant now,
            String search, Instant dueFrom, Instant dueTo, Pageable pageable);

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
