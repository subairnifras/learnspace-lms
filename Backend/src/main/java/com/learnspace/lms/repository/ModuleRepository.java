package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Module;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ModuleRepository extends JpaRepository<Module, Long> {

    // Restrict both student read paths without loading lesson content.
    String STUDENT_MODULES = """
            select m from Module m
            where m.course.id = :courseId
              and exists (select l.id from Lesson l
                          where l.module = m and l.course = m.course and l.published = true)
            """;

    @Query(STUDENT_MODULES + " order by m.sortOrder asc")
    List<Module> findStudentModules(@Param("courseId") Long courseId);

    @Query(STUDENT_MODULES + " and m.id = :moduleId")
    Optional<Module> findStudentModule(@Param("courseId") Long courseId,
                                       @Param("moduleId") Long moduleId);

    List<Module> findAllByCourse_IdOrderBySortOrderAsc(
            Long courseId
    );

    Optional<Module> findByIdAndCourse_Id(
            Long id,
            Long courseId
    );

    Optional<Module> findByCourse_IdAndSortOrder(
            Long courseId,
            int sortOrder
    );

    boolean existsByCourse_IdAndSortOrder(
            Long courseId,
            int sortOrder
    );

    long countByCourse_Id(Long courseId);

    // Duplicate sort order validation during updates
    boolean existsByCourse_IdAndSortOrderAndIdNot(
            Long courseId,
            int sortOrder,
            Long moduleId
    );
}
