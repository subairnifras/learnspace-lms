package com.learnspace.lms.repository;

import com.learnspace.lms.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonProgressRepository
        extends JpaRepository<LessonProgress, Long> {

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
