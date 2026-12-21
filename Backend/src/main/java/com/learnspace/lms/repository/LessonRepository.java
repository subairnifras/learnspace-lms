package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {

    List<Lesson> findAllByModule_IdOrderBySortOrderAsc(
            Long moduleId
    );

    List<Lesson> findAllByModule_IdAndPublishedTrueOrderBySortOrderAsc(
            Long moduleId
    );

    List<Lesson> findAllByCourse_IdOrderByModule_SortOrderAscSortOrderAsc(
            Long courseId
    );

    List<Lesson> findAllByCourse_IdAndPublishedTrueOrderByModule_SortOrderAscSortOrderAsc(
            Long courseId
    );

    Optional<Lesson> findByIdAndCourse_Id(
            Long id,
            Long courseId
    );

    Optional<Lesson> findByIdAndModule_Id(
            Long id,
            Long moduleId
    );

    boolean existsByModule_IdAndSortOrder(
            Long moduleId,
            int sortOrder
    );

    long countByModule_Id(Long moduleId);

    long countByCourse_Id(Long courseId);

    long countByCourse_IdAndPublishedTrue(Long courseId);

    // Duplicate sort order validation during updates
    boolean existsByModule_IdAndSortOrderAndIdNot(
            Long moduleId,
            int sortOrder,
            Long lessonId
    );

    // Scoped lesson lookup
    Optional<Lesson> findByIdAndModule_IdAndCourse_Id(
            Long lessonId,
            Long moduleId,
            Long courseId
    );

    // Scoped published lesson lookup
    Optional<Lesson> findByIdAndModule_IdAndCourse_IdAndPublishedTrue(
            Long lessonId,
            Long moduleId,
            Long courseId
    );
}