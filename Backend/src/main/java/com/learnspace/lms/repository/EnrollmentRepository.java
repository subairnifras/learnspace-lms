package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository
        extends JpaRepository<Enrollment, Long> {

    // After the course lock. Serializes first visits even before a progress row exists.
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = """
            SELECT e.* FROM enrollments e
            WHERE e.student_id = :studentId AND e.course_id = :courseId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Enrollment> lockForProgress(@Param("studentId") long studentId,
                                         @Param("courseId") long courseId);

    // Resolve the parent without caching an enrollment entity before taking the locks.
    @Query("""
            select e.course.id from Enrollment e
            where e.id = :id and e.student.id = :studentId
            """)
    Optional<Long> findCourseIdForStudent(@Param("id") long id, @Param("studentId") long studentId);

    // Call after CourseRepository.lockForEnrollment in the same write transaction.
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = """
            SELECT e.* FROM enrollments e
            WHERE e.id = :id AND e.student_id = :studentId AND e.course_id = :courseId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Enrollment> lockForStudent(@Param("id") long id,
                                        @Param("studentId") long studentId,
                                        @Param("courseId") long courseId);

    // History includes cancelled records, unlike the Phase 8 learning-access queries.
    @EntityGraph(attributePaths = "course")
    @Query("""
            select e from Enrollment e
            where e.student.id = :studentId and e.id = :id
              and e.course.status in (PUBLISHED, ARCHIVED)
            """)
    Optional<Enrollment> findStudentRecord(@Param("studentId") long studentId, @Param("id") long id);

    @EntityGraph(attributePaths = "course")
    @Query("""
            select e from Enrollment e
            where e.student.id = :studentId and e.course.id = :courseId
              and e.course.status in (PUBLISHED, ARCHIVED)
            """)
    Optional<Enrollment> findStudentCourseRecord(@Param("studentId") long studentId,
                                                  @Param("courseId") long courseId);

    @EntityGraph(attributePaths = {"student", "course"})
    Optional<Enrollment> findByIdAndCourse_Instructor_Id(Long id, Long instructorId);

    // LOCATE matches literal substrings, including percent and underscore characters.
    @EntityGraph(attributePaths = "course")
    @Query("""
            select e from Enrollment e
            where e.student.id = :studentId and e.course.status in (PUBLISHED, ARCHIVED)
              and (:status is null or e.status = :status)
              and locate(lower(coalesce(:search, '')), lower(e.course.title)) > 0
            """)
    Page<Enrollment> findStudentHistory(@Param("studentId") long studentId,
                                         @Param("status") EnrollmentStatus status,
                                         @Param("search") String search, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "course"})
    @Query("""
            select e from Enrollment e
            where e.course.id = :courseId and e.course.instructor.id = :instructorId
              and (:status is null or e.status = :status)
            """)
    Page<Enrollment> findInstructorRoster(@Param("courseId") long courseId,
                                           @Param("instructorId") long instructorId,
                                           @Param("status") EnrollmentStatus status, Pageable pageable);

    // Also serves administrator rosters with a fixed courseId.
    @EntityGraph(attributePaths = {"student", "course"})
    @Query("""
            select e from Enrollment e
            where (:studentId is null or e.student.id = :studentId)
              and (:courseId is null or e.course.id = :courseId)
              and (:instructorId is null or e.course.instructor.id = :instructorId)
              and (:status is null or e.status = :status)
              and locate(lower(coalesce(:search, '')), lower(e.course.title)) > 0
            """)
    Page<Enrollment> findAdminEnrollments(@Param("studentId") Long studentId,
                                          @Param("courseId") Long courseId,
                                          @Param("instructorId") Long instructorId,
                                          @Param("status") EnrollmentStatus status,
                                          @Param("search") String search, Pageable pageable);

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
