package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.enums.CourseStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    // FOR UPDATE also blocks new FK references while checking nullable study plans.
    // All course and child mutations must acquire this parent lock first.
    @Query(value = """
            SELECT c.* FROM courses c
            WHERE c.id = :id AND c.instructor_id = :owner
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Course> lockOwnedCourse(@Param("id") long id, @Param("owner") long owner);

    // Shared across students, incompatible with curriculum and archival FOR UPDATE locks.
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = "SELECT c.* FROM courses c WHERE c.id = :id FOR SHARE", nativeQuery = true)
    Optional<Course> lockForProgress(@Param("id") long id);

    // Enrollment writers lock the parent before checking state or locking a student row.
    // Return every state so the caller can apply visibility and lifecycle rules under lock.
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = "SELECT c.* FROM courses c WHERE c.id = :id FOR UPDATE", nativeQuery = true)
    Optional<Course> lockForEnrollment(@Param("id") long id);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM modules WHERE course_id = :id)
                OR EXISTS (SELECT 1 FROM enrollments WHERE course_id = :id)
                OR EXISTS (SELECT 1 FROM assignments WHERE course_id = :id)
                OR EXISTS (SELECT 1 FROM study_plans WHERE course_id = :id)
            """, nativeQuery = true)
    boolean hasDeletionDependencies(@Param("id") long id);

    // Include legacy codes with different casing or surrounding spaces.
    @Query("""
            select count(c) > 0 from Course c
            where upper(trim(c.courseCode)) = :code
              and (:excludedId is null or c.id <> :excludedId)
            """)
    boolean hasCodeConflict(@Param("code") String code, @Param("excludedId") Long excludedId);

    Optional<Course> findByCourseCode(String courseCode);

    boolean existsByCourseCode(String courseCode);

    List<Course> findAllByStatus(CourseStatus status);

    List<Course> findAllByInstructor_Id(Long instructorId);

    List<Course> findAllByInstructor_IdAndStatus(
            Long instructorId,
            CourseStatus status
    );

    List<Course> findAllByStatusAndTitleContainingIgnoreCase(
            CourseStatus status,
            String title
    );

    long countByStatus(CourseStatus status);

    long countByInstructor_Id(Long instructorId);

    // Course ownership verification
    Optional<Course> findByIdAndInstructor_Id(
            Long courseId,
            Long instructorId
    );

    // Duplicate course code validation during updates
    boolean existsByCourseCodeAndIdNot(
            String courseCode,
            Long courseId
    );

    // Paginated course catalog
    Page<Course> findAllByStatus(
            CourseStatus status,
            Pageable pageable
    );

    Page<Course> findAllByStatusAndTitleContainingIgnoreCase(
            CourseStatus status,
            String title,
            Pageable pageable
    );

    // Paginated instructor courses
    Page<Course> findAllByInstructor_Id(
            Long instructorId,
            Pageable pageable
    );

    Page<Course> findAllByInstructor_IdAndStatus(
            Long instructorId,
            CourseStatus status,
            Pageable pageable
    );

    Page<Course> findAllByInstructor_IdAndTitleContainingIgnoreCase(
            Long instructorId,
            String title,
            Pageable pageable
    );

    Page<Course> findAllByInstructor_IdAndStatusAndTitleContainingIgnoreCase(
            Long instructorId,
            CourseStatus status,
            String title,
            Pageable pageable
    );

    // Administrative course search
    Page<Course> findAllByTitleContainingIgnoreCase(
            String title,
            Pageable pageable
    );

    // Administrative filtering by status and instructor
    Page<Course> findAllByStatusAndInstructor_Id(
            CourseStatus status,
            Long instructorId,
            Pageable pageable
    );

    // Administrative filtering by instructor and title
    Page<Course> findAllByTitleContainingIgnoreCaseAndInstructor_Id(
            String title,
            Long instructorId,
            Pageable pageable
    );

    // Administrative combined filtering
    Page<Course> findAllByStatusAndInstructor_IdAndTitleContainingIgnoreCase(
            CourseStatus status,
            Long instructorId,
            String title,
            Pageable pageable
    );
}
