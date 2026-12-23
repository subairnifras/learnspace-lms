package com.learnspace.lms.repository;

import com.learnspace.lms.entity.LessonProgress;
import com.learnspace.lms.enums.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface LessonProgressRepository
        extends JpaRepository<LessonProgress, Long> {

    // Resolve only the parent ID before waiting. Recheck eligibility after locking.
    @Query("select c.id " + ProgressQueries.VISIBLE + " and l.id = :lessonId")
    Optional<Long> findVisibleCourseId(long studentId, long lessonId);

    // Lock order: course, enrollment, existing progress. Missing progress is normal.
    @Transactional(propagation = Propagation.MANDATORY)
    @Query(value = """
            SELECT p.* FROM lesson_progress p
            WHERE p.student_id = :studentId AND p.course_id = :courseId AND p.lesson_id = :lessonId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<LessonProgress> lockProgress(long studentId, long courseId, long lessonId);

    interface LessonRow {
        Long getCourseId();
        Long getModuleId();
        Long getLessonId();
        String getLessonTitle();
        String getState();
        Instant getCompletedAt();
        Instant getLastAccessedAt();
    }

    @Query(ProgressQueries.LESSON + " and l.id = :lessonId")
    Optional<LessonRow> findVisibleLesson(long studentId, long lessonId);

    @Query(value = ProgressQueries.LESSON + ProgressQueries.FILTER + """
            order by m.sortOrder, l.sortOrder, l.id
            """, countQuery = "select count(l) " + ProgressQueries.ROWS + ProgressQueries.FILTER)
    Page<LessonRow> findBreakdown(long studentId, long courseId, String state, Pageable pageable);

    // In-progress first, then unvisited in curriculum order. Use summary counts for empty results.
    @Query(ProgressQueries.LESSON + """
             and c.id = :courseId and (p.id is null or p.completed = false)
             order by p.lastAccessedAt desc nulls last, p.id desc, m.sortOrder, l.sortOrder, l.id
             limit 1
            """)
    Optional<LessonRow> findResumeCandidate(long studentId, long courseId);

    interface CourseRow {
        Long getEnrollmentId();
        Long getCourseId();
        String getCourseCode();
        String getCourseTitle();
        EnrollmentStatus getEnrollmentStatus();
        Long getTotalLessons();
        Long getCompletedLessons();
        Instant getLastAccessedAt();
    }

    interface StudentRow extends CourseRow {
        Long getStudentId();
        String getFirstName();
        String getLastName();
    }

    @Query("select " + ProgressQueries.SUMMARY + ProgressQueries.AGGREGATE
            + " and e.student.id = :studentId and c.id = :courseId " + ProgressQueries.GROUP)
    Optional<CourseRow> findCourseSummary(long studentId, long courseId);

    @Query(value = "select " + ProgressQueries.SUMMARY + ProgressQueries.AGGREGATE
            + ProgressQueries.MINE + ProgressQueries.GROUP,
            countQuery = ProgressQueries.COUNT + ProgressQueries.MINE)
    Page<CourseRow> findMyProgress(long studentId, EnrollmentStatus status, Pageable pageable);

    @Query(value = ProgressQueries.REPORT + ProgressQueries.OWNED + ProgressQueries.REPORT_GROUP,
            countQuery = ProgressQueries.COUNT + ProgressQueries.OWNED)
    Page<StudentRow> findInstructorProgress(long instructorId, long courseId,
                                            EnrollmentStatus status, Pageable pageable);

    @Query(value = ProgressQueries.REPORT + ProgressQueries.ADMIN + ProgressQueries.REPORT_GROUP,
            countQuery = ProgressQueries.COUNT + ProgressQueries.ADMIN)
    Page<StudentRow> findAdminProgress(Long studentId, Long courseId, Long instructorId,
                                       EnrollmentStatus status, Pageable pageable);

    Optional<LessonProgress> findByStudent_IdAndLesson_Id(
            Long studentId,
            Long lessonId
    );

    boolean existsByStudent_IdAndLesson_Id(
            Long studentId,
            Long lessonId
    );

    List<LessonProgress> findAllByStudent_Id(
            Long studentId
    );

    List<LessonProgress> findAllByStudent_IdAndCourse_Id(
            Long studentId,
            Long courseId
    );

    List<LessonProgress> findAllByStudent_IdAndCourse_IdAndCompletedTrue(
            Long studentId,
            Long courseId
    );

    List<LessonProgress> findAllByStudent_IdOrderByLastAccessedAtDesc(
            Long studentId
    );

    Optional<LessonProgress> findFirstByStudent_IdAndCourse_IdOrderByLastAccessedAtDescIdDesc(
            Long studentId,
            Long courseId
    );

    long countByStudent_IdAndCompletedTrue(
            Long studentId
    );

    long countByStudent_IdAndCourse_IdAndCompletedTrue(
            Long studentId,
            Long courseId
    );

    long countByStudent_IdAndCourse_IdAndCompletedTrueAndLesson_PublishedTrue(
            Long studentId,
            Long courseId
    );

    boolean existsByLesson_Id(Long lessonId);

    long countByLesson_IdAndCompletedTrue(
            Long lessonId
    );
}
